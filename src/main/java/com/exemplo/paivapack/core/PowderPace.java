package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Quanto pó entra por hora de trabalho, em cada lugar. O chat e o saldo contam o mesmo ganho uma vez só, um reembolso não é produção
 * e o tempo parado não conta.
 */
public final class PowderPace {
    /** Sem ganho por este tempo, a pessoa parou. */
    static final long IDLE = 90_000;
    /** Menos que isto não é uma amostra. */
    static final long LEAST = 180_000;
    /** Tempo para uma faixa entre sessões. */
    private static final long LONG = 300_000;
    private static final long REFUND = 20_000;
    private static final int MOST = 200;

    public static final class Session {
        public String place = "";
        public long start;
        public long time;
        public long last;
        /** Pó em dobro ligado: não vale como ritmo de sempre. */
        public boolean event;
        public Map<String, Long> got = new TreeMap<>();
    }

    /** @param low,high por hora na pior e na melhor sessão longa, ou vazios com menos de três */
    public record Method(String place, Map<String, Double> hour, long time, int sessions, Map<String, Double> low, Map<String, Double> high) { }

    /** @param hours tempo total, ou NaN sem ritmo para algum tipo; {@code each} o tempo em cada lugar */
    public record Time(double hours, Map<String, Double> each) { }

    /**
     * Os bônus que o jogo dá uma vez por dia: não valem como ritmo.
     *
     * @param size   quanto pó cada um dá
     * @param powder o Daily Powder está aberto
     * @param grind  o pó que o Daily Grind dá neste lugar, ou vazio
     */
    public record Daily(long size, boolean powder, String grind, String day, Map<String, String> taken) {
        private long recurring(String type, long up) {
            if (powder) up = without("powder " + type, up);
            return grind.equals(type) ? without("grind " + type, up) : up;
        }

        private long without(String key, long up) {
            if (size <= 0 || up < size || day.equals(taken.get(key))) return up;
            taken.put(key, day);
            return up - size;
        }
    }

    private final Map<String, Long> balance = new HashMap<>();
    private long refund = -REFUND;

    /** Árvore resetada: o que o saldo subir agora é devolução. */
    public void reset(long now) {
        refund = now;
        balance.clear();
    }

    /** Outro servidor ou o saldo sumiu: o próximo valor é só o ponto de partida. */
    public void rebase() { balance.clear(); }

    /** O saldo que o Tab mostra. @return se algo entrou */
    public boolean balance(List<Session> all, Map<String, Long> now, String place, boolean event, Daily daily, long time) {
        boolean news = false;
        for (var e : now.entrySet()) {
            Long was = balance.put(e.getKey(), e.getValue());
            if (was == null || time - refund < REFUND) continue;
            long up = e.getValue() - was;
            if (up > 0) news |= gain(all, e.getKey(), daily == null ? up : daily.recurring(e.getKey(), up), place, event, time);
        }
        return news;
    }

    /** Um ganho escrito no chat. Só vale para o pó cujo saldo não está à vista: o saldo já traz o mesmo ganho. */
    public boolean chat(List<Session> all, String type, long n, String place, boolean event, long time) {
        return !balance.containsKey(type) && gain(all, type, n, place, event, time);
    }

    private static boolean gain(List<Session> all, String type, long n, String place, boolean event, long time) {
        if (n <= 0 || place.isEmpty()) return false;
        Session s = all.isEmpty() ? null : all.getLast();
        if (s == null || !s.place.equals(place) || s.event != event || time - s.last > IDLE) {
            // O primeiro ganho abre o relógio: não dá para saber quanto tempo ele levou
            s = new Session();
            s.place = place;
            s.event = event;
            s.start = s.last = time;
            all.add(s);
            while (all.size() > MOST) all.removeFirst();
            return true;
        }
        s.time += time - s.last;
        s.last = time;
        s.got.merge(type, n, Long::sum);
        return true;
    }

    /** O ritmo de cada lugar com amostra bastante, dos últimos dias primeiro. */
    public static List<Method> methods(List<Session> all) {
        Map<String, List<Session>> by = new TreeMap<>();
        for (Session s : all) if (!s.event && s.time > 0) by.computeIfAbsent(s.place, k -> new ArrayList<>()).add(s);
        List<Method> methods = new ArrayList<>();
        by.forEach((place, mine) -> {
            long time = mine.stream().mapToLong(s -> s.time).sum();
            if (time < LEAST) return;
            Map<String, Double> hour = new TreeMap<>();
            for (Session s : mine) s.got.forEach((k, v) -> hour.merge(k, v * 3_600_000.0 / time, Double::sum));
            List<Session> whole = mine.stream().filter(s -> s.time >= LONG).toList();
            Map<String, Double> low = new TreeMap<>();
            Map<String, Double> high = new TreeMap<>();
            if (whole.size() >= 3) {
                for (String type : hour.keySet()) {
                    low.put(type, whole.stream().mapToDouble(s -> s.got.getOrDefault(type, 0L) * 3_600_000.0 / s.time).min().orElse(0));
                    high.put(type, whole.stream().mapToDouble(s -> s.got.getOrDefault(type, 0L) * 3_600_000.0 / s.time).max().orElse(0));
                }
            }
            methods.add(new Method(place, hour, time, mine.size(), low, high));
        });
        return methods;
    }

    /**
     * O menor tempo que cobre tudo, dividindo as horas entre os lugares: ganhos do mesmo lugar correm juntos, lugares diferentes se somam.
     * Com três tipos de pó, a melhor resposta usa no máximo três lugares, então basta provar cada combinação.
     */
    public static Time time(Map<String, Long> missing, List<Map<String, Double>> rates, List<String> places) {
        List<String> need = missing.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();
        if (need.isEmpty()) return new Time(0, Map.of());
        for (String type : need) if (rates.stream().noneMatch(r -> r.getOrDefault(type, 0.0) > 0)) return new Time(Double.NaN, Map.of());
        double best = Double.POSITIVE_INFINITY;
        double[] won = null;
        int n = rates.size();
        int k = need.size();
        for (int set = 1; set < 1 << n; set++) {
            int size = Integer.bitCount(set);
            if (size > k) continue;
            for (int rows = 1; rows < 1 << k; rows++) {
                if (Integer.bitCount(rows) != size) continue;
                double[] t = solve(set, rows, need, missing, rates);
                if (t == null) continue;
                double sum = 0;
                boolean good = true;
                for (double v : t) {
                    good &= v >= -1e-9;
                    sum += v;
                }
                for (int i = 0; good && i < k; i++) {
                    double got = 0;
                    for (int m = 0; m < n; m++) got += t[m] * rates.get(m).getOrDefault(need.get(i), 0.0);
                    good = got >= missing.get(need.get(i)) * (1 - 1e-9);
                }
                if (good && sum < best) {
                    best = sum;
                    won = t;
                }
            }
        }
        if (won == null) return new Time(Double.NaN, Map.of());
        Map<String, Double> each = new TreeMap<>();
        for (int m = 0; m < n; m++) if (won[m] > 1e-9) each.put(places.get(m), won[m]);
        return new Time(best, each);
    }

    /** Eliminação simples do sistema em que cada tipo escolhido é coberto na conta exata. */
    private static double[] solve(int set, int rows, List<String> need, Map<String, Long> missing, List<Map<String, Double>> rates) {
        List<Integer> cols = new ArrayList<>();
        for (int m = 0; m < rates.size(); m++) if ((set >> m & 1) != 0) cols.add(m);
        int size = cols.size();
        double[][] a = new double[size][size + 1];
        int r = 0;
        for (int i = 0; i < need.size(); i++) {
            if ((rows >> i & 1) == 0) continue;
            for (int c = 0; c < size; c++) a[r][c] = rates.get(cols.get(c)).getOrDefault(need.get(i), 0.0);
            a[r++][size] = missing.get(need.get(i));
        }
        for (int c = 0; c < size; c++) {
            int top = c;
            for (int i = c + 1; i < size; i++) if (Math.abs(a[i][c]) > Math.abs(a[top][c])) top = i;
            if (Math.abs(a[top][c]) < 1e-9) return null;
            double[] swap = a[c];
            a[c] = a[top];
            a[top] = swap;
            for (int i = 0; i < size; i++) {
                if (i == c) continue;
                double f = a[i][c] / a[c][c];
                for (int j = c; j <= size; j++) a[i][j] -= f * a[c][j];
            }
        }
        double[] t = new double[rates.size()];
        for (int c = 0; c < size; c++) t[cols.get(c)] = a[c][size] / a[c][c];
        return t;
    }
}
