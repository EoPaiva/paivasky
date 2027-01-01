package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Uma partida do Critter Safari: o que foi capturado, o que foi visto e o que ainda pode aparecer.
 * As regras dos três modos seguem as do Sparkling Mutuals (LGPL-2.1). O que não se sabe nunca conta como feito.
 */
public final class SafariRun {
    public enum Mode {
        /** Uma de cada. */ UNIQUE,
        /** Todas as que existem. */ FULL,
        /** Olhar todas as que o jogador ainda não tem na versão brilhante. */ SPARKLING
    }

    public static final int UNKNOWN = -1;
    /** Depois de uma captura, a criatura ainda aparece por um instante: até lá, ela não é outra. */
    private static final long SETTLE = 2500;
    /** Estas podem não existir na partida. */
    private static final Set<String> OPTIONAL = Set.of("Bluebird", "Parakeet", "Macaw", "Rockmite", "Snoozle");
    /** No Unique, estas ainda valem a conferência depois da primeira captura, se o grupo não as tem brilhantes. */
    public static final Set<String> EXTRA = Set.of("Honeybug", "Gazer", "Gimmiegold");
    /** As que o jogador pode pedir para conferir no Unique: das outras basta uma, ou só existe uma. */
    public static final Set<String> OPEN_CHECKS = Set.of("Honeybug", "Gazer", "Gimmiegold", "Rockmite", "Snoozle", "Gemzie", "Bluebird", "Parakeet", "Macaw", "Scrappy", "Troodon");
    /** Para estas, ver não basta. */
    private static final Set<String> MUST_CATCH = Set.of("Wumpa", "Doomspiral");
    private static final List<String> LAKE = List.of("Tepid", "Nozzlenose", "Mantis Shrimp");
    /** Comida de ave que sempre nasce no chão. */
    private static final int FOOD = 9;
    private static final int COINS = 3;

    private final long start;
    private long end = UNKNOWN;
    private final Map<String, Integer> all = new HashMap<>();
    private final Map<String, Integer> own = new HashMap<>();
    private final Map<String, Long> caughtAt = new HashMap<>();
    /** De cada criatura vista, quantas dessa espécie já tinham sido capturadas naquela hora. */
    private final Map<String, Map<UUID, Integer>> seen = new HashMap<>();
    private final Map<String, Integer> population = new HashMap<>();
    private final Set<String> met = new HashSet<>();
    private final Set<String> sparkled = new HashSet<>();
    private final Set<String> absent = new HashSet<>();
    private final Set<String> checked = new HashSet<>();
    private final Set<Biome> reports = EnumSet.noneOf(Biome.class);
    private final Set<Biome> visited = EnumSet.noneOf(Biome.class);
    private final Map<String, Integer> birds = new HashMap<>();
    /** Cápsulas jogadas em cada espécie desde a última captura dela. */
    private final Map<String, Integer> tries = new HashMap<>();
    /** O que cada colega já pegou. */
    private final Map<String, Set<String>> others = new HashMap<>();
    private Set<String> checks = EXTRA;
    private final Map<Mode, Map<Biome, Long>> splits = new EnumMap<>(Map.of(Mode.UNIQUE, new EnumMap<>(Biome.class), Mode.FULL, new EnumMap<>(Biome.class)));
    private final Map<Biome, Long> mine = new EnumMap<>(Biome.class);
    private Biome here;
    private int nests = UNKNOWN;
    private int nestsLeft = UNKNOWN;
    private int moundsLeft = UNKNOWN;
    private int moundsBroken;
    private int rockmites;
    private int wallsLeft = UNKNOWN;
    private int foodHeld = UNKNOWN;
    private int foodUsed;
    private int foodExtra;
    private int foodLost;
    /** A comida de ave por tipo: a que está com você e a que já saiu do chão. */
    private Map<String, Integer> foodBag = Map.of();
    private final Map<String, Integer> foodPicked = new HashMap<>();
    private String feeder = "";
    private int feederHas;
    private int coinsLost;
    private int thrown;
    private int escaped;
    private int coinsHeld = UNKNOWN;
    private int coinsFloor = UNKNOWN;
    private int coinsPicked;
    private int coinsSpent;
    private boolean wumpaAwake;
    private int shards;

    public SafariRun(long start) { this.start = start; }

    // ---- o que aconteceu

    public void caught(SafariText.Catch c, long now) {
        String name = c.critter().name();
        all.merge(name, 1, Integer::sum);
        if (c.own()) {
            own.merge(name, 1, Integer::sum);
            shards += c.shards();
        } else others.computeIfAbsent(c.by(), k -> new HashSet<>()).add(name);
        if (c.sparkling()) sparkled.add(name);
        met.add(name);
        caughtAt.put(name, now);
        if (name.equals("Wumpa")) wumpaAwake = true;
        measure(now);
    }

    /** O servidor só acorda a Wumpa depois de todas as outras do gelo. */
    public void wumpaAwake() { wumpaAwake = true; }

    /** Alguém do grupo disse que terminou um bioma. */
    public void report(Biome biome, long now) {
        reports.add(biome);
        measure(now);
    }

    public void enter(Biome biome) {
        if (biome != null && biome != here) reports.remove(biome); // dentro dele, vale o que se vê
        here = biome;
    }

    /**
     * O que está à vista agora, no bioma em que o jogador está.
     *
     * @param live as criaturas soltas, por espécie
     */
    public void scan(double x, double z, Map<String, ? extends Collection<UUID>> live, long now) { scan(x, z, live, Set.of(), now); }

    /** @param doubt espécies de que se vê algo longe demais para dizer se é uma criatura solta ou o que sobrou de uma */
    public void scan(double x, double z, Map<String, ? extends Collection<UUID>> live, Set<String> doubt, long now) {
        if (here == null || end >= 0) return;
        visited.add(here);
        for (Critter c : here.critters()) {
            String name = c.name();
            Collection<UUID> ids = live.get(name);
            boolean settling = now - caughtAt.getOrDefault(name, Long.MIN_VALUE / 2) < SETTLE;
            if (ids != null && !ids.isEmpty()) {
                met.add(name);
                absent.remove(name);
                if (!settling && !SafariList.BIRDS.contains(name)) population.merge(name, count(name) + (int) ids.stream().distinct().count(), Math::max);
                if (c.near(x, z, true)) for (UUID id : ids) seen.computeIfAbsent(name, k -> new HashMap<>()).putIfAbsent(id, count(name));
            } else if (!settling && !doubt.contains(name) && c.near(x, z, false) && count(name) >= c.least()) {
                absent.add(name);
            }
            if (c.near(x, z, true) && checks(name) >= Math.max(1, c.least())) checked.add(name);
        }
        measure(now);
    }

    /** @param found quantos ninhos de verdade há @param left quantos faltam bater, ou {@link #UNKNOWN} se algum lugar ainda não foi visto */
    public void nests(int found, int left) {
        nests = found;
        nestsLeft = left;
    }

    /** @param left quantos montes inteiros se conhece, ou {@link #UNKNOWN} */
    public void mounds(int left) { moundsLeft = left; }

    public void mound(boolean rockmite) {
        moundsBroken++;
        if (rockmite) {
            rockmites++;
            met.add("Rockmite");
        }
    }

    public void walls(int left) { wallsLeft = left; }

    /** @param held quanta comida de ave está com o jogador */
    public void food(int held) { foodHeld = held; }

    /** @param bag quanta de cada comida está com o jogador */
    public void food(Map<String, Integer> bag) { foodBag = Map.copyOf(bag); }

    public void foodPicked(String type, int many) { foodPicked.merge(type, many, Integer::sum); }

    /** O que se vê no comedouro aberto. */
    public void feeder(String food, int many) {
        feeder = many > 0 ? food : "";
        feederHas = Math.max(0, many);
    }

    /** Uma ave comeu com o comedouro fechado. */
    public void eaten() { if (feederHas > 0) feeder(feeder, feederHas - 1); }

    public String feederFood() { return feeder; }

    public int feederCount() { return feederHas; }

    /** Quanto deste tipo ainda vira ave: três de cada nascem no chão, mais o que está com você. */
    public int foodLeft(String type) { return (foodLeft() == 0 ? 0 : Math.max(0, FOOD / 3 - foodPicked.getOrDefault(type, 0))) + foodBag.getOrDefault(type, 0); }

    /** Começou a partida com comida: são aves além das nove. */
    public void startFood(int extra) { foodExtra = Math.max(foodExtra, extra); }

    /** Sumiu ao morrer: já não dá para usar. */
    public void lost(int food, int coins) {
        foodLost += food;
        coinsLost += coins;
    }

    /** Já pegou toda a comida do chão, usada ou não. */
    public boolean foodFound() { return foodHeld > 0 && foodHeld + foodUsed >= FOOD + foodExtra; }

    /** Não sobrou moeda no chão, e as três já foram suas ou usadas. */
    public boolean coinsFound() { return coinsHeld > 0 && coinsFloor == 0 && coinsHeld + coinsSpent >= COINS; }

    /** As três do lago, capturadas por você. */
    public boolean lake(Mode mode) {
        return LAKE.stream().map(SafariList::named).allMatch(c -> own(c.name()) >= (mode == Mode.FULL ? Math.max(c.least(), c.most()) : 1));
    }

    public void bird(String name) {
        foodUsed++;
        met.add(name);
        birds.merge(name, name.equals("Macaw") ? 2 : 1, Integer::sum);
    }

    public void coins(int held, int floor) {
        coinsHeld = held;
        coinsFloor = floor;
    }

    public void coinPicked(int many) { coinsPicked += many; }

    public void coinSpent() {
        coinsSpent++;
        met.add("Gimmiegold");
    }

    /** A porta da câmara abriu: os três Gemzie estão à vista de quem entra. */
    public void gemziesSeen() { checked.add("Gemzie"); }

    public void finish(long now) { if (end < 0) end = now; }

    // ---- quantos

    public int count(String name) {
        int real = all.getOrDefault(name, 0);
        Critter c = SafariList.named(name);
        return real == 0 && wumpaAwake && c != null && c.biome() == Biome.ICY && !name.equals("Wumpa") ? 1 : real;
    }

    /** Ninguém viu a captura, mas a Wumpa só acorda depois dela. */
    public boolean inferred(String name) { return all.getOrDefault(name, 0) == 0 && count(name) > 0; }

    public int own(String name) { return own.getOrDefault(name, 0); }

    /** Quantas diferentes já foram olhadas. Uma vista e depois capturada não conta duas vezes. */
    public int checks(String name) {
        int best = count(name);
        Map<UUID, Integer> of = seen.get(name);
        if (of == null) return best;
        for (int base : Set.copyOf(of.values())) best = Math.max(best, base + (int) of.values().stream().filter(b -> b >= base).count());
        return best;
    }

    /** Comida que ainda vira ave, no chão, na mão ou no comedouro: cada uma atrai uma vez. */
    public int foodLeft() { return Math.max(Math.max(0, foodHeld), FOOD + foodExtra - foodUsed - foodLost); }

    private boolean foodDone() { return foodLeft() == 0; }

    /** Quantas desta ave o comedouro já atraiu. */
    public int birds(String name) { return birds.getOrDefault(name, 0); }

    /** @param at em quem, se a frase disse */
    public void thrown(Critter at) {
        thrown++;
        if (at != null) tries.merge(at.name(), 1, Integer::sum);
    }

    /** Quantas cápsulas esta captura levou; recomeça para a próxima. Zero se nenhuma foi contada. */
    public int tries(String name) {
        Integer n = tries.remove(name);
        return n == null ? 0 : n;
    }

    /** Quantas já foram jogadas nela, sem recomeçar a conta. */
    public int triesNow(String name) { return tries.getOrDefault(name, 0); }

    /** Se este colega pegou sozinho uma de cada das outras do gelo: é o que faz a Wumpa dele valer como solo. */
    public boolean aloneInIcy(String who) {
        Set<String> has = others.getOrDefault(who, Set.of());
        return Biome.ICY.critters().stream().allMatch(c -> c.name().equals("Wumpa") || has.contains(c.name()));
    }

    /** @param names as que ainda pedem conferência no Unique depois da primeira captura */
    public void check(Set<String> names) { checks = names; }

    public void escaped() { escaped++; }

    public int throwsMade() { return thrown; }

    public int escapes() { return escaped; }

    private int coinsWanted() { return Math.max(COINS - coinsLost, Math.max(coinsPicked - coinsLost, coinsSpent)); }

    /** No mínimo três moedas nascem no chão; as que passam disso só contam quando são vistas. */
    public int coinsLeft() { return coinsHeld < 0 || coinsFloor < 0 ? UNKNOWN : coinsHeld + Math.max(coinsFloor, COINS - coinsSpent - coinsLost - coinsHeld); }

    public int nestsLeft() { return nestsLeft; }

    public int moundsLeft() { return moundsLeft; }

    public int moundsBroken() { return moundsBroken; }

    public int rockmites() { return rockmites; }

    public int wallsLeft() { return wallsLeft; }

    public int shards() { return shards; }

    /** Quantas capturas ainda faltam no Full Clear, pelo que se sabe. */
    public int left(Critter c) {
        String name = c.name();
        int want = switch (name) {
            case "Bluebird", "Parakeet" -> birds.getOrDefault(name, 0);
            case "Macaw" -> met.contains(name) ? 1 : 0;
            case "Honeybug" -> nests > 0 && nestsLeft >= 0 ? nests : Math.max(c.least(), population.getOrDefault(name, 0));
            case "Rockmite" -> Math.max(rockmites, population.getOrDefault(name, 0));
            case "Gimmiegold" -> coinsWanted();
            default -> c.most() > 0 ? c.most() : Math.max(c.least(), population.getOrDefault(name, 0));
        };
        return Math.max(0, want - count(name));
    }

    /** Se ainda há de onde vir mais: paredes por bater, ou comida de ave por usar. */
    public boolean sources(Critter c) {
        if (c.name().equals("Snoozle")) return wallsLeft != 0 && !done(c, Mode.FULL);
        return SafariList.BIRDS.contains(c.name()) && (foodLeft() > 0 || feederHas > 0);
    }

    /** Quantas desta ainda dá para capturar na partida, em qualquer modo. @return nulo quando não se sabe */
    public Integer profitLeft(Critter c) {
        String name = c.name();
        if (SafariList.BIRDS.contains(name)) {
            int n = Math.max(0, Math.max(birds.getOrDefault(name, 0), population.getOrDefault(name, 0)) - count(name));
            return n == 0 && sources(c) ? null : (Integer) n;
        }
        if (done(c, Mode.FULL)) return 0;
        int n = left(c);
        return n == 0 ? null : (Integer) n;
    }

    // ---- o que está feito

    private boolean reported(Critter c) { return reports.contains(c.biome()) && here != c.biome(); }

    public boolean done(Critter c, Mode mode) {
        return switch (mode) {
            case UNIQUE -> unique(c);
            case FULL -> full(c);
            case SPARKLING -> looked(c);
        };
    }

    private boolean unique(Critter c) {
        String name = c.name();
        if (count(name) > 0) return true;
        if (!OPTIONAL.contains(name) || met.contains(name)) return false;
        return reported(c) || switch (name) {
            case "Rockmite" -> moundsLeft == 0;
            case "Snoozle" -> wallsLeft == 0;
            default -> foodDone();
        };
    }

    /** O contador: o número certo de capturas ou o aviso de um colega bastam. */
    private boolean full(Critter c) {
        String name = c.name();
        if (c.most() > 0) return count(name) >= c.most();
        return left(c) == 0 && reported(c) && (!name.equals("Gimmiegold") || coinsHeld <= 0) || proven(c);
    }

    /** O que você mesmo já pôde conferir: só isto tira a criatura da lista do que falta no Full Clear. */
    private boolean proven(Critter c) {
        String name = c.name();
        if (left(c) > 0) return false;
        if (name.equals("Hideyho")) return true; // a recompensa da missão encerra; o boneco dele continua lá
        return switch (name) {
            case "Bluebird", "Parakeet", "Macaw" -> foodDone();
            case "Honeybug" -> nests > 0 && nestsLeft >= 0;
            case "Rockmite" -> moundsLeft == 0;
            case "Snoozle" -> wallsLeft == 0;
            case "Gimmiegold" -> coinsLeft() == 0 && absent.contains(name);
            default -> absent.contains(name);
        };
    }

    private boolean looked(Critter c) {
        String name = c.name();
        if (MUST_CATCH.contains(name)) return count(name) > 0;
        if (c.biome() == Biome.ICY && all.getOrDefault("Wumpa", 0) > 0) return true;
        boolean bird = SafariList.BIRDS.contains(name);
        if (sparkled.contains(name) && !bird) return true;
        if (reported(c)) return bird ? foodHeld <= 0 : !name.equals("Gimmiegold") || coinsHeld <= 0;
        return bird ? foodDone() : switch (name) {
            case "Honeybug" -> nestsLeft == 0;
            case "Rockmite" -> moundsLeft == 0;
            case "Snoozle" -> wallsLeft == 0;
            case "Gimmiegold" -> coinsLeft() == 0 && checks(name) >= coinsWanted();
            default -> c.most() > 0 && checks(name) >= c.most() || checked.contains(name);
        };
    }

    /** @param wanted no Unique, as que o grupo não tem brilhantes, ou nulo para não conferir; capturas não mudam com isso */
    public boolean done(Critter c, Mode mode, Set<String> wanted) { return done(c, mode) && !(mode == Mode.UNIQUE && extra(c, wanted)); }

    /** Já capturada no Unique, mas falta olhar as outras. */
    public boolean extra(Critter c, Set<String> wanted) { return wanted != null && checks.contains(c.name()) && wanted.contains(c.name()) && !looked(c); }

    /** Se ela ainda aparece na lista do que falta. No Full Clear, o contador pode já estar completo. */
    public boolean pending(Critter c, Mode mode) { return mode == Mode.FULL ? !proven(c) : !done(c, mode); }

    /**
     * O que alguém do grupo ainda não tem brilhante.
     *
     * @param has o que cada um tem; nulo para quem ainda não se sabe, e vazio para quem não tem nenhuma
     * @param just descobertas nesta sessão, que o perfil ainda não mostra
     * @return nulo enquanto falta saber de alguém
     */
    public static Set<String> needed(Collection<Set<String>> has, Set<String> just) {
        if (has.isEmpty() || has.stream().anyMatch(java.util.Objects::isNull)) return null;
        Set<String> left = new HashSet<>();
        for (Biome b : Biome.values()) for (Critter c : b.critters()) if (!just.contains(c.key()) && has.stream().anyMatch(h -> !h.contains(c.key()))) left.add(c.name());
        return left;
    }

    /** @param wanted no Sparkling, as que ainda faltam descobrir; nos outros modos não importa */
    public List<Critter> missing(Biome biome, Mode mode, Set<String> wanted) {
        // Falta a Wumpa: ela só acorda com uma de cada das outras
        boolean wake = mode == Mode.SPARKLING && biome == Biome.ICY && wanted.contains("Wumpa") && !wumpaAwake;
        return biome.critters().stream().filter(c -> mode == Mode.SPARKLING && !wanted.contains(c.name()) ? wake && count(c.name()) == 0 : pending(c, mode)).toList();
    }

    public int done(Biome biome, Mode mode, Set<String> wanted) { return (int) wanted(biome, mode, wanted).stream().filter(c -> done(c, mode, wanted)).count(); }

    public static List<Critter> wanted(Biome biome, Mode mode, Set<String> wanted) {
        return mode == Mode.SPARKLING ? biome.critters().stream().filter(c -> wanted.contains(c.name())).toList() : biome.critters();
    }

    // ---- tempo

    public Biome here() { return here; }

    /** Se este bioma já foi visitado e olhado: antes disso, não se afirma que falta algo nele. */
    public boolean looked(Biome biome) { return visited.contains(biome); }

    /** O bioma está pronto pelo que você conferiu, ou porque alguém avisou de lá. */
    public boolean ready(Biome biome, Mode mode, Set<String> wanted) {
        return wanted(biome, mode, wanted).stream().allMatch(c -> mode == Mode.UNIQUE ? done(c, mode) : !pending(c, mode));
    }

    public boolean over() { return end >= 0; }

    public long time(long now) { return Math.max(0, (end < 0 ? now : end) - start); }

    /** Trava a marca de cada bioma na primeira vez em que ele fica pronto. */
    private void measure(long now) {
        if (end >= 0) return;
        long at = time(now);
        for (Biome b : Biome.values()) {
            if (b.critters().stream().allMatch(this::unique)) splits.get(Mode.UNIQUE).putIfAbsent(b, at);
            if (b.critters().stream().allMatch(this::full)) splits.get(Mode.FULL).putIfAbsent(b, at);
            if (b.critters().stream().allMatch(c -> own(c.name()) > 0)) mine.putIfAbsent(b, at);
        }
    }

    /** Em quanto tempo o bioma ficou pronto; nulo se ainda não ficou, ou se o modo não tem marca. */
    public Long split(Biome biome, Mode mode) { return mode == Mode.SPARKLING ? null : splits.get(mode).get(biome); }

    /** Em quanto tempo você capturou sozinho uma de cada; nulo se ainda não. */
    public Long mine(Biome biome) { return mine.get(biome); }
}
