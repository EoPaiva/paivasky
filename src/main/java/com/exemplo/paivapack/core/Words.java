package com.exemplo.paivapack.core;

import java.util.List;

/** Os dois idiomas do pacote. Cada texto traz as duas versões no mesmo lugar, então nenhuma pode faltar. */
public final class Words {
    private static boolean english;

    private Words() { }

    /**
     * @param chosen "pt", "en" ou vazio para seguir o jogo
     * @param game   idioma do Minecraft, como pt_br
     */
    public static void use(String chosen, String game) {
        english = chosen.isEmpty() ? !game.startsWith("pt") : chosen.equals("en");
    }

    public static boolean english() { return english; }

    /** "Ana, Bia e Caio". */
    public static String and(List<String> names) {
        int last = names.size() - 1;
        return last < 1 ? String.join("", names) : String.join(", ", names.subList(0, last)) + t(" e ", " and ") + names.get(last);
    }

    /** Um número inteiro por extenso: 64.124 em português, 64,124 em inglês. */
    public static String whole(long n) { return String.format(english ? java.util.Locale.US : java.util.Locale.GERMANY, "%,d", n); }

    public static String t(String portuguese, String englishText) { return english ? englishText : portuguese; }
}
