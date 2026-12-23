package com.exemplo.paivapack.core;

import java.util.Locale;

/** Número escrito pelo servidor ou por outro jogador. Um texto torto vira zero: nunca pode derrubar o jogo. */
public final class Digits {
    private Digits() { }

    public static int whole(String text) { return (int) Math.clamp(large(text), Integer.MIN_VALUE, Integer.MAX_VALUE); }

    public static long large(String text) {
        try {
            return Long.parseLong(clean(text));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static double real(String text) {
        try {
            return Double.parseDouble(clean(text));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Aceita também "20k" e "1.5M". */
    public static double amount(String text) {
        String clean = clean(text).toLowerCase(Locale.ROOT);
        int zeros = clean.isEmpty() ? 0 : "kmb".indexOf(clean.charAt(clean.length() - 1)) + 1;
        return zeros == 0 ? real(clean) : real(clean.substring(0, clean.length() - 1)) * Math.pow(1000, zeros);
    }

    private static String clean(String text) { return text == null ? "" : text.replace(",", "").strip(); }
}
