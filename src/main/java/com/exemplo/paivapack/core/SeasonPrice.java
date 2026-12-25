package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.Cofl.Point;
import java.util.ArrayList;
import java.util.List;

/** Em que mês do SkyBlock um item costuma ficar mais barato e mais caro. O ano do SkyBlock passa em pouco mais de cinco dias, então meio ano de preços já mostra dezenas de voltas. */
public final class SeasonPrice {
    /** @param cheap o mês, de 0 a 11; @param low quanto do normal ele custa ali, como 0,9 */
    public record Best(int cheap, double low, int dear, double high) { }

    private static final long HALF_DAY = 12 * 3600;
    private static final long YEAR = SkyTime.YEAR / 1000;
    private static final long MONTH = YEAR / 12;
    private static final long LOOK = 180 * 86_400L;
    /** Menos do que isto por mês é sorte, não época. */
    private static final int ENOUGH = 12;
    private static final double CLEAR = 0.97;
    private static final double OFTEN = 0.75;

    private SeasonPrice() { }

    /** @param days um preço por dia, do mais antigo para o mais novo; @return nulo se o item não tem época */
    public static Best of(List<Point> days) {
        if (days.isEmpty()) return null;
        long from = days.getLast().time() - LOOK;
        List<Point> all = days.stream().filter(p -> p.time() >= from).toList();
        List<List<Double>> months = new ArrayList<>();
        for (int i = 0; i < 12; i++) months.add(new ArrayList<>());
        for (Point p : all) {
            // Contra a média do ano em volta: assim uma alta ou queda longa não vira "época"
            List<Point> around = all.stream().filter(o -> Math.abs(o.time() - p.time()) <= YEAR / 2).toList();
            if (around.size() < 5) continue;
            double part = p.average() / around.stream().mapToDouble(Point::average).average().orElseThrow();
            long at = Math.floorMod(p.time() + HALF_DAY - SkyTime.EPOCH / 1000, YEAR);
            for (int m = 0; m < 12; m++) {
                long off = Math.abs(at - (m * MONTH + MONTH / 2));
                if (Math.min(off, YEAR - off) <= MONTH) months.get(m).add(part);
            }
        }
        int cheap = 0;
        int dear = 0;
        double[] middle = new double[12];
        for (int m = 0; m < 12; m++) {
            List<Double> parts = months.get(m);
            if (parts.size() < ENOUGH) return null;
            parts.sort(null);
            middle[m] = parts.get(parts.size() / 2);
            if (middle[m] < middle[cheap]) cheap = m;
            if (middle[m] > middle[dear]) dear = m;
        }
        long under = months.get(cheap).stream().filter(p -> p < 1).count();
        return middle[cheap] > CLEAR || under < OFTEN * months.get(cheap).size() ? null : new Best(cheap, middle[cheap], dear, middle[dear]);
    }
}
