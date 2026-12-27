package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A árvore do Heart of the Mountain: quanto falta de cada pó, de tokens e de tier para uma build. Quem compra é sempre o jogador. */
public final class Hotm {
    public static final List<String> TYPES = List.of("Mithril", "Gemstone", "Glacite");
    public static final String CORE = "Core of the Mountain";
    /** Com mais grupos do que isto, o caminho é o melhor encontrado, sem provar que é o menor. */
    private static final int EXACT = 9;
    private static final Pattern LEVEL = Pattern.compile("Level (\\d+)(?:/\\d+)?.*");
    private static final Pattern POWDER = Pattern.compile("(?:- )?([\\d,]+) (Mithril|Gemstone|Glacite) Powder|(Mithril|Gemstone|Glacite) Powder: ([\\d,]+)");
    private static final Pattern TOKENS = Pattern.compile("Token of the Mountain: (\\d+)|(?:- )?(\\d+) Token of the Mountain");
    private static final Pattern TIER = Pattern.compile("Tier (\\d+)");

    /** @param first quanto pó custa o primeiro nível; no jogo é só um token */
    public record Perk(String name, int x, int tier, int max, String type, double add, double pow, long first) {
        public long cost(int next) { return next <= 1 ? first : (long) Math.floor(Math.pow(next + add, pow) + 1e-6); }
    }

    /** Um nível do Core of the Mountain. */
    public record Step(String type, long cost, int tokens) { }

    public record Tree(Map<String, Perk> perks, List<Step> core, List<Integer> tokens) {
        public static Tree parse(String text) {
            Tree t = new Tree(new LinkedHashMap<>(), new ArrayList<>(), new ArrayList<>());
            for (String line : text.split("\\R")) {
                String[] f = line.split("\\|", -1);
                switch (f[0]) {
                    case "P" -> t.perks.put(f[1], new Perk(f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]), f[5], Double.parseDouble(f[6]), Double.parseDouble(f[7]), f.length > 8 ? Long.parseLong(f[8]) : 0));
                    case "C" -> t.core.add(new Step(f[2], Long.parseLong(f[3]), Integer.parseInt(f[4])));
                    case "T" -> t.tokens.add(Integer.parseInt(f[2]));
                    default -> { }
                }
            }
            return t;
        }

        public long cost(Perk p, int next) { return p.name.equals(CORE) ? next <= core.size() ? core.get(next - 1).cost : 0 : p.cost(next); }

        public String type(Perk p, int next) { return p.name.equals(CORE) ? next <= core.size() ? core.get(next - 1).type : "" : p.type; }

        private int given(int from, int to) {
            int all = 0;
            for (int i = from; i < Math.min(to, core.size()); i++) all += core.get(i).tokens;
            return all;
        }

        /** Os vizinhos na árvore: um deles aberto já libera este. */
        private List<List<Integer>> near() {
            List<Perk> all = List.copyOf(perks.values());
            List<List<Integer>> near = new ArrayList<>();
            for (Perk a : all) {
                List<Integer> mine = new ArrayList<>();
                for (int i = 0; i < all.size(); i++) if (Math.abs(a.x - all.get(i).x) + Math.abs(a.tier - all.get(i).tier) == 1) mine.add(i);
                near.add(mine);
            }
            return near;
        }
    }

    /** O que o menu mostrou. Um perk que nunca foi visto não está em {@code level}; bloqueado é zero. */
    public static final class State {
        public Map<String, Integer> level = new TreeMap<>();
        public Set<String> off = new LinkedHashSet<>();
        public int tier;
        public int tokens = -1;
        public Map<String, Long> free = new TreeMap<>();
        /** O que o jogo diz que devolve num reset. */
        public Map<String, Long> back = new TreeMap<>();
        public int backTokens = -1;
        /** O próximo custo dos perks em que o menu não bateu com a tabela: vale o do menu. */
        public Map<String, Long> odd = new TreeMap<>();
        public long when;

        public State copy() {
            State s = new State();
            s.level.putAll(level);
            s.off.addAll(off);
            s.tier = tier;
            s.tokens = tokens;
            s.free.putAll(free);
            s.back.putAll(back);
            s.backTokens = backTokens;
            s.odd.putAll(odd);
            s.when = when;
            return s;
        }

        public boolean same(State o) {
            return level.equals(o.level) && off.equals(o.off) && tier == o.tier && tokens == o.tokens && free.equals(o.free) && back.equals(o.back) && backTokens == o.backTokens && odd.equals(o.odd);
        }
    }

    public static final class Build {
        public String name = "";
        public Map<String, Integer> want = new LinkedHashMap<>();
    }

    /**
     * @param cost    pó de cada tipo que a build pede daqui em diante
     * @param have    o livre de cada tipo; um tipo que falta não foi visto
     * @param each    o pó de cada perk da build
     * @param path    perks que não foram pedidos, mas ligam os que foram
     * @param tokens  tokens que os perks novos pedem, de {@code spare} livres (-1 se não vistos)
     * @param tier    o tier mais alto que a build pede
     * @param exact   o caminho é o de menos tokens
     * @param unseen  perks da conta que o menu ainda não mostrou
     */
    public record Plan(Map<String, Long> cost, Map<String, Long> have, Map<String, Long> missing, Map<String, Long> each, List<String> path, int tokens, int spare, int tier,
            boolean exact, List<String> unseen) {
        public int short_() { return spare < 0 ? 0 : Math.max(0, tokens - spare); }

        public boolean paid() { return missing.values().stream().allMatch(n -> n == 0); }
    }

    /** O caderno de um perfil. */
    public static final class Book {
        public State seen = new State();
        public List<Build> builds = new ArrayList<>();
        public int pinned = -1;
        public List<PowderPace.Session> sessions = new ArrayList<>();
        /** Que bônus diário já saiu da conta, e em que dia. */
        public Map<String, String> daily = new TreeMap<>();

        public Build main() { return pinned >= 0 && pinned < builds.size() ? builds.get(pinned) : null; }
    }

    /** @param alone quantas horas levaria ficando só em cada lugar; NaN se ele não dá todos os pós que faltam */
    public record Answer(Plan plan, PowderPace.Time time, double quick, double slow, Map<String, Double> alone, List<List<String>> others, String next) { }

    private Hotm() { }

    /** Tudo o que a tela mostra de uma build. */
    public static Answer answer(Tree t, State s, Build b, boolean reset, List<PowderPace.Method> methods) {
        Plan p = plan(t, s, b, reset);
        List<String> places = methods.stream().map(PowderPace.Method::place).toList();
        PowderPace.Time time = PowderPace.time(p.missing, methods.stream().map(PowderPace.Method::hour).toList(), places);
        double quick = Double.NaN;
        double slow = Double.NaN;
        List<PowderPace.Method> used = methods.stream().filter(m -> time.each().containsKey(m.place())).toList();
        if (!used.isEmpty() && used.stream().noneMatch(m -> m.low().isEmpty())) {
            quick = PowderPace.time(p.missing, used.stream().map(PowderPace.Method::high).toList(), places).hours();
            slow = PowderPace.time(p.missing, used.stream().map(PowderPace.Method::low).toList(), places).hours();
        }
        Map<String, Double> alone = new LinkedHashMap<>();
        for (PowderPace.Method m : methods) alone.put(m.place(), PowderPace.time(p.missing, List.of(m.hour()), List.of(m.place())).hours());
        return new Answer(p, time, quick, slow, alone, others(t, s, b, reset), next(t, s, p, reset));
    }

    /** O próximo perk a comprar: primeiro os novos que já encostam no que está aberto, do tier mais baixo para o mais alto. */
    public static String next(Tree t, State s, Plan p, boolean reset) {
        Set<String> open = new LinkedHashSet<>();
        s.level.forEach((n, l) -> { if (l > 0 && t.perks.containsKey(n) && (!reset || n.equals(CORE))) open.add(n); });
        String best = "";
        int low = 99;
        for (String n : p.each.keySet()) {
            Perk a = t.perks.get(n);
            boolean fresh = !open.contains(n);
            if (fresh && a.tier > 1 && open.stream().map(t.perks::get).noneMatch(o -> Math.abs(o.x - a.x) + Math.abs(o.tier - a.tier) == 1)) continue;
            int order = fresh ? a.tier : 20 + a.tier;
            if (order < low) {
                low = order;
                best = n;
            }
        }
        return best;
    }

    /** A árvore foi resetada: tudo volta ao saldo, menos o Core of the Mountain e os tiers. */
    public static void wiped(State s) {
        s.level.replaceAll((n, l) -> n.equals(CORE) ? l : 0);
        s.off.clear();
        s.odd.clear();
        s.back.forEach((k, v) -> s.free.merge(k, v, Long::sum));
        s.back.replaceAll((k, v) -> 0L);
        if (s.tokens >= 0 && s.backTokens >= 0) s.tokens += s.backTokens;
        else s.tokens = -1;
        s.backTokens = 0;
    }

    public static int clamp(Tree t, String perk, int level) { return Math.clamp(level, 0, t.perks.get(perk).max); }

    /** @param reset como se a árvore fosse resetada antes: o Core of the Mountain e os tiers ficam, o resto volta para o saldo */
    public static Plan plan(Tree t, State s, Build b, boolean reset) { return plan(t, s, b, reset, Set.of()); }

    private static Plan plan(Tree t, State s, Build b, boolean reset, Set<String> banned) {
        Map<String, Integer> now = new HashMap<>(s.level);
        if (reset) now.keySet().removeIf(n -> !n.equals(CORE));
        Set<String> open = new LinkedHashSet<>();
        now.forEach((n, l) -> { if (l > 0 && t.perks.containsKey(n)) open.add(n); });
        Map<String, Integer> want = new LinkedHashMap<>();
        b.want.forEach((n, l) -> { if (t.perks.containsKey(n) && clamp(t, n, l) > now.getOrDefault(n, 0)) want.put(n, clamp(t, n, l)); });
        Set<String> fresh = new LinkedHashSet<>();
        want.keySet().forEach(n -> { if (!open.contains(n)) fresh.add(n); });
        Route route = route(t, open, fresh, reset, banned);
        Map<String, Long> cost = new TreeMap<>();
        Map<String, Long> each = new LinkedHashMap<>();
        List<String> unseen = new ArrayList<>();
        int tier = 0;
        Map<String, Integer> all = new LinkedHashMap<>(want);
        route.path.forEach(n -> all.put(n, 1));
        for (var e : all.entrySet()) {
            Perk p = t.perks.get(e.getKey());
            long mine = 0;
            for (int next = now.getOrDefault(p.name, 0) + 1; next <= e.getValue(); next++) {
                Long told = next == now.getOrDefault(p.name, 0) + 1 ? s.odd.get(p.name) : null;
                long one = told != null && now.getOrDefault(p.name, 0).equals(s.level.get(p.name)) ? told : t.cost(p, next);
                if (one > 0) cost.merge(t.type(p, next), one, Long::sum);
                mine += one;
            }
            each.put(p.name, mine);
            if (!open.contains(p.name)) tier = Math.max(tier, p.tier);
            if (!s.level.containsKey(p.name)) unseen.add(p.name);
        }
        int core = now.getOrDefault(CORE, 0);
        int spare = s.tokens < 0 || reset && s.backTokens < 0 ? -1 : s.tokens + (reset ? s.backTokens : 0) + t.given(core, want.getOrDefault(CORE, core));
        Map<String, Long> have = new TreeMap<>(s.free);
        if (reset) s.back.forEach((k, v) -> have.computeIfPresent(k, (x, was) -> was + v));
        Map<String, Long> missing = new TreeMap<>();
        cost.forEach((k, v) -> missing.put(k, Math.max(0, v - have.getOrDefault(k, 0L))));
        int tokens = (int) all.keySet().stream().filter(n -> !open.contains(n) && !n.equals(CORE)).count();
        return new Plan(cost, have, missing, each, route.path, tokens, spare, tier, route.exact, unseen);
    }

    /** Outros caminhos que ligam a mesma build, do mais barato em tokens para o mais caro. */
    public static List<List<String>> others(Tree t, State s, Build b, boolean reset) {
        Plan best = plan(t, s, b, reset);
        List<Plan> found = new ArrayList<>();
        for (String n : best.path) {
            Plan p = plan(t, s, b, reset, Set.of(n));
            if (p.path.contains(n) || Set.copyOf(p.path).equals(Set.copyOf(best.path)) || found.stream().anyMatch(o -> Set.copyOf(o.path).equals(Set.copyOf(p.path)))) continue;
            found.add(p);
        }
        return found.stream().filter(p -> p.tokens <= best.tokens + 2).sorted(java.util.Comparator.comparingInt(Plan::tokens)).limit(3).map(Plan::path).toList();
    }

    // ---- o caminho

    private record Route(List<String> path, boolean exact) { }

    /** Os perks que faltam abrir para ligar os pedidos ao que já está aberto, com o menor número de tokens. */
    private static Route route(Tree t, Set<String> open, Set<String> fresh, boolean reset, Set<String> banned) {
        if (fresh.isEmpty()) return new Route(List.of(), true);
        List<Perk> all = List.copyOf(t.perks.values());
        List<List<Integer>> near = t.near();
        int n = all.size();
        long asked = 0;
        long free = 0;
        long no = 0;
        long root = 0;
        for (int i = 0; i < n; i++) {
            String name = all.get(i).name;
            if (fresh.contains(name)) asked |= 1L << i;
            if (name.equals(CORE)) free |= 1L << i; // não gasta token
            if (banned.contains(name)) no |= 1L << i;
            if (open.contains(name) && !reset) root |= 1L << i;
        }
        // Sem nada aberto, tudo começa no único perk do primeiro tier
        if (root == 0) for (int i = 0; i < n; i++) if (all.get(i).tier == 1) root |= 1L << i;
        long given = asked | root;
        // Pedidos que se encostam já são um grupo só
        List<Long> groups = new ArrayList<>();
        long left = given & ~root;
        long first = grow(root, given, near);
        groups.add(first);
        left &= ~first;
        while (left != 0) {
            long one = grow(Long.lowestOneBit(left), given, near);
            groups.add(one);
            left &= ~one;
        }
        long none = given | free;
        long set;
        boolean exact = groups.size() <= EXACT;
        if (exact) set = steiner(groups, near, none, no);
        else {
            set = 0;
            while (groups.size() > 1) {
                long best = -1;
                int with = -1;
                for (int i = 1; i < groups.size(); i++) {
                    long path = steiner(List.of(groups.getFirst(), groups.get(i)), near, none | set, no);
                    if (path != -1 && (best == -1 || cost(path, none | set) < cost(best, none | set))) {
                        best = path;
                        with = i;
                    }
                }
                if (with < 0) break;
                set |= best;
                groups.set(0, groups.getFirst() | groups.get(with) | best);
                groups.remove(with);
            }
        }
        if (set == -1) set = 0;
        List<String> path = new ArrayList<>();
        boolean started = !reset && !open.isEmpty();
        for (int i = 0; i < n; i++) {
            boolean in = (set >> i & 1) != 0 || !started && (root >> i & 1) != 0;
            if (in && !fresh.contains(all.get(i).name) && !open.contains(all.get(i).name)) path.add(all.get(i).name);
        }
        path.sort(java.util.Comparator.comparingInt((String p) -> t.perks.get(p).tier).thenComparingInt(p -> t.perks.get(p).x));
        return new Route(path, exact);
    }

    private static long grow(long from, long inside, List<List<Integer>> near) {
        long set = from & inside;
        while (true) {
            long next = set;
            for (int i = 0; i < near.size(); i++) if ((set >> i & 1) != 0) for (int j : near.get(i)) next |= 1L << j & inside;
            if (next == set) return set;
            set = next;
        }
    }

    private static int cost(long set, long none) { return Long.bitCount(set & ~none); }

    /** A menor árvore que toca todos os grupos: a conta exata, por subconjuntos deles. Cada resposta é o conjunto de casas, ou -1. */
    private static long steiner(List<Long> groups, List<List<Integer>> near, long none, long no) {
        int n = near.size();
        int k = groups.size() - 1;
        if (k == 0) return 0;
        long[][] best = new long[1 << k][n];
        for (long[] row : best) Arrays.fill(row, -1);
        for (int g = 0; g < k; g++) {
            for (int i = 0; i < n; i++) if ((groups.get(g + 1) >> i & 1) != 0) best[1 << g][i] = groups.get(g + 1);
        }
        for (int mask = 1; mask < 1 << k; mask++) {
            long[] row = best[mask];
            for (int part = mask - 1 & mask; part > 0; part = part - 1 & mask) {
                for (int i = 0; i < n; i++) {
                    if (best[part][i] == -1 || best[mask ^ part][i] == -1) continue;
                    long both = best[part][i] | best[mask ^ part][i];
                    if (row[i] == -1 || cost(both, none) < cost(row[i], none)) row[i] = both;
                }
            }
            for (boolean moved = true; moved; ) {
                moved = false;
                for (int i = 0; i < n; i++) {
                    if (row[i] == -1) continue;
                    for (int j : near.get(i)) {
                        if ((no >> j & 1) != 0 && (none >> j & 1) == 0) continue;
                        long next = row[i] | 1L << j;
                        for (long group : groups) if ((group >> j & 1) != 0) next |= group; // dentro de um grupo não se paga nada
                        if (row[j] == -1 || cost(next, none) < cost(row[j], none)) {
                            row[j] = next;
                            moved = true;
                        }
                    }
                }
            }
        }
        long found = -1;
        for (int i = 0; i < n; i++) {
            long one = best[(1 << k) - 1][i];
            if ((groups.getFirst() >> i & 1) != 0 && one != -1 && (found == -1 || cost(one, none) < cost(found, none))) found = one;
        }
        return found;
    }

    // ---- o menu

    /**
     * Lê um item do menu da árvore. O nível pago sai do custo do próximo: um bônus temporário muda o número escrito, não o preço.
     *
     * @return se o item era da árvore
     */
    public static boolean read(Tree t, State s, String name, List<String> lore) {
        String clean = name.strip();
        Matcher tier = TIER.matcher(clean);
        if (tier.matches()) {
            if (lore.stream().anyMatch(l -> l.strip().equals("UNLOCKED"))) s.tier = Math.max(s.tier, Integer.parseInt(tier.group(1)));
            return true;
        }
        if (clean.equals("Heart of the Mountain") || clean.equals("Reset Heart of the Mountain")) {
            boolean back = clean.startsWith("Reset");
            for (String line : lore) {
                Matcher p = POWDER.matcher(line.strip());
                Matcher k = TOKENS.matcher(line.strip());
                if (p.matches()) (back ? s.back : s.free).put(p.group(2) != null ? p.group(2) : p.group(3), Digits.large(p.group(1) != null ? p.group(1) : p.group(4)));
                else if (k.matches()) {
                    int many = Digits.whole(k.group(1) != null ? k.group(1) : k.group(2));
                    if (back) s.backTokens = many;
                    else s.tokens = many;
                }
            }
            return true;
        }
        Perk p = t.perks.get(clean);
        if (p == null) return false;
        int shown = 1;
        boolean locked = false;
        long price = -1;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).strip();
            Matcher l = LEVEL.matcher(line);
            if (i == 0 && l.matches()) shown = Integer.parseInt(l.group(1));
            if (line.startsWith("Requires ") || line.equals("Click to unlock!")) locked = true;
            if (!line.equals("Cost") || i + 1 >= lore.size()) continue;
            String next = lore.get(i + 1).strip();
            if (next.contains("Token of the Mountain")) locked = true;
            Matcher c = POWDER.matcher(next);
            if (c.matches() && c.group(1) != null) price = Digits.large(c.group(1));
        }
        int paid = Math.min(shown, p.max);
        s.odd.remove(p.name);
        if (locked) paid = 0;
        else if (price > 0) {
            int found = -1;
            for (int next = 2; next <= p.max && found < 0; next++) if (t.cost(p, next) == price) found = next - 1;
            if (found > 0) paid = found;
            else s.odd.put(p.name, price);
        }
        s.level.put(p.name, paid);
        if (lore.stream().anyMatch(l -> l.strip().equals("DISABLED"))) s.off.add(p.name);
        else s.off.remove(p.name);
        return true;
    }
}
