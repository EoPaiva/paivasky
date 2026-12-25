package com.exemplo.paivapack.core;

/** O XP que cada nível das Catacombs pede. */
public final class CataLevel {
    private static final long[] EACH = {50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400, 20000, 27600, 38000,
            52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000, 2500000, 3300000, 4300000, 5600000,
            7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000, 38000000, 48000000, 60000000, 75000000, 93000000, 116250000};
    /** Depois do 50, todos pedem o mesmo. */
    private static final long AFTER = 200_000_000;

    private CataLevel() { }

    /** Todo o XP até chegar neste nível. */
    public static double total(int level) {
        double sum = 0;
        for (int i = 0; i < level; i++) sum += i < EACH.length ? EACH[i] : AFTER;
        return sum;
    }

    /** O nível com a parte quebrada, como 34,5. */
    public static double of(double xp) {
        int level = 0;
        while (xp >= next(level)) xp -= next(level++);
        return level + xp / next(level);
    }

    private static long next(int level) { return level < EACH.length ? EACH[level] : AFTER; }
}
