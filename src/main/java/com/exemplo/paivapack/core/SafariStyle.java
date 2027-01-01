package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun.Mode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * O jeito de cada um no Critter Safari: como cada aviso aparece, o que some do chat, o nome que cada criatura ganha e quando as marcas
 * valem. As escolhas e o que vem de fábrica seguem o Sparkling Mutuals (LGPL-2.1).
 */
public final class SafariStyle {
    /** Cada aviso do Safari, com a cor e o som que vêm de fábrica. */
    public enum Notice {
        FULL_PARTY(0x9BE8BF, CHIME, SafariStyle.SOUND), BIOME(-1, CHIME, 0), RUN(0x9BE8BF, "Challenge Complete", 0), FOOD(0x9BE8BF, CHIME, 0), GEMS(0xFFC08A, CHIME, 0), LAKE(0x9BE8BF, CHIME, 0),
        COINS(0xFEE15C, CHIME, 0), INCENSE(0xD0A6FF, CHIME, 0), FEEDER(0xFF8A8A, CHIME, SafariStyle.SILENT), HIDEYHO(0xB48CFF, "Enchanting Table", 0), SPARKLING(0xFFD75E, "Amethyst Chime", 0),
        CONTEST(0x9BE8BF, MYSTERY, 0), FIVE(0xFEE15C, MYSTERY, 0), THREE(0xFFD58A, MYSTERY, 0), ONE(0xFFC08A, MYSTERY, 0), CONTEST_END(0xFF8A8A, MYSTERY, 0), MEDAL(0xFFFFFF, "Player Level Up", 0),
        TICKET(0x9BE8BF, "Melody: Victory March", 0), PARTY_READY(0x9BE8BF, "Melody: Celebration", 0);

        /** Negativa quando é a do bioma. */
        public final int color;
        public final String sound;
        /** Se ele vem de fábrica com texto e som, só o texto ou só o som. */
        public final int mode;

        Notice(int color, String sound, int mode) {
            this.color = color;
            this.sound = sound;
            this.mode = mode;
        }

        /** O brilho de uma sparkling não muda de tom no original; os outros avisos tocam um pouco mais agudos. */
        public double pitch() { return this == SPARKLING || this == MEDAL ? 1 : 1.2; }

        public int volume() { return this == SPARKLING || this == MEDAL ? 100 : 85; }

        public String label() {
            return switch (this) {
                case FULL_PARTY -> t("Grupo completo", "Full party joined");
                case BIOME -> t("Bioma completo", "Biome complete");
                case RUN -> t("Partida completa", "Run complete");
                case FOOD -> t("Toda a comida de ave coletada", "All bird food collected");
                case GEMS -> t("Todas as gemas prontas", "All gems ready");
                case LAKE -> t("Lago completo", "Lake cleared alert");
                case COINS -> t("Todas as moedas coletadas", "All coins collected");
                case INCENSE -> t("Todos os incensos prontos", "All incense ready");
                case FEEDER -> t("Comedouro vazio", "Bird feeder empty");
                case HIDEYHO -> t("Lugar do Hideyho", "Hideyho location");
                case SPARKLING -> t("Sparkling por perto", "Sparkling detection alert");
                case CONTEST -> t("Concurso começou", "Contest started");
                case FIVE -> t("Faltam 5 minutos", "5 minutes remaining");
                case THREE -> t("Faltam 3 minutos", "3 minutes remaining");
                case ONE -> t("Falta 1 minuto", "1 minute remaining");
                case CONTEST_END -> t("Concurso acabou", "Contest ended");
                case MEDAL -> t("Medalha Common garantida", "Common medal secured");
                case TICKET -> t("Ticket garantido", "Ticket earned");
                case PARTY_READY -> t("Grupo pronto", "Party Ready");
            };
        }

        /** O que sai escrito quando o jogador não escreveu nada: em inglês, as palavras do original. */
        public String usual() {
            return switch (this) {
                case FULL_PARTY -> t("Grupo completo!", "Full Party Joined!");
                case BIOME -> t("{biome} completo", "{biome} Complete");
                case RUN -> t("Partida completa", "Run Complete");
                case FOOD -> t("Toda a comida de ave coletada", "All Bird Food Collected");
                case GEMS -> t("Todas as gemas prontas", "All Gems Ready");
                case LAKE -> t("Lago completo", "Lake Cleared");
                case COINS -> t("Todas as moedas coletadas", "All Coins Collected");
                case INCENSE -> t("Todos os incensos prontos", "All Incense Ready");
                case FEEDER -> t("Comedouro vazio", "Birdfeeder Empty");
                case HIDEYHO -> "Hideyho: {place}";
                case SPARKLING -> "SPARKLING!";
                case CONTEST -> t("Concurso começou", "Contest Started");
                case FIVE -> t("Faltam 5 minutos", "5 Minutes Left");
                case THREE -> t("Faltam 3 minutos", "3 Minutes Left");
                case ONE -> t("Falta 1 minuto", "1 Minute Left");
                case CONTEST_END -> t("Concurso acabou", "Contest Ended");
                case MEDAL -> label();
                case TICKET -> t("Ticket {ticket} garantido!", "{ticket} Ticket Earned!");
                case PARTY_READY -> t("Grupo pronto", "Party Ready");
            };
        }
    }

    private static final String CHIME = "Note Block Chime", MYSTERY = "Melody: Mystery";

    /** Escrito e com som, só escrito ou só o som. */
    public static final int BOTH = 0, SILENT = 1, SOUND = 2;

    /** Os sons de um aviso, na ordem do original: o nome que aparece e o nome no jogo, ou a melodia. */
    public static final Map<String, String> SOUNDS = sounds();

    private static Map<String, String> sounds() {
        Map<String, String> all = new LinkedHashMap<>();
        all.put("Challenge Complete", "ui.toast.challenge_complete");
        all.put("Player Level Up", "entity.player.levelup");
        all.put("Experience Orb", "entity.experience_orb.pickup");
        all.put("Amethyst Chime", "block.amethyst_block.chime");
        all.put("Note Block Pling", "block.note_block.pling");
        all.put("Note Block Bell", "block.note_block.bell");
        all.put("Beacon Activate", "block.beacon.activate");
        all.put("Button Click", "ui.button.click");
        all.put("Totem Used", "item.totem.use");
        for (String one : List.of("Chime", "Xylophone", "Iron Xylophone", "Cow Bell", "Flute", "Harp", "Banjo", "Didgeridoo")) note(all, one);
        all.put("Enchanting Table", "block.enchantment_table.use");
        all.put("Ender Chest Open", "block.ender_chest.open");
        all.put("Firework Twinkle", "entity.firework_rocket.twinkle");
        for (String one : List.of("Bass", "Bass Drum", "Bit", "Guitar", "Hi-Hat", "Snare")) note(all, one);
        for (String one : AlertSong.names().subList(0, 8)) all.put("Melody: " + one, AlertSong.MARK + AlertSong.id(one));
        all.put("Anvil Land", "block.anvil.land");
        all.put("Arrow Hit", "entity.arrow.hit_player");
        all.put("Bell Ring", "block.bell.use");
        all.put("Brewing Complete", "block.brewing_stand.brew");
        all.put("Dragon Growl", "entity.ender_dragon.growl");
        all.put("Evoker Summon", "entity.evoker.prepare_summon");
        all.put("Firework Blast", "entity.firework_rocket.blast");
        all.put("Item Pickup", "entity.item.pickup");
        all.put("Lightning Thunder", "entity.lightning_bolt.thunder");
        all.put("Portal Travel", "block.portal.travel");
        for (String one : AlertSong.names().subList(8, 20)) all.put("Melody: " + one, AlertSong.MARK + AlertSong.id(one));
        return java.util.Collections.unmodifiableMap(all);
    }

    private static void note(Map<String, String> all, String name) {
        all.put("Note Block " + name, "block.note_block." + switch (name) { case "Bass Drum" -> "basedrum"; case "Hi-Hat" -> "hat"; default -> name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'); });
    }

    /** Os nomes curtos que uma versão anterior guardava. */
    private static final Map<String, String> OLD_SOUNDS = Map.ofEntries(Map.entry("chime", CHIME), Map.entry("pling", "Note Block Pling"), Map.entry("bell", "Note Block Bell"), Map.entry("harp", "Note Block Harp"),
            Map.entry("flute", "Note Block Flute"), Map.entry("bit", "Note Block Bit"), Map.entry("xylophone", "Note Block Xylophone"), Map.entry("cow bell", "Note Block Cow Bell"), Map.entry("amethyst", "Amethyst Chime"),
            Map.entry("level", "Player Level Up"), Map.entry("orb", "Experience Orb"), Map.entry("church bell", "Bell Ring"), Map.entry("beacon", "Beacon Activate"), Map.entry("anvil", "Anvil Land"), Map.entry("dragon", "Dragon Growl"),
            Map.entry("challenge", "Challenge Complete"));

    /** O nome da lista, não importa como foi escrito; o de um som do jogo fica em minúsculas. */
    private static String soundName(String typed) {
        String s = typed == null ? "" : typed.strip();
        for (String one : SOUNDS.keySet()) if (one.equalsIgnoreCase(s)) return one;
        s = s.toLowerCase(java.util.Locale.ROOT);
        return OLD_SOUNDS.containsKey(s) ? OLD_SOUNDS.get(s) : SOUND_ID.matcher(s).matches() ? s : "";
    }

    private static final Pattern SOUND_ID = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");
    /** Quanto um aviso fica na tela, de fábrica. */
    public static final double SECONDS = 2.5;
    static final int TEXT = 80;
    static final int NAME = 24;

    /** Como um aviso aparece. Vazio ou negativo é o que vem de fábrica. */
    public static final class Look {
        public boolean off;
        public String text = "";
        public int color = -1;
        public double seconds = SECONDS;
        public String sound = "";
        /** Negativo, ou zero no tom, é o do aviso. */
        public int volume = -1;
        public double pitch;
        public int mode = -1;

        private boolean plain() { return !off && text.isEmpty() && color < 0 && seconds == SECONDS && sound.isEmpty() && volume < 0 && pitch == 0 && mode < 0; }

        private void fix() {
            text = clean(text, TEXT);
            sound = soundName(sound);
            color = color < 0 ? -1 : color & 0xFFFFFF;
            seconds = HandLook.within(seconds, 1, 15, SECONDS);
            pitch = !Double.isFinite(pitch) || pitch <= 0 ? 0 : Math.clamp(pitch, 0.5, 2);
            volume = Math.clamp(volume, -1, 100);
            mode = Math.clamp(mode, -1, SOUND);
        }
    }

    /** Só os que fogem do que vem de fábrica. */
    public Map<Notice, Look> notices = new EnumMap<>(Notice.class);

    { quietFive(); }

    /** O original avisa a 3 e a 1 minuto do fim; o de 5 minutos existe, mas vem desligado. */
    void quietFive() { change(Notice.FIVE, l -> l.off = true); }

    /** As que não ganham o contorno brilhante, e as que ganham também uma caixa. Sem um nem outro, a criatura não tem marca nem nome. */
    public Set<String> noGlow = new LinkedHashSet<>();
    public Set<String> boxed = new LinkedHashSet<>();
    /** O monte do Rockmite com o contorno nele mesmo, em vez de uma caixa. */
    public boolean moundGlow = true;
    /** De quem é o nome em cima das criaturas: {@link #NO_TAG}, {@link #SERVER_TAG}, {@link #OWN_TAG} ou {@link #BOTH_TAGS}. */
    public int tag = OWN_TAG;
    public static final int NO_TAG = 0, SERVER_TAG = 1, OWN_TAG = 2, BOTH_TAGS = 3;

    public boolean marker() { return tag >= OWN_TAG; }

    /** O nome que o servidor escreve fica. */
    public boolean server() { return tag == SERVER_TAG || tag == BOTH_TAGS; }

    /** As que ficam só com o contorno. */
    public Set<String> nameless = new LinkedHashSet<>(Set.of("Litterbug"));
    public boolean pity;
    /** Com um Eagle incomum ou melhor, a incomum nunca escapa. */
    public boolean eagle;
    /** De que cor sai o nome: {@link #MARK}, {@link #FIRST}, {@link #TIER} ou {@link #FIXED}. */
    public int nameColor;
    public int nameFixed = 0xFFFFFF;
    /** Só marca o que está no bioma do jogador. */
    public boolean onlyHere = true;
    /** Os biomas em que nada é marcado. */
    public Set<SafariList.Biome> skip = EnumSet.noneOf(SafariList.Biome.class);
    public Map<SafariList.Biome, Integer> biomeColors = new EnumMap<>(SafariList.Biome.class);
    /** Os modos em que as marcas de criatura, e as do chão, descansam. */
    public Set<Mode> noCritters = EnumSet.noneOf(Mode.class);
    public Set<Mode> noDrops = EnumSet.noneOf(Mode.class);
    /** As que ainda pedem conferência no Unique depois da primeira captura. */
    public Set<String> checks = new LinkedHashSet<>(SafariRun.EXTRA);
    /** Casas depois do segundo, nos tempos: 0 a 3. */
    public int decimals = 3;
    public boolean session = true;
    /** Onde os painéis aparecem: 0 só dentro do Safari, 1 também na entrada, 2 sempre. */
    public int where = 1;
    /** O que o painel de progresso mostra além dos biomas. */
    public boolean showProfit = true;
    public boolean showHotspot;
    public boolean tracks = true;
    /** Cada linha do progresso: 0 barra e número, 1 só o número, 2 escondida. A linha de tudo é "ALL". */
    public Map<String, Integer> progress = new LinkedHashMap<>();
    /** As linhas dos objetivos que o jogador tirou. */
    public Set<Goal> noGoals = EnumSet.noneOf(Goal.class);
    public boolean remindCatch = true;
    public boolean remindSparkling = true;
    public boolean moundStats;
    /** O concurso da Miria mostra a faixa e os pontos. */
    public boolean bracket = true;
    public boolean score = true;
    /** Onde está cada armadillo, fora do Full Clear. */
    public boolean armadilloUnique;
    /** O painel de hotspots mostra o grupo todo, e não só o jogador. */
    public boolean allHotspots = true;
    public boolean biomeRims;
    /** Os modos em que as que rendem não ganham marca por isso, e as que não contam como "rende". */
    public Set<Mode> noPaid = EnumSet.noneOf(Mode.class);
    public Set<String> notPaid = new LinkedHashSet<>();
    /** No modo Sparkling, as fáceis de conferir continuam marcadas mesmo que o grupo já tenha a sparkling delas. */
    public boolean scanAll;
    public boolean awardSound = true;

    /** As linhas do painel de objetivos, na ordem dele. */
    public enum Goal { STARTING, WUMPA, NESTS, FOOD, FOODS, FEEDER, BIRDS, PODIUMS, WALLS, MOUNDS, COINS, GAZERS, CONFIRM, COMPLETE }
    public boolean bars = true;
    /** Os recordes que não vão para o chat. */
    public Set<Best> noBests = EnumSet.noneOf(Best.class);
    /** Comemora também a sparkling que o jogador já tinha. */
    public boolean feastAlways;
    public Feast feast = Feast.preset(0);
    public Map<String, Feast> feasts = new LinkedHashMap<>();

    public static final int MARK = 0, FIRST = 1, TIER = 2, FIXED = 3;
    public static final int FEASTS = 12;

    /** Cada tipo de recorde que pode ir para o chat. */
    public enum Best { SOLO, DUO, SEEN_SOLO, SEEN_DUO, WUMPA_SOLO, WUMPA_DUO, WUMPA_SEEN_SOLO, WUMPA_SEEN_DUO, FULL, UNIQUE, PARTY;
        /** @param seen foi outra pessoa do grupo */
        public static Best of(String critter, boolean alone, boolean seen) { return values()[(critter.equals("Wumpa") ? 4 : 0) + (seen ? 2 : 0) + (alone ? 0 : 1)]; }

        public String label() {
            return switch (this) {
                case SOLO -> t("Doomspiral: as suas sozinho", "Doomspiral: your solo catches");
                case DUO -> t("Doomspiral: as suas em dupla", "Doomspiral: your duo catches");
                case SEEN_SOLO -> t("Doomspiral: as de outro, sozinho", "Doomspiral: observed solo catches");
                case SEEN_DUO -> t("Doomspiral: as de outros, em dupla", "Doomspiral: observed duo catches");
                case WUMPA_SOLO -> t("Wumpa: as suas sozinho", "Wumpa: your solo catches");
                case WUMPA_DUO -> t("Wumpa: as suas em dupla", "Wumpa: your duo catches");
                case WUMPA_SEEN_SOLO -> t("Wumpa: as de outro, sozinho", "Wumpa: observed solo catches");
                case WUMPA_SEEN_DUO -> t("Wumpa: as de outros, em dupla", "Wumpa: observed duo catches");
                case FULL -> t("Biomas no Full Clear", "Full Clear biome PBs");
                case UNIQUE -> t("Biomas no Unique", "Unique Run biome PBs");
                case PARTY -> t("Biomas no Unique, do grupo", "Party Unique Run biome PBs");
            };
        }
    }

    // ---- avisos

    public Look look(Notice n) {
        Look l = notices.get(n);
        return l == null ? new Look() : l;
    }

    /** Muda um aviso; o que volta ao normal sai do arquivo. */
    public void change(Notice n, java.util.function.Consumer<Look> job) {
        Look l = look(n);
        job.accept(l);
        l.fix();
        if (l.plain()) notices.remove(n);
        else notices.put(n, l);
    }

    /** O texto do aviso com o bioma, a criatura, o lugar ou o ticket no lugar da palavra entre chaves. */
    public String text(Notice n, Map<String, String> words) {
        String s = look(n).text;
        if (s.isEmpty()) s = n.usual();
        for (var w : words.entrySet()) s = s.replace("{" + w.getKey() + "}", w.getValue());
        return s.replaceAll("\\{\\w+}", "").replaceAll(" {2,}", " ").strip();
    }

    /** O nome do som no jogo. */
    public String sound(Notice n) {
        String s = look(n).sound;
        if (s.isEmpty()) s = n.sound;
        return SOUNDS.getOrDefault(s, s);
    }

    public double pitch(Notice n) {
        double p = look(n).pitch;
        return p > 0 ? p : n.pitch();
    }

    public int volume(Notice n) { return look(n).volume < 0 ? n.volume() : look(n).volume; }

    public int mode(Notice n) { return look(n).mode < 0 ? n.mode : look(n).mode; }

    // ---- nomes

    /** Quantas cápsulas garantem esta raridade; 1 é sempre na primeira. */
    public static int sure(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> 2;
            case "RARE" -> 3;
            case "EPIC" -> 5;
            case "LEGENDARY" -> 20;
            default -> 1;
        };
    }

    /**
     * O que vai escrito em cima da criatura.
     *
     * @param name o nome que aparece na tela
     * @param tries cápsulas jogadas nela desde a última captura
     */
    public String label(Critter c, String name, int tries) {
        int sure = sure(c.tier());
        boolean count = pity && sure > 1 && !(eagle && c.tier().equals("UNCOMMON")) && !c.name().equals("Hideyho");
        return name + (count ? " " + Math.max(0, tries) + "/" + sure : "");
    }

    /** @param mark a cor do contorno @param caught se alguém do grupo já pegou uma */
    public int nameColor(Critter c, int mark, boolean caught) {
        return switch (nameColor) {
            case FIRST -> caught ? 0x55FF55 : 0xFF7777;
            case TIER -> Rarity.soft(c.tier());
            case FIXED -> nameFixed;
            default -> mark;
        };
    }

    public static String clean(String text, int most) {
        if (text == null) return "";
        String s = text.replaceAll("§.", "").replaceAll("[\\p{Cntrl}\\p{Cf}]", "").strip();
        return s.codePointCount(0, s.length()) <= most ? s : s.substring(0, s.offsetByCodePoints(0, most)).strip();
    }

    // ---- o arquivo

    /** Um arquivo mexido à mão, ou de outra pessoa, não pode trazer escolhas que não existem. */
    void fill() {
        notices = notices == null ? new EnumMap<>(Notice.class) : notices;
        notices.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        notices.values().forEach(Look::fix);
        notices.values().removeIf(Look::plain);
        nameless = critters(nameless);
        noGlow = critters(noGlow);
        boxed = critters(boxed);
        tag = Math.clamp(tag, NO_TAG, BOTH_TAGS);
        checks = checks == null ? new LinkedHashSet<>(SafariRun.EXTRA) : critters(checks);
        checks.retainAll(SafariRun.OPEN_CHECKS);
        nameColor = Math.clamp(nameColor, MARK, FIXED);
        nameFixed &= 0xFFFFFF;
        skip = kept(SafariList.Biome.class, skip);
        biomeColors = biomeColors == null ? new EnumMap<>(SafariList.Biome.class) : biomeColors;
        biomeColors.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
        biomeColors.replaceAll((k, v) -> v & 0xFFFFFF);
        noCritters = kept(Mode.class, noCritters);
        noPaid = kept(Mode.class, noPaid);
        if (notPaid == null) notPaid = new LinkedHashSet<>();
        notPaid.removeIf(n -> n == null || SafariList.named(n) == null);
        noDrops = kept(Mode.class, noDrops);
        noBests = kept(Best.class, noBests);
        decimals = Math.clamp(decimals, 0, 3);
        where = Math.clamp(where, 0, 2);
        progress = progress == null ? new LinkedHashMap<>() : new LinkedHashMap<>(progress);
        progress.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || e.getValue() < 0 || e.getValue() > 2);
        noGoals = kept(Goal.class, noGoals);
        feast = feast == null ? Feast.preset(0) : feast.fixed();
        Map<String, Feast> made = new LinkedHashMap<>();
        if (feasts != null) feasts.forEach((k, v) -> {
            String name = clean(k, NAME);
            if (!name.isEmpty() && v != null && made.size() < FEASTS) made.put(name, v.fixed());
        });
        feasts = made;
    }

    /** O Gson devolve um conjunto comum, e um nome que não existe vira nulo. */
    static <E extends Enum<E>> Set<E> kept(Class<E> type, Set<E> from) {
        Set<E> all = EnumSet.noneOf(type);
        if (from != null) for (E e : new ArrayList<>(from)) if (e != null) all.add(e);
        return all;
    }

    private static Set<String> critters(Set<String> from) {
        Set<String> all = new LinkedHashSet<>();
        if (from != null) for (String s : from) if (s != null && SafariList.named(s) != null) all.add(SafariList.named(s).name());
        return all;
    }

    /** A cor do bioma que o jogador escolheu, ou a de fábrica. */
    public int tint(SafariList.Biome b, int usual) { return biomeColors.getOrDefault(b, usual); }

    /** Um tempo com as casas escolhidas. */
    public String clock(long ms) {
        long s = Math.max(0, ms) / 1000;
        String main = s >= 3600 ? s / 3600 + ":" + two(s / 60 % 60) + ":" + two(s % 60) : s / 60 + ":" + two(s % 60);
        if (decimals == 0) return main;
        return main + "." + String.format(java.util.Locale.ROOT, "%03d", Math.max(0, ms) % 1000).substring(0, decimals);
    }

    private static String two(long n) { return (n < 10 ? "0" : "") + n; }

    /** As que dá para pedir conferência, na ordem do mapa. */
    public static List<String> open() { return SafariList.all().stream().map(Critter::name).filter(SafariRun.OPEN_CHECKS::contains).toList(); }
}
