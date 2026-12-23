package com.exemplo.paivapack.core;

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

    public static String t(String portuguese, String englishText) { return english ? englishText : portuguese; }
}
