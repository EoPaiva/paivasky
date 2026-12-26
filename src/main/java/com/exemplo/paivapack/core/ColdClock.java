package com.exemplo.paivapack.core;

/**
 * Quanto tempo falta para congelar no Mineshaft. O frio sobe um ponto a cada 5 segundos, mais devagar com Cold Resistance e 25% mais rápido a
 * cada dois minutos e meio lá dentro. Os números são os medidos pelo Surveyor (LGPL-3.0).
 */
public final class ColdClock {
    public static final int FREEZE = 100;
    private static final double EACH = 5;
    private static final double STEP = 150;
    private static final double FASTER = 0.25;

    private ColdClock() { }

    /** @param inside segundos desde a entrada @return segundos até congelar, sem usar fogueira */
    public static double left(int cold, double resistance, double inside) {
        double need = Math.max(0, FREEZE - cold) * EACH * (1 + Math.max(0, resistance) / 100);
        double now = Math.max(0, inside);
        while (true) {
            double step = Math.floor(now / STEP);
            double speed = 1 + FASTER * step;
            double room = ((step + 1) * STEP - now) * speed;
            if (need <= room) return now + need / speed - Math.max(0, inside);
            need -= room;
            now = (step + 1) * STEP;
        }
    }

    /** A Cold Resistance que a lista de jogadores mostra, ou 0. */
    public static int resistance(Iterable<String> tab) {
        for (String line : tab) {
            int at = line.indexOf("Cold Resistance:");
            if (at < 0) continue;
            String digits = line.substring(at + 16).replaceAll("[^\\d]", "");
            return digits.isEmpty() || digits.length() > 6 ? 0 : Integer.parseInt(digits);
        }
        return 0;
    }
}
