package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As pescarias do jogador: o que cada uma rendeu de verdade, já sem as iscas e as outras despesas. */
public final class FishTrips {
    /** Sem nenhum sinal de pesca por este tempo, o relógio para. */
    public static final long PAUSE = 180_000;
    /** Antes disto, o valor por hora engana. */
    public static final long LEAST = 60_000;
    /** Entre uma vara puxada e a mensagem do que veio nela. */
    private static final long SAME_CATCH = 1500;
    private static final long MOVING = 60_000;
    private static final int MOST = 300;
    private static final Pattern COINS = Pattern.compile("\\W? ?.* CATCH! You caught ([\\d,]+) Coins!");
    private static final Pattern SHARE = Pattern.compile("LOOT SHARE You received loot for assisting .*");
    private static final Pattern COST = Pattern.compile("([\\d.,]+[kKmMbB]?)\\s*(.*)|(.*?)\\s+([\\d.,]+[kKmMbB]?)");

    /** Um trecho com o mesmo lugar, líquido, vara e isca. */
    public static final class Leg {
        public String where = "";
        public boolean lava;
        public String rod = "";
        public String bait = "";
        public long time;
        public int casts;
        public int catches;
        public int creatures;
        public long coins;
        public Map<String, Long> items = new TreeMap<>();
        /** Do que está em {@link #items}, o que veio de ajudar outro jogador. */
        public Map<String, Long> shared = new TreeMap<>();
        public Map<String, Long> baits = new TreeMap<>();
        /** Havia isca, mas o jogo não mostrou quanto foi gasto: o custo está incompleto. */
        public boolean unsure;

        boolean same(String where, boolean lava, String rod) { return this.where.equals(where) && this.lava == lava && this.rod.equals(rod); }

        boolean empty() { return casts == 0 && catches == 0 && items.isEmpty() && coins == 0 && baits.isEmpty(); }
    }

    public static final class Expense {
        public String name = "";
        public double coins;
    }

    public static final class Trip {
        public long start;
        /** Zero enquanto ela não foi encerrada. */
        public long end;
        public long last;
        public List<Leg> legs = new ArrayList<>();
        public List<Expense> expenses = new ArrayList<>();

        public long time() { return legs.stream().mapToLong(l -> l.time).sum(); }

        public int catches() { return legs.stream().mapToInt(l -> l.catches).sum(); }
    }

    /**
     * @param best      o que valeu mais sozinho, ou vazio  @param bestCoins quanto uma unidade dele rende
     * @param missing   o que ficou sem preço  @param partial falta algum preço ou não se viu o gasto de isca
     */
    public record Money(double loot, double coins, double baits, double expenses, long time, String best, double bestCoins, List<String> missing, boolean partial, Map<String, Double> lines) {
        public double margin() { return loot + coins - baits - expenses; }

        public double without() { return margin() - bestCoins; }

        /** Por hora de pesca; NaN enquanto é cedo para dizer. */
        public double hour(double of) { return time < LEAST ? Double.NaN : of * 3_600_000 / time; }
    }

    /** O que fica no disco. */
    public static final class Book {
        public List<Trip> trips = new ArrayList<>();
    }

    private final Map<String, long[]> arrived = new HashMap<>();
    private final Map<String, long[]> stored = new HashMap<>();
    private String where = "";
    private boolean lava;
    private String rod = "";
    private String bait = "";
    private long caught = -SAME_CATCH;
    private long shared = -SAME_CATCH;

    // ---- o que acontece

    /** A pescaria aberta, ou nulo. */
    public static Trip open(Book book) { return book.trips.isEmpty() || book.trips.getLast().end > 0 ? null : book.trips.getLast(); }

    public void place(String where, boolean lava, String rod) {
        this.where = where;
        this.lava = lava;
        this.rod = rod;
    }

    /** Qualquer sinal de pesca: arremesso, boia na água, captura. Começa a pescaria se não há uma. */
    public Leg signal(Book book, long now) {
        Trip t = open(book);
        if (t == null) {
            t = new Trip();
            t.start = t.last = now;
            book.trips.add(t);
            while (book.trips.size() > MOST) book.trips.removeFirst();
            bait = "";
        }
        Leg leg = t.legs.isEmpty() ? null : t.legs.getLast();
        if (leg != null) leg.time += Math.clamp(now - t.last, 0, PAUSE);
        t.last = now;
        if (leg != null && leg.empty()) {
            leg.where = where;
            leg.lava = lava;
            leg.rod = rod;
        } else if (leg == null || !leg.same(where, lava, rod) || !bait.isEmpty() && !leg.bait.isEmpty() && !leg.bait.equals(bait)) {
            leg = new Leg();
            leg.where = where;
            leg.lava = lava;
            leg.rod = rod;
            t.legs.add(leg);
        }
        if (leg.bait.isEmpty()) leg.bait = bait;
        return leg;
    }

    /** Saiu do SkyBlock ou trocou de perfil: o tempo longe não conta. */
    public void pause(Book book, long now) {
        Trip t = open(book);
        if (t == null || t.legs.isEmpty()) return;
        t.legs.getLast().time += Math.clamp(now - t.last, 0, PAUSE);
        t.last = Long.MAX_VALUE; // o próximo sinal recomeça daqui, sem somar a ausência
        arrived.clear();
        stored.clear();
    }

    public void cast(Book book, long now) { signal(book, now).casts++; }

    /** Uma captura; a mensagem que vem logo depois fala da mesma. */
    public void caught(Book book, long now) {
        Leg leg = signal(book, now);
        if (now - caught >= SAME_CATCH) leg.catches++;
        caught = now;
    }

    /** @return se a mensagem falava da pesca */
    public boolean chat(Book book, String text, long now) {
        Matcher m = COINS.matcher(text);
        if (m.matches()) {
            caught(book, now);
            signal(book, now).coins += Digits.large(m.group(1));
            return true;
        }
        if (SHARE.matcher(text).matches()) shared = now;
        return false;
    }

    /** Um item novo, ou menos de zero quando um já contado saiu. Só vale enquanto se está pescando. */
    public void item(Book book, String id, long n, long now) {
        Trip t = open(book);
        if (t == null || n == 0 || t.legs.isEmpty() || away(t, now)) return;
        Leg leg = t.legs.getLast();
        for (int i = t.legs.size() - 1; n < 0 && i >= 0 && !leg.items.containsKey(id); i--) leg = t.legs.get(i);
        put(leg.items, id, n);
        if (n > 0 && now - shared < 3000) put(leg.shared, id, n);
    }

    private static boolean away(Trip t, long now) { return t.last == Long.MAX_VALUE || now - t.last > PAUSE; }

    private static void put(Map<String, Long> to, String id, long n) { if (to.merge(id, n, Long::sum) <= 0) to.remove(id); }

    // ---- iscas

    /**
     * O inventário tem mais ou menos desta isca.
     *
     * @param menu com um menu aberto ela só mudou de lugar ou foi comprada
     */
    public void baitMoved(Book book, String id, long change, boolean menu, long now) {
        if (change > 0) {
            if (menu) return;
            change -= take(stored, id, change, now);
            if (change <= 0) return;
            add(arrived, id, change, now);
            item(book, id, change, now);
        } else if (menu) add(stored, id, -change, now);
        else used(book, id, -change, now);
    }

    /** O aviso dos sacks: a Bait Sack também gasta e guarda. */
    public void baitSack(Book book, String id, long change, long now) {
        if (change > 0) {
            change -= take(stored, id, change, now);
            item(book, id, change, now);
            return;
        }
        long moved = take(arrived, id, -change, now); // saiu do sack para a mão, não foi gasta
        item(book, id, -moved, now);
        used(book, id, -change - moved, now);
    }

    private void used(Book book, String id, long n, long now) {
        Trip t = open(book);
        if (n <= 0 || t == null || t.legs.isEmpty() || away(t, now)) return;
        bait = id;
        Leg leg = signal(book, now);
        leg.baits.merge(id, n, Long::sum);
        leg.unsure = false;
    }

    private static void add(Map<String, long[]> to, String id, long n, long now) {
        long[] p = to.computeIfAbsent(id, k -> new long[2]);
        p[0] = (now - p[1] > MOVING ? 0 : p[0]) + n;
        p[1] = now;
    }

    private static long take(Map<String, long[]> from, String id, long n, long now) {
        long[] p = from.get(id);
        if (p == null || now - p[1] > MOVING) return 0;
        long taken = Math.min(n, p[0]);
        p[0] -= taken;
        return taken;
    }

    // ---- fechar e corrigir

    public void end(Book book, long now) {
        Trip t = open(book);
        if (t == null) return;
        if (!t.legs.isEmpty()) t.legs.getLast().time += Math.clamp(now - t.last, 0, PAUSE);
        t.last = Math.min(t.last, now);
        t.end = now;
        t.legs.removeIf(l -> l.empty() && l.time < LEAST);
        if (t.legs.isEmpty()) book.trips.remove(t);
        bait = "";
    }

    /** "100k gelo", "gelo 100k" ou só "100k"; nulo sem um valor. */
    public static Expense expense(String text) {
        Matcher m = COST.matcher(text.strip());
        if (!m.matches()) return null;
        Expense e = new Expense();
        e.coins = Digits.amount(m.group(1) != null ? m.group(1) : m.group(4));
        e.name = (m.group(1) != null ? m.group(2) : m.group(3)).strip();
        return e.coins > 0 ? e : null;
    }

    // ---- quanto rendeu

    public static Money money(Trip t, Visits.Rates rates) { return money(t.legs, t.expenses, rates); }

    /** Um item de vários trechos é vendido em um lote só, e a taxa entra uma vez. */
    public static Money money(Collection<Leg> legs, Collection<Expense> expenses, Visits.Rates rates) {
        Map<String, Long> items = new TreeMap<>();
        Map<String, Long> baits = new TreeMap<>();
        for (Leg l : legs) {
            l.items.forEach((id, n) -> items.merge(id, n, Long::sum));
            l.baits.forEach((id, n) -> baits.merge(id, n, Long::sum));
        }
        Set<String> missing = new LinkedHashSet<>();
        Map<String, Double> lines = new LinkedHashMap<>();
        double loot = 0;
        String best = "";
        double top = 0;
        for (var e : items.entrySet()) {
            double all = rates.sell(e.getKey(), e.getValue());
            if (!(all > 0)) missing.add(e.getKey());
            else {
                loot += all;
                lines.put(e.getKey(), all);
                double one = rates.sell(e.getKey(), 1);
                if (one > top) {
                    top = one;
                    best = e.getKey();
                }
            }
        }
        double spent = 0;
        for (var e : baits.entrySet()) {
            double all = rates.buy(e.getKey(), e.getValue());
            if (all > 0) spent += all;
            else missing.add(e.getKey());
        }
        boolean unsure = legs.stream().anyMatch(l -> l.unsure);
        Map<String, Double> sorted = new LinkedHashMap<>();
        lines.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return new Money(loot, legs.stream().mapToLong(l -> l.coins).sum(), spent, expenses.stream().mapToDouble(e -> e.coins).sum(), legs.stream().mapToLong(l -> l.time).sum(), best, top,
                List.copyOf(missing), unsure || !missing.isEmpty(), sorted);
    }

    /** Um lado da comparação. */
    public record Side(String name, int catches, Money money) { }

    /** Todos os trechos juntos por vara, isca, ilha ou líquido: o valor por hora é o total dividido pelo tempo total. */
    public static List<Side> compare(Collection<Trip> trips, Function<Leg, String> by, Visits.Rates rates) {
        Map<String, List<Leg>> all = new LinkedHashMap<>();
        for (Trip t : trips) for (Leg l : t.legs) all.computeIfAbsent(by.apply(l), k -> new ArrayList<>()).add(l);
        return all.entrySet().stream().map(e -> new Side(e.getKey(), e.getValue().stream().mapToInt(l -> l.catches).sum(), money(e.getValue(), List.of(), rates)))
                .sorted(Comparator.comparingDouble((Side s) -> {
                    double h = s.money.hour(s.money.margin());
                    return Double.isNaN(h) ? Double.NEGATIVE_INFINITY : h;
                }).reversed()).toList();
    }
}
