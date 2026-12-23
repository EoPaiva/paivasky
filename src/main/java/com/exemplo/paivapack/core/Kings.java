package com.exemplo.paivapack.core;

/** Os sete reis das Dwarven Mines: cada um fica no trono por um dia do SkyBlock. */
public final class Kings {
    public static final String[] NAMES = {"Brammor", "Emkam", "Redros", "Erren", "Thormyr", "Emmor", "Grandan"};
    private static final long DAY = 1_200_000;
    private static final int MONTH = 31;

    private Kings() { }

    private static int at(long day) { return (int) ((Math.floorMod(day, (long) MONTH) + 1 + 5) % NAMES.length); }

    private static long day(long now) { return Math.floorDiv(now - SkyTime.EPOCH, DAY); }

    public static int now(long now) { return at(day(now)); }

    /** Quanto falta para um rei que ainda não foi visto; zero se ele está lá agora, -1 se todos foram vistos. */
    public static long next(long now, long seen) {
        for (int i = 0; i < MONTH; i++) {
            if ((seen >> at(day(now) + i) & 1) == 0) return i == 0 ? 0 : (day(now) + i) * DAY + SkyTime.EPOCH - now;
        }
        return -1;
    }

    /** O rei que virá daqui a esse tanto. */
    public static String name(long when) { return NAMES[now(when)]; }
}
