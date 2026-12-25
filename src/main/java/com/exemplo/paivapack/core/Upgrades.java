package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.WornItem.Stat;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que comprar para ficar mais forte: o ganho de cada melhoria pelas fórmulas do jogo, e o melhor uso de uma quantia.
 * Ficam de fora o que o jogo não mostra em número: bônus de conjunto, habilidades e encantamentos de dano em porcentagem.
 */
public final class Upgrades {
    public enum Goal { HIT, MAGIC, LIFE }

    public enum Mode { OUT, DUNGEON, MASTER }

    public enum Kind { POWER, ACCESSORY, RECOMB, BOOK, STAR, GEM, ENCHANT, REFORGE }

    /**
     * @param item  o que comprar, na lista de preços; vazio se não se compra nada
     * @param place onde vai: o nome da peça, do acessório ou do poder
     * @param group de cada grupo só um vale; vazio se não disputa com nada
     * @param after a melhoria que precisa vir antes, ou vazio
     * @param cost  de uma unidade
     * @param times quantas cabem
     * @param gives o que uma unidade dá
     * @param power quanto de Accessory Power uma unidade dá
     */
    public record Upgrade(Kind kind, String key, String item, String place, String group, String after, double cost, int times, Map<Stat, Double> gives, double power) {
        public State apply(State from, int n, Goal goal) {
            State next = from.with(gives, n);
            if (kind == Kind.POWER) return next.power(from.power, place);
            return power == 0 ? next : next.power(from.power + power * n, from.maxwell).with(tuning(from, goal), power * n / 10);
        }

        public double gain(State from, Goal goal, int n) { return apply(from, n, goal).value(goal) / from.value(goal) - 1; }

        /** Quanto custa cada 1% com todas as unidades. */
        public double percent(State from, Goal goal) { return cost * times / (gain(from, goal, times) * 100); }
    }

    /** @param gain quanto este passo acrescenta depois dos anteriores */
    public record Step(Upgrade upgrade, int times, double gain) {
        public double cost() { return upgrade.cost * times; }
    }

    public record Plan(List<Step> steps, State after, double cost, double gain) { }

    /** Como o jogador está. Imutável: cada melhoria devolve outro. */
    public static final class State {
        private final double[] stats;
        private final double power;
        private final String maxwell;
        private final double scaling;
        private final Mode mode;

        private State(double[] stats, double power, String maxwell, double scaling, Mode mode) {
            this.stats = stats;
            this.power = power;
            this.maxwell = maxwell;
            this.scaling = scaling;
            this.mode = mode;
        }

        /**
         * @param shown   o que o menu /stats mostrou, já com a arma na mão
         * @param weapon  a arma, ou nulo
         * @param worn    tudo o que está em uso, com a arma; dentro da dungeon estas peças valem mais
         * @param maxwell o poder escolhido, ou vazio se não se sabe
         * @param scaling quanto a inteligência conta na habilidade da arma
         */
        public static State of(Map<Stat, Double> shown, WornItem weapon, List<WornItem> worn, double power, String maxwell, Mode mode, double scaling) {
            double[] stats = new double[Stat.values().length];
            shown.forEach((stat, n) -> stats[stat.ordinal()] = n);
            if (mode != Mode.OUT) for (WornItem w : worn) w.stats().forEach((stat, n) -> stats[stat.ordinal()] += w.dungeon().get(stat) - n);
            stats[Stat.DMG.ordinal()] = weapon == null ? 0 : (mode == Mode.OUT ? weapon.stats() : weapon.dungeon()).getOrDefault(Stat.DMG, 0.0);
            return new State(stats, power, maxwell, scaling, mode);
        }

        public double stat(Stat s) { return stats[s.ordinal()]; }

        public double power() { return power; }

        public String maxwell() { return maxwell; }

        State with(Map<Stat, Double> more) { return with(more, 1); }

        private State with(Map<Stat, Double> more, double times) {
            if (more.isEmpty() || times == 0) return this;
            double[] next = stats.clone();
            more.forEach((stat, n) -> next[stat.ordinal()] += n * times);
            return new State(next, power, maxwell, scaling, mode);
        }

        /** Outro Accessory Power ou outro poder: sai o que o antigo dava, entra o que o novo dá. */
        private State power(double now, String name) {
            Power old = table().powers.get(maxwell);
            Power next = table().powers.get(name);
            if (old == null || next == null) return new State(stats, now, name, scaling, mode);
            double[] after = stats.clone();
            double before = multiplier(power);
            double then = multiplier(now);
            old.each.forEach((stat, n) -> after[stat.ordinal()] -= n * before);
            next.each.forEach((stat, n) -> after[stat.ordinal()] += n * then);
            if (old != next) {
                old.bonus.forEach((stat, n) -> after[stat.ordinal()] -= n);
                next.bonus.forEach((stat, n) -> after[stat.ordinal()] += n);
            }
            return new State(after, now, name, scaling, mode);
        }

        /** Dano médio de um golpe, multiplicador da magia ou vida efetiva. Só serve para comparar com outro estado. */
        public double value(Goal goal) {
            return switch (goal) {
                case HIT -> (5 + stat(Stat.DMG)) * (1 + stat(Stat.STR) / 100) * (1 + Math.clamp(stat(Stat.CC), 0, 100) / 100 * stat(Stat.CD) / 100);
                case MAGIC -> (1 + stat(Stat.INT) / 100 * scaling) * (1 + stat(Stat.AD) / 100);
                case LIFE -> stat(Stat.HP) * (1 + stat(Stat.DEF) / 100);
            };
        }
    }

    private record Power(String stone, int combat, Map<Stat, Double> each, Map<Stat, Double> bonus) { }

    /** @param group onde a pedra serve: um tipo de peça ou uma peça só */
    private record Stone(String id, Reforges.Reforge reforge, String group, boolean ability, double[] costs) { }

    private record Stars(String essence, int[] amounts, Map<Integer, Map<String, Integer>> items) { }

    /** @param each qualidade → valor em cada raridade */
    private record Gem(Stat stat, Map<String, double[]> each) { }

    private record Table(Map<String, Power> powers, List<Stone> stones, Map<String, Stars> stars, Map<String, Gem> gems, Map<String, Double> removal, Map<String, Double> scaling) { }

    private static final int STONES = 9;
    private static final int STAR_BLOCK = 5;
    private static final int MYTHIC = 5;
    private static final int ROUNDS = 400;
    private static final double SCALING = 0.3;
    private static final double NOTHING = 1e-7;
    private static final List<String> QUALITIES = List.of("ROUGH", "FLAWED", "FINE", "FLAWLESS", "PERFECT");
    private static final List<String> MASTER = List.of("FIRST", "SECOND", "THIRD", "FOURTH", "FIFTH");
    private static final Map<String, List<String>> SLOTS = Map.of("COMBAT", List.of("JASPER", "SAPPHIRE", "RUBY", "AMETHYST", "ONYX"), "OFFENSIVE", List.of("JASPER", "SAPPHIRE"),
            "DEFENSIVE", List.of("RUBY", "AMETHYST"), "UNIVERSAL", List.of("JASPER", "SAPPHIRE", "RUBY", "AMETHYST", "ONYX"));
    private static final Map<Stat, Double> TUNING = Map.of(Stat.HP, 5.0, Stat.DEF, 1.0, Stat.STR, 1.0, Stat.CD, 1.0, Stat.CC, 0.2, Stat.INT, 2.0);
    /** Os encantamentos que dão atributo, e o total de cada nível. */
    private static final Map<String, double[]> ENCHANTS = Map.of("critical", new double[] {0, 10, 20, 30, 40, 50, 70, 100},
            "growth", new double[] {0, 15, 30, 45, 60, 75, 90, 105}, "protection", new double[] {0, 4, 8, 12, 16, 20, 25, 30});
    private static final Map<String, Stat> ENCHANT_STAT = Map.of("critical", Stat.CD, "growth", Stat.HP, "protection", Stat.DEF);
    private static final Pattern POWER = Pattern.compile("(?:Accessory|Magical) Power: ([\\d,]+)|Total: ([\\d,]+) (?:Accessory|Magical) Power");
    private static final Pattern NAME = Pattern.compile("Selected Power: (.+)|You selected the (.+?) (?:power )?for your Accessory Bag!|Your selected power was set to (.+)!");
    private static Table table;

    private Upgrades() { }

    static double multiplier(double power) { return power <= 0 ? 0 : 29.97 * Math.pow(Math.log(0.0019 * power + 1), 1.2); }

    private static synchronized Table table() {
        if (table != null) return table;
        Table t = new Table(new LinkedHashMap<>(), new ArrayList<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>());
        try (var in = new BufferedReader(new InputStreamReader(Upgrades.class.getResourceAsStream("/assets/paivapack/dados/melhorias.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) read(t, line.split("\t", -1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return table = t;
    }

    private static void read(Table t, String[] cell) {
        switch (cell[0]) {
            case "P" -> t.powers.put(cell[1], new Power(cell[2].equals("-") ? "" : cell[2], Integer.parseInt(cell[3]), stats(cell[4]), stats(cell[5])));
            case "R" -> {
                Map<String, double[]> each = new LinkedHashMap<>();
                for (String pair : cell[6].split(" ")) each.put(pair.substring(0, pair.indexOf('=')), numbers(pair.substring(pair.indexOf('=') + 1)));
                t.stones.add(new Stone(cell[1], new Reforges.Reforge(cell[3], cell[2], each), cell[3], cell[4].equals("S"), numbers(cell[5])));
            }
            case "E" -> {
                Map<Integer, Map<String, Integer>> items = new HashMap<>();
                if (!cell[4].isEmpty()) for (String star : cell[4].split(" ")) {
                    Map<String, Integer> wanted = new LinkedHashMap<>();
                    for (String one : star.substring(star.indexOf(':') + 1).split(",")) wanted.put(one.substring(0, one.lastIndexOf(':')), Integer.parseInt(one.substring(one.lastIndexOf(':') + 1)));
                    items.put(Integer.parseInt(star.substring(0, star.indexOf(':'))), wanted);
                }
                double[] amounts = numbers(cell[3]);
                int[] whole = new int[amounts.length];
                for (int i = 0; i < whole.length; i++) whole[i] = (int) amounts[i];
                t.stars.put(cell[1], new Stars("ESSENCE_" + cell[2], whole, items));
            }
            case "G" -> {
                t.gems.computeIfAbsent(cell[1], k -> new Gem(code(cell[2]), new HashMap<>())).each.put(cell[3], numbers(cell[5]));
                t.removal.put(cell[3], Double.parseDouble(cell[4]));
            }
            case "A" -> t.scaling.put(cell[1], Double.parseDouble(cell[2]));
            default -> { }
        }
    }

    /** O que cada estrela deste item pede, da primeira à última; vazio se ele não aceita. */
    static List<Map<String, Integer>> stars(String id) {
        Stars cost = table().stars.get(id);
        List<Map<String, Integer>> all = new ArrayList<>();
        for (int i = 0; cost != null && i < cost.amounts.length; i++) {
            Map<String, Integer> star = new LinkedHashMap<>();
            star.put(cost.essence, cost.amounts[i]);
            cost.items.getOrDefault(i + 1, Map.of()).forEach((k, n) -> star.merge(k, n, Integer::sum));
            all.add(star);
        }
        return all;
    }

    private static Stat code(String text) { return Stat.valueOf(text.toUpperCase(Locale.ROOT)); }

    private static double[] numbers(String text) {
        String[] parts = text.split("/");
        double[] all = new double[parts.length];
        for (int i = 0; i < all.length; i++) all[i] = Double.parseDouble(parts[i]);
        return all;
    }

    private static Map<Stat, Double> stats(String text) {
        Map<Stat, Double> all = new EnumMap<>(Stat.class);
        if (!text.isEmpty()) for (String pair : text.split(" ")) all.put(code(pair.substring(0, pair.indexOf('='))), Double.parseDouble(pair.substring(pair.indexOf('=') + 1)));
        return all;
    }

    // ---- o que os menus dizem ----

    /** O Accessory Power escrito em um menu, ou zero. */
    public static int readPower(List<String> lines) {
        for (String line : lines) {
            Matcher m = POWER.matcher(line);
            if (m.find()) return (int) Digits.large((m.group(1) != null ? m.group(1) : m.group(2)).replace(",", ""));
        }
        return 0;
    }

    /** O poder escolhido no Maxwell, ou nulo se a linha não fala dele ou se ele é desconhecido. */
    public static String readName(List<String> lines) {
        for (String line : lines) {
            Matcher m = NAME.matcher(line.strip());
            if (!m.matches()) continue;
            String name = (m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3)).strip();
            for (String known : names()) if (known.equalsIgnoreCase(name)) return known;
        }
        return null;
    }

    /** Todos os poderes, sempre na mesma ordem. */
    public static List<String> names() { return List.copyOf(table().powers.keySet()); }

    /** Quanto a inteligência conta na habilidade desta arma. As que a lista do Hypixel não traz usam 0,3, o valor do Wither Impact. */
    public static double scaling(String weapon) {
        for (var e : table().scaling.entrySet()) if (weapon.endsWith(e.getKey())) return e.getValue();
        return SCALING;
    }

    /** Os poderes que já vêm com o Maxwell. Não há fonte aberta para os números deles, então o mod não os compara. */
    public static boolean starter(String power) {
        Power p = table().powers.get(power);
        return p != null && p.stone.isEmpty();
    }

    /** O nível de Combat que o poder pede. */
    public static int combat(String power) {
        Power p = table().powers.get(power);
        return p == null ? 0 : p.combat;
    }

    // ---- as melhorias ----

    public static Upgrade accessory(String id, String name, double cost, int power) {
        return new Upgrade(Kind.ACCESSORY, "acessorio:" + id, id, name, "", "", cost, 1, Map.of(), power);
    }

    /** Subir a raridade de acessórios iguais em ganho. @param tier a raridade de agora */
    public static Upgrade recombobulate(String tier, int many, int power, double cost) {
        return new Upgrade(Kind.RECOMB, "recomb:" + tier, "RECOMBOBULATOR_3000", tier, "", "", cost, many, Map.of(), power);
    }

    /** @param combat o nível de Combat do jogador, ou menos que zero se não se sabe */
    public static List<Upgrade> powers(State now, Goal goal, ToDoubleFunction<String> price, int combat) {
        List<Upgrade> all = new ArrayList<>();
        if (now.power <= 0 || !table().powers.containsKey(now.maxwell) || starter(now.maxwell)) return all;
        table().powers.forEach((name, p) -> {
            if (starter(name) || name.equals(now.maxwell)) return;
            double cost = price.applyAsDouble(p.stone) * STONES;
            if (cost <= 0 || combat >= 0 && combat < p.combat) return;
            keep(all, new Upgrade(Kind.POWER, "poder:" + name, p.stone, name, "poder", "", cost, 1, Map.of(), 0), now, goal);
        });
        return all;
    }

    /** Tudo o que ainda cabe nestas peças, ajuda o objetivo e tem preço. */
    public static List<Upgrade> all(State now, List<WornItem> worn, Goal goal, ToDoubleFunction<String> price) {
        List<Upgrade> all = new ArrayList<>();
        for (int i = 0; i < worn.size(); i++) {
            WornItem w = worn.get(i);
            Finder f = new Finder(all, now, goal, price, w, i + ":");
            f.books();
            f.stars();
            f.gems();
            f.enchants();
            f.reforge();
            f.recombobulate();
        }
        return all;
    }

    private static boolean keep(List<Upgrade> all, Upgrade u, State now, Goal goal) {
        if (!(u.gain(now, goal, u.times) > NOTHING)) return false;
        all.add(u);
        return true;
    }

    /** As melhorias de uma peça. @param at distingue duas peças com o mesmo nome */
    private record Finder(List<Upgrade> all, State now, Goal goal, ToDoubleFunction<String> price, WornItem w, String at) {
        private int count(String name) { return w.counts().getOrDefault(name, 0); }

        private boolean add(Kind kind, String what, String item, String group, String after, double cost, int times, Map<Stat, Double> gives) {
            return cost > 0 && times > 0 && keep(all, new Upgrade(kind, at + what, item, w.name(), group.isEmpty() ? "" : at + group, after, cost, times, gives, 0), now, goal);
        }

        /** Dentro da dungeon, o que se põe na peça cresce com ela. */
        private Map<Stat, Double> grown(Map<Stat, Double> gives) {
            if (now.mode == Mode.OUT || w.boost() == 1) return gives;
            Map<Stat, Double> more = new EnumMap<>(Stat.class);
            gives.forEach((stat, n) -> more.put(stat, stat.flat() ? n : n * w.boost()));
            return more;
        }

        void books() {
            if (!w.weapon() && !w.group().equals("ARMOR")) return;
            Map<Stat, Double> each = grown(w.weapon() ? Map.of(Stat.STR, 2.0, Stat.DMG, 2.0) : Map.of(Stat.HP, 4.0, Stat.DEF, 2.0));
            int used = count("hot_potato_count");
            boolean first = add(Kind.BOOK, "batata", "HOT_POTATO_BOOK", "", "", price.applyAsDouble("HOT_POTATO_BOOK"), 10 - used, each);
            if (used >= 10 || first) add(Kind.BOOK, "fumegante", "FUMING_POTATO_BOOK", "", first ? at + "batata" : "", price.applyAsDouble("FUMING_POTATO_BOOK"), 15 - Math.max(10, used), each);
            if (w.weapon() && count("art_of_war_count") == 0) add(Kind.BOOK, "guerra", "THE_ART_OF_WAR", "", "", price.applyAsDouble("THE_ART_OF_WAR"), 1, grown(Map.of(Stat.STR, 5.0)));
            if (!w.weapon() && count("artOfPeaceApplied") == 0) add(Kind.BOOK, "paz", "THE_ART_OF_PEACE", "", "", price.applyAsDouble("THE_ART_OF_PEACE"), 1, grown(Map.of(Stat.HP, 40.0)));
        }

        void stars() {
            Stars cost = table().stars.get(w.id());
            boolean dungeon = w.boost() > 1;
            int has = Math.max(count("upgrade_level"), count("dungeon_item_level"));
            String before = "";
            int top = cost == null ? 0 : Math.min(cost.amounts.length, dungeon ? STAR_BLOCK : cost.amounts.length);
            for (int star = has + 1; star <= top; star++) {
                double coins = cost.amounts[star - 1] * price.applyAsDouble(cost.essence);
                if (coins <= 0) return;
                for (var e : cost.items.getOrDefault(star, Map.of()).entrySet()) {
                    double one = e.getKey().equals("SKYBLOCK_COIN") ? 1 : price.applyAsDouble(e.getKey());
                    if (one <= 0) return; // falta o preço de uma parte: o custo sairia errado
                    coins += one * e.getValue();
                }
                if (!add(Kind.STAR, "estrela" + star, cost.essence, "", before, coins, 1, part(dungeon && now.mode != Mode.OUT ? 0.1 : 0.02 / (1 + 0.02 * has)))) return;
                before = at + "estrela" + star;
            }
            if (!dungeon || now.mode != Mode.MASTER || has < STAR_BLOCK && before.isEmpty()) return;
            for (int star = Math.max(has, STAR_BLOCK); star < 2 * STAR_BLOCK; star++) {
                String id = MASTER.get(star - STAR_BLOCK) + "_MASTER_STAR";
                if (!add(Kind.STAR, id, id, "", before, price.applyAsDouble(id), 1, part(0.05))) return;
                before = at + id;
            }
        }

        private Map<Stat, Double> part(double of) {
            Map<Stat, Double> gives = new EnumMap<>(Stat.class);
            w.stats().forEach((stat, n) -> gives.put(stat, n * of));
            return gives;
        }

        void gems() {
            w.gems().forEach((slot, quality) -> {
                if (slot.endsWith("_gem")) return;
                String gem = w.gems().getOrDefault(slot + "_gem", slot.replaceFirst("_\\d+$", ""));
                if (QUALITIES.contains(quality)) gem(slot, gem, quality);
            });
            for (String slot : w.open()) {
                if (w.gems().containsKey(slot)) continue;
                String kind = slot.replaceFirst("_\\d+$", "");
                for (String gem : SLOTS.getOrDefault(kind, List.of(kind))) gem(slot, gem, "");
            }
        }

        private void gem(String slot, String name, String quality) {
            Gem gem = table().gems.get(name);
            if (gem == null) return;
            double has = quality.isEmpty() ? 0 : gem.each.get(quality)[w.rarity()];
            for (int q = QUALITIES.indexOf(quality) + 1; q < QUALITIES.size(); q++) {
                String next = QUALITIES.get(q);
                String id = next + "_" + name + "_GEM";
                double coins = price.applyAsDouble(id);
                if (coins > 0) add(Kind.GEM, slot + ":" + id, id, slot, "", coins + table().removal.getOrDefault(quality, 0.0), 1, grown(Map.of(gem.stat, gem.each.get(next)[w.rarity()] - has)));
            }
        }

        void enchants() {
            if (w.enchants().isEmpty()) return;
            ENCHANTS.forEach((id, each) -> {
                if (id.equals("critical") ? !w.group().equals("SWORD") : !w.group().equals("ARMOR")) return;
                int has = Math.min(w.enchants().getOrDefault(id, 0), each.length - 1);
                for (int level = has + 1; level < each.length; level++) {
                    String book = "ENCHANTMENT_" + id.toUpperCase(Locale.ROOT) + "_" + level;
                    add(Kind.ENCHANT, id + level, book, id, "", price.applyAsDouble(book), 1, grown(Map.of(ENCHANT_STAT.get(id), each[level] - each[has])));
                }
            });
        }

        /** O reforge de agora: do ferreiro ou de pedra; nulo se não há ou se não se sabe qual é. */
        private Reforges.Reforge reforged() {
            if (w.reforge().isEmpty()) return null;
            for (Stone s : table().stones) if (fits(s) && s.reforge.is(w.reforge())) return s.reforge;
            for (Reforges.Reforge r : Reforges.all()) if (r.group().equals(w.group()) && r.is(w.reforge())) return r;
            return null;
        }

        private boolean fits(Stone s) { return s.group.equals(w.group()) || s.group.equals(w.type()); }

        private Map<Stat, Double> stats(Reforges.Reforge r, int rarity) {
            Map<Stat, Double> all = new EnumMap<>(Stat.class);
            if (r != null) r.stats().forEach((code, each) -> {
                for (Stat s : Stat.values()) if (s.name().equalsIgnoreCase(code)) all.put(s, each[rarity]);
            });
            return all;
        }

        private static Map<Stat, Double> less(Map<Stat, Double> a, Map<Stat, Double> b) {
            Map<Stat, Double> all = new EnumMap<>(a);
            b.forEach((stat, n) -> all.merge(stat, -n, Double::sum));
            return all;
        }

        /** Um reforge com habilidade própria nunca é trocado: a conta não veria o que se perde. */
        void reforge() {
            Reforges.Reforge has = reforged();
            if (has == null && !w.reforge().isEmpty()) return;
            for (Stone s : table().stones) if (s.reforge == has && s.ability) return;
            for (Stone s : table().stones) {
                double stone = price.applyAsDouble(s.id);
                if (s.reforge == has || !fits(s) || stone <= 0) continue;
                add(Kind.REFORGE, "reforge:" + s.id, s.id, "reforge", "", stone + s.costs[w.rarity()], 1, grown(less(stats(s.reforge, w.rarity()), stats(has, w.rarity()))));
            }
        }

        void recombobulate() {
            if (count("rarity_upgrades") > 0 || w.rarity() >= MYTHIC || w.group().isEmpty()) return;
            Reforges.Reforge has = reforged();
            Map<Stat, Double> gives = less(stats(has, w.rarity() + 1), stats(has, w.rarity()));
            w.gems().forEach((slot, quality) -> {
                Gem gem = slot.endsWith("_gem") ? null : table().gems.get(w.gems().getOrDefault(slot + "_gem", slot.replaceFirst("_\\d+$", "")));
                double[] each = gem == null ? null : gem.each.get(quality);
                if (each != null) gives.merge(gem.stat, each[w.rarity() + 1] - each[w.rarity()], Double::sum);
            });
            add(Kind.RECOMB, "recomb", "RECOMBOBULATOR_3000", "", "", price.applyAsDouble("RECOMBOBULATOR_3000"), 1, grown(gives));
        }
    }

    /** Um ponto de ajuste, onde ele rende mais para o objetivo. */
    private static Map<Stat, Double> tuning(State from, Goal goal) {
        Map<Stat, Double> best = Map.of();
        double most = from.value(goal);
        for (var e : TUNING.entrySet()) {
            Map<Stat, Double> one = Map.of(e.getKey(), e.getValue());
            double value = from.with(one).value(goal);
            if (value > most) {
                most = value;
                best = one;
            }
        }
        return best;
    }

    // ---- a lista e o plano ----

    /** O que mostrar: o que já dá para fazer, de cada grupo o mais barato por ponto e o que mais dá. Começa pelo que rende mais por moeda. */
    public static List<Upgrade> best(State now, List<Upgrade> all, Goal goal) {
        List<Upgrade> open = new ArrayList<>();
        // De graça, cada 1% custa zero para todos: aí vale quem ajuda mais
        Comparator<Upgrade> value = Comparator.<Upgrade>comparingDouble(u -> u.percent(now, goal)).thenComparingDouble(u -> -u.gain(now, goal, 1));
        Map<String, Upgrade> cheap = new LinkedHashMap<>();
        Map<String, Upgrade> strong = new LinkedHashMap<>();
        for (Upgrade u : all) {
            if (!u.after.isEmpty()) continue;
            if (u.group.isEmpty()) {
                open.add(u);
                continue;
            }
            cheap.merge(u.group, u, (a, b) -> value.compare(b, a) < 0 ? b : a);
            strong.merge(u.group, u, (a, b) -> b.gain(now, goal, 1) > a.gain(now, goal, 1) ? b : a);
        }
        open.addAll(cheap.values());
        strong.forEach((group, u) -> { if (cheap.get(group) != u) open.add(u); });
        Map<String, Double> order = new HashMap<>();
        for (Upgrade u : open) order.put(u.key, u.percent(now, goal));
        open.sort(Comparator.comparingDouble(u -> order.get(u.key)));
        return open;
    }

    /**
     * O que comprar com esta quantia. A cada passo entra o que mais rende por moeda depois do que já entrou.
     * Subir a escolha de um grupo troca a anterior, porque nada foi comprado ainda.
     */
    public static Plan plan(State from, List<Upgrade> all, Goal goal, double money) {
        Map<String, Step> taken = new LinkedHashMap<>();
        Set<String> done = new HashSet<>();
        Set<String> full = new HashSet<>();
        State now = from;
        double spent = 0;
        for (int round = 0; round < ROUNDS; round++) {
            Upgrade best = null;
            int times = 0;
            double rate = 0;
            double value = now.value(goal);
            for (Upgrade u : all) {
                if (done.contains(u.key) || !u.after.isEmpty() && !full.contains(u.after)) continue;
                Step old = u.group.isEmpty() ? null : taken.get(u.group);
                double cost = u.cost - (old == null ? 0 : old.cost());
                if (old != null && cost <= 0) continue;
                int n = cost <= 0 ? u.times : (int) Math.min(u.times, (money - spent) / cost);
                if (n < 1 || money <= 0 && u.cost > 0) continue;
                double more = Math.log(swap(now, old, u, n, goal).value(goal) / value);
                if (more > NOTHING && more / Math.max(1, cost * n) > rate) {
                    rate = more / Math.max(1, cost * n);
                    best = u;
                    times = n;
                }
            }
            if (best == null) break;
            String slot = best.group.isEmpty() ? best.key : best.group;
            Step old = best.group.isEmpty() ? null : taken.remove(slot);
            now = swap(now, old, best, times, goal);
            spent += best.cost * times - (old == null ? 0 : old.cost());
            taken.put(slot, new Step(best, times, now.value(goal) / value - 1));
            done.add(best.key);
            if (times == best.times) full.add(best.key); // metade dos livros não abre os seguintes
        }
        return new Plan(List.copyOf(taken.values()), now, spent, now.value(goal) / from.value(goal) - 1);
    }

    private static State swap(State now, Step old, Upgrade u, int n, Goal goal) {
        return u.apply(old == null ? now : now.with(old.upgrade.gives, -old.times), n, goal);
    }
}
