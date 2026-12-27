package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * O que a mineração rendeu, por lugar. Só conta o que é novo: guardar, compactar, largar e pegar de volta não mudam o total. As contas vão para
 * dois cadernos com os mesmos nomes, o desta sessão e o do perfil.
 */
public final class MineLedger {
    /** Sem nada novo por este tempo, o relógio para. Os sacks avisam a cada 30 segundos. */
    static final long IDLE = 90_000;
    /** Por quanto tempo um item que saiu de um lugar ainda pode aparecer em outro. */
    private static final long MOVING = 60_000;
    /** O aviso dos sacks pode chegar depois de sair da ilha. */
    private static final long LATE = 35_000;
    /** O que se escolhe em um menu ainda chega um instante depois de ele fechar. */
    private static final long AFTER_MENU = 1000;
    /** O que se veste ou se usa: entra e sai pelo loadout, pelo armário e pelos baús, e ninguém minera. */
    private static final Set<String> GEAR = Set.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET", "ACCESSORY", "SWORD", "LONGSWORD", "BOW",
            "WAND", "GAUNTLET", "DEPLOYABLE", "DRILL", "PICKAXE", "AXE", "HOE", "SPADE", "SHEARS", "FARMING_TOOL", "FISHING_ROD", "FISHING_WEAPON", "FISHING_ROD_PART", "FISHING_NET", "CHISEL",
            "VACUUM", "LASSO", "WATERING_CAN", "ARROW", "ARROW_POISON", "COSMETIC", "MEMENTO", "CARNIVAL_MASK", "SACK");
    private static final Set<String> KEYS = Set.of("UMBER_KEY", "TUNGSTEN_KEY", "SKELETON_KEY");
    private static final String BOOK = "mina.";

    public record Line(String id, long amount, double coins) { }

    /**
     * @param coins  o lucro, já sem os gastos
     * @param counts comissões, baús e o que mais foi contado
     */
    public record Report(double coins, double spent, long time, List<Line> lines, List<Line> costs, Map<String, Long> powder, Map<String, Long> counts) {
        public double perHour(double of, long running) {
            long all = time + running;
            return all < 60_000 ? 0 : of * 3_600_000 / all; // antes de um minuto o número é alto demais para acreditar
        }
    }

    /** Uma quantidade que vale só por um tempo. */
    private static final class Pending {
        private final Map<String, long[]> all = new HashMap<>();

        void add(String id, long n, long now) {
            long[] p = all.computeIfAbsent(id, k -> new long[2]);
            p[0] = (now - p[1] > MOVING ? 0 : p[0]) + n;
            p[1] = now;
        }

        /** Tira até {@code n}. @return quanto tirou */
        long take(String id, long n, long now) {
            long[] p = all.get(id);
            if (p == null || now - p[1] > MOVING) return 0;
            long taken = Math.min(n, p[0]);
            p[0] -= taken;
            return taken;
        }

        void clear() { all.clear(); }
    }

    private final long idle;
    private Notebook[] books = {};
    private String place = "";
    private String late = "";
    private long left;
    private long last = -1;
    /** Saiu de uma mina com o relógio andando: na próxima ele continua. */
    private boolean going;
    private long closed = -AFTER_MENU;
    private Map<String, Integer> before;
    private Map<String, Long> powder = Map.of();
    private final Map<String, Long> counted = new HashMap<>();
    /** Saiu por um menu: se aparecer no sack, só mudou de lugar. */
    private final Pending stored = new Pending();
    /** Saiu sem ter sido contado: se voltar, não é novo. */
    private final Pending lost = new Pending();
    /** Entrou no inventário há pouco: pode ter vindo do sack. */
    private final Pending entered = new Pending();

    /** @param idle por quanto tempo sem nada novo o relógio ainda anda */
    public MineLedger(long idle) { this.idle = idle; }

    public MineLedger() { this(IDLE); }

    public void write(Notebook... to) { books = to; }

    /** Entrega o que entrou no caderno desde a última vez, item por item, e o esvazia. */
    public void drain(Notebook book, java.util.function.ObjLongConsumer<String> to) {
        if (place.isEmpty()) return;
        String prefix = BOOK + place + ".item.";
        Map.copyOf(book.under(prefix)).forEach((id, n) -> {
            book.remove(prefix + id);
            if (n != 0) to.accept(id, n);
        });
    }

    public String place() { return place; }

    public void enter(String next, long now) {
        if (next.equals(place)) return;
        boolean on = place.isEmpty() ? going && now - left < idle : !idle(now);
        stop(now);
        place = next;
        late = next;
        before = null;
        powder = Map.of();
        last = on ? now : -1;
    }

    public void leave(long now) {
        if (place.isEmpty()) return;
        going = !idle(now);
        stop(now);
        late = place;
        left = now;
        place = "";
        before = null;
        powder = Map.of();
    }

    /** Esquece o que foi contado nesta sessão, sem mexer no caderno do perfil. */
    public void restart() {
        counted.clear();
        stored.clear();
        lost.clear();
        entered.clear();
        last = -1;
        going = false;
    }

    /** Guarda o tempo que ainda não foi para o caderno: trocar de lugar não joga fora os últimos segundos. */
    private void stop(long now) {
        if (last >= 0 && !place.isEmpty()) add(place, "time", running(now));
        last = -1;
    }

    /** Se este item é equipamento, que nunca conta como lucro. @param category a do catálogo oficial */
    public static boolean gear(String id, String category) { return !id.equals("PICKONIMBUS") && GEAR.contains(category); }

    /** O próximo inventário vira o ponto de partida. */
    public void rebase() { before = null; }

    /** @param menu verdadeiro enquanto há um baú ou menu aberto: o que muda ali não foi minerado */
    public void inventory(Map<String, Integer> now, boolean menu, long time) {
        if (menu) closed = time;
        menu |= time - closed < AFTER_MENU;
        Map<String, Integer> was = before;
        before = Map.copyOf(now);
        if (was == null || place.isEmpty()) return;
        for (Map.Entry<String, Integer> e : was.entrySet()) {
            int gone = e.getValue() - now.getOrDefault(e.getKey(), 0);
            if (gone > 0) lose(e.getKey(), gone, menu, time);
        }
        if (menu) return;
        for (Map.Entry<String, Integer> e : now.entrySet()) {
            long more = e.getValue() - was.getOrDefault(e.getKey(), 0);
            if (more <= 0) continue;
            more -= lost.take(e.getKey(), more, time);
            if (more > 0) entered.add(e.getKey(), more, time);
            gain(place, e.getKey(), more, time);
        }
    }

    private void lose(String id, long n, boolean menu, long time) {
        if (menu) {
            stored.add(id, n, time);
        } else if (KEYS.contains(id)) {
            add(place, "cost." + id, n);
        } else {
            long back = Math.min(n, counted.getOrDefault(id, 0L));
            if (back > 0) gain(place, id, -back, time);
            if (n > back) lost.add(id, n - back, time);
        }
    }

    public void sack(String id, long change, long time) {
        String at = !place.isEmpty() ? place : time - left < LATE ? late : "";
        if (at.isEmpty() || change == 0) return;
        if (change < 0) {
            gain(at, id, -Math.min(entered.take(id, -change, time), counted.getOrDefault(id, 0L)), time);
            return;
        }
        change -= stored.take(id, change, time);
        change -= lost.take(id, change, time);
        gain(at, id, change, time);
    }

    /** O pó que a lista do Tab mostra agora. */
    public void powder(Map<String, Long> now, long time) {
        if (place.isEmpty() || now.isEmpty()) return;
        for (Map.Entry<String, Long> e : now.entrySet()) {
            Long was = powder.get(e.getKey());
            if (was != null && e.getValue() > was) count("powder." + e.getKey(), e.getValue() - was, time);
        }
        powder = Map.copyOf(now);
    }

    /** Uma comissão, um baú, um corpo... */
    public void count(String what, long n, long time) {
        if (place.isEmpty()) return;
        add(place, what.startsWith("powder.") ? what : "count." + what, n);
        tick(time);
    }

    private void gain(String at, String id, long n, long time) {
        if (n == 0) return;
        counted.merge(id, n, Long::sum);
        add(at, "item." + id, n);
        if (n > 0 && at.equals(place)) tick(time);
    }

    private void add(String at, String what, long n) {
        for (Notebook b : books) b.add(BOOK + at + "." + what, n);
    }

    private void tick(long now) {
        if (last >= 0) add(place, "time", Math.min(now - last, idle));
        last = now;
    }

    /** O tempo que ainda não foi para o caderno. */
    public long running(long now) { return last < 0 ? 0 : Math.min(now - last, idle); }

    /** Verdadeiro se faz tempo que nada entra. */
    public boolean idle(long now) { return last < 0 || now - last >= idle; }

    /** @param at um lugar, ou vazio para somar todos */
    public static Report report(Notebook book, String at, ToDoubleFunction<String> price) { return report(book, at, price, id -> false); }

    /** @param skip os itens que não contam, mesmo já guardados */
    public static Report report(Notebook book, String at, ToDoubleFunction<String> price, Predicate<String> skip) {
        Map<String, Long> items = new TreeMap<>();
        Map<String, Long> costs = new TreeMap<>();
        Map<String, Long> powder = new TreeMap<>();
        Map<String, Long> counts = new TreeMap<>();
        long[] time = {0};
        book.under(BOOK).forEach((key, n) -> {
            int dot = key.indexOf('.');
            if (dot < 0 || !at.isEmpty() && !key.substring(0, dot).equals(at)) return;
            String what = key.substring(dot + 1);
            if (what.equals("time")) time[0] += n;
            else if (what.startsWith("item.") && skip.test(what.substring(5))) return;
            else if (what.startsWith("item.")) items.merge(what.substring(5), n, Long::sum);
            else if (what.startsWith("cost.")) costs.merge(what.substring(5), n, Long::sum);
            else if (what.startsWith("powder.")) powder.merge(what.substring(7), n, Long::sum);
            else if (what.startsWith("count.")) counts.merge(what.substring(6), n, Long::sum);
        });
        List<Line> lines = lines(items, price);
        List<Line> spent = lines(costs, price);
        double out = spent.stream().mapToDouble(Line::coins).sum();
        return new Report(lines.stream().mapToDouble(Line::coins).sum() - out, out, time[0], lines, spent, powder, counts);
    }

    private static List<Line> lines(Map<String, Long> amounts, ToDoubleFunction<String> price) {
        List<Line> all = new ArrayList<>();
        amounts.forEach((id, n) -> { if (n > 0) all.add(new Line(id, n, price.applyAsDouble(id) * n)); });
        all.sort(Comparator.comparingDouble(Line::coins).reversed().thenComparing(Line::amount, Comparator.reverseOrder()));
        return all;
    }

    /** Apaga as contas deste caderno. */
    public static void clear(Notebook book) { for (String key : book.under(BOOK).keySet()) book.remove(BOOK + key); }

    /** Os lugares com alguma conta. */
    public static Set<String> places(Notebook book) {
        Set<String> all = new java.util.TreeSet<>();
        for (String key : book.under(BOOK).keySet()) all.add(key.substring(0, Math.max(0, key.indexOf('.'))));
        return all;
    }
}
