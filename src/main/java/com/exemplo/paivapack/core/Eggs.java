package com.exemplo.paivapack.core;

/** Os seis ovos da Hoppity's Hunt: três em cada dia, um dia sim e outro não, às 7h, 14h e 21h do SkyBlock, na primavera. */
public final class Eggs {
    public static final String[] MEALS = {"Breakfast", "Lunch", "Dinner", "Brunch", "Déjeuner", "Supper"};
    private static final long DAY = 1_200_000;
    private static final long YEAR = 372 * DAY;
    private static final long SPRING = 93 * DAY;

    private Eggs() { }

    private static long start(long now) { return now - Math.floorMod(now - SkyTime.EPOCH, YEAR); }

    public static boolean season(long now) { return now - start(now) < SPRING; }

    private static long first(int meal) { return (meal >= 3 ? DAY : 0) + (meal % 3 + 1) * 7 * DAY / 24; }

    /** A última vez que este ovo nasceu; zero se ainda não nasceu neste ano. */
    public static long born(int meal, long now) {
        long since = now - start(now) - first(meal);
        return since < 0 ? 0 : now - since % (2 * DAY);
    }

    /** Quando nasce de novo; zero se a caçada acaba antes. */
    public static long next(int meal, long now) {
        long born = born(meal, now);
        long next = born == 0 ? start(now) + first(meal) : born + 2 * DAY;
        return next - start(now) < SPRING ? next : 0;
    }

    public static boolean ready(int meal, long found, long now) {
        long born = born(meal, now);
        return season(now) && born > 0 && found < born;
    }

    public static int of(String meal) {
        for (int i = 0; i < MEALS.length; i++) if (MEALS[i].equals(meal)) return i;
        return -1;
    }
}
