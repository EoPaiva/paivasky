package com.exemplo.paivapack.core;

import java.util.Locale;

/** Calendário do SkyBlock e números curtos. Um dia do SkyBlock dura 20 minutos. */
public final class SkyTime {
    public static final long EPOCH = 1_560_275_700_000L;
    private static final long DAY = 1_200_000;
    private static final long HOUR = DAY / 24;
    private static final long REAL_HOUR = 3_600_000;
    private static final int MONTH_DAYS = 31;
    public static final long YEAR = 12 * MONTH_DAYS * DAY;
    /** Um começo conhecido de Mist, segundo a wiki. */
    private static final long MIST = 1_767_267_300_000L;
    private static final long WEATHER = 20 * 60_000;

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

    /** Quanto falta para a reunião acabar. Zero fora dela. */
    public static long cultLeft(long now) {
        long inMonth = Math.floorMod(now - EPOCH, MONTH_DAYS * DAY);
        return cultIn(now) > 0 ? 0 : 6 * HOUR - inMonth % DAY;
    }

    /** O tempo das minas. @param mist o forte, um a cada três @param left quanto falta para acabar, ou para o próximo se não há nenhum agora */
    public record Weather(boolean on, boolean mist, long left) { }

    /** Aos 35 minutos de cada hora de verdade, por 20 minutos, igual em todos os servidores. */
    public static Weather weather(long now) {
        long hour = Math.floorDiv(now - MIST, REAL_HOUR);
        long into = Math.floorMod(now - MIST, REAL_HOUR);
        boolean on = into < WEATHER;
        return new Weather(on, Math.floorMod(on ? hour : hour + 1, 3) == 0, (on ? WEATHER : REAL_HOUR) - into);
    }

    /** Quanto falta para o próximo Mist começar; zero durante ele. */
    public static long mistIn(long now) {
        long into = Math.floorMod(now - MIST, 3 * REAL_HOUR);
        return into < WEATHER ? 0 : 3 * REAL_HOUR - into;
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

    /** O mês de agora, de 0 (Early Spring) a 11 (Late Winter). */
    public static int month(long now) { return (int) (Math.floorMod(now - EPOCH, YEAR) / (MONTH_DAYS * DAY)); }

    /** Quanto falta para o mês começar; zero se já é ele. */
    public static long monthIn(int month, long now) { return month == month(now) ? 0 : Math.floorMod(month * MONTH_DAYS * DAY - Math.floorMod(now - EPOCH, YEAR), YEAR); }

    /** O nome que o jogo usa, com o evento do mês quando há um. */
    public static String monthName(int month) {
        String name = new String[] {"Early ", "", "Late "}[month % 3] + new String[] {"Spring", "Summer", "Autumn", "Winter"}[month / 3];
        return switch (month) {
            case 3, 9 -> name + " (Traveling Zoo)";
            case 7 -> name + " (Spooky Festival)";
            case 11 -> name + " (Season of Jerry)";
            default -> name;
        };
    }

    public static String clock(long millis) {
        long s = Math.max(0, millis) / 1000;
        if (s >= 3600) return s / 3600 + "h " + String.format("%02dm", s % 3600 / 60);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    /** "45 min", "2 h" ou "1 h 30 min". */
    public static String span(long millis) {
        long minutes = Math.max(1, Math.round(millis / 60_000.0));
        if (minutes < 60) return minutes + " min";
        return minutes / 60 + " h" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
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
