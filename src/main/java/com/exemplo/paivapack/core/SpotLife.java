package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** Até quando um hotspot visto continua marcado. O servidor só conta dos que estão perto; dos outros, vale a última vez que apareceram. */
public final class SpotLife {
    private static final long SURE = 3_000;
    private static final long FRESH = 5_000;
    private static final long FORGET = 5 * 60_000;
    /** A esta distância o servidor sempre manda o hotspot. */
    private static final double NEAR = 40;
    /** A distância em que ele aparece muda um pouco com o ângulo. */
    private static final double SAFE = 0.7;

    private SpotLife() { }

    /** @param unseen há quanto tempo ele não aparece @param far de quão longe ele já foi visto */
    public static boolean gone(long unseen, double away, double far) { return unseen > FORGET || unseen > SURE && away < Math.max(NEAR, far * SAFE); }

    public static String label(String buff, long unseen) {
        String name = buff.isEmpty() ? "Hotspot" : buff;
        return unseen <= FRESH ? name : name + t(", visto há ", ", seen ") + SkyTime.clock(unseen) + t("", " ago");
    }
}
