package com.exemplo.paivapack.core;

import java.util.Locale;

/** Calendário do SkyBlock e números curtos. Um dia do SkyBlock dura 20 minutos. */
public final class SkyTime {
    public static final long EPOCH = 1_560_275_700_000L;
    private static final long DAY = 1_200_000;
    private static final long HOUR = DAY / 24;
    private static final long REAL_HOUR = 3_600_000;
    private static final int MONTH_DAYS = 31;

    private SkyTime() { }

    /** Quanto falta para a reunião do Culto da Estrela: dias 7, 14, 21 e 28, da meia-noite às 6h. Zero se está acontecendo. */
    public static long cultIn(long now) {
        long inMonth = Math.floorMod(now - EPOCH, MONTH_DAYS * DAY);
        for (int day = 7; day <= 28; day += 7) {
            long start = (day - 1) * DAY;
            if (inMonth < start) return start - inMonth;
            if (inMonth < start + 6 * HOUR) return 0;
        }
        return MONTH_DAYS * DAY - inMonth + 6 * DAY;
    }

    public static long darkAuctionIn(long now) { return REAL_HOUR - Math.floorMod(now - EPOCH, REAL_HOUR); }

    /** O concurso do Jacob começa aos 15 minutos de cada hora. */
    public static long contestIn(long now) { return REAL_HOUR - Math.floorMod(now - EPOCH - 20 * 60_000, REAL_HOUR); }

    /** Quanto falta para o próximo ovo da Hoppity's Hunt: às 7h, 14h e 21h do SkyBlock, só na primavera. Negativo fora dela. */
    public static long eggIn(long now) {
        long inYear = Math.floorMod(now - EPOCH, 12 * MONTH_DAYS * DAY);
        if (inYear >= 3 * MONTH_DAYS * DAY) return -1;
        long today = inYear % DAY;
        for (int hour = 7; hour <= 21; hour += 7) if (today < hour * HOUR) return hour * HOUR - today;
        return DAY - today + 7 * HOUR;
    }

    /** O ano do SkyBlock, como no calendário do jogo. */
    public static int year(long now) { return (int) ((now - EPOCH) / (12 * MONTH_DAYS * DAY)) + 1; }

    public static String clock(long millis) {
        long s = Math.max(0, millis) / 1000;
        if (s >= 3600) return s / 3600 + "h " + String.format("%02dm", s % 3600 / 60);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    public static String number(double value) {
        String[] units = {"", "k", "M", "B"};
        int unit = 0;
        while (Math.abs(value) >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        String text = String.format(Locale.ROOT, unit == 0 ? "%.0f" : "%.1f", Math.floor(value * 10) / 10);
        return (text.endsWith(".0") ? text.substring(0, text.length() - 2) : text) + units[unit];
    }
}
