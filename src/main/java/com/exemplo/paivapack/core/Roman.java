package com.exemplo.paivapack.core;

/** Números romanos dos níveis do SkyBlock. Quem desliga os romanos nas opções do jogo vê números comuns. */
public final class Roman {
    private static final String LETTERS = "IVXLCDM";
    private static final int[] VALUES = {1, 5, 10, 50, 100, 500, 1000};
    private static final String[] UNITS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
    private static final int[] WORTH = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};

    private Roman() { }

    /** Zero se o texto não é um número. */
    public static int of(String text) {
        if (text.matches("\\d{1,9}")) return Integer.parseInt(text);
        int sum = 0;
        int before = 0;
        for (int i = text.length() - 1; i >= 0; i--) {
            int at = LETTERS.indexOf(text.charAt(i));
            if (at < 0) return 0;
            sum += VALUES[at] < before ? -VALUES[at] : VALUES[at];
            before = Math.max(before, VALUES[at]);
        }
        return sum > 0 && write(sum).equals(text) ? sum : 0;
    }

    private static String write(int n) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < UNITS.length; i++) for (; n >= WORTH[i]; n -= WORTH[i]) text.append(UNITS[i]);
        return text.toString();
    }

    /** O nível no fim de "Sharpness VII" ou "Combat 60"; zero se não há. */
    public static int last(String name) { return of(name.substring(name.lastIndexOf(' ') + 1)); }
}
