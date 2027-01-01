package com.exemplo.paivapack.core;

/** Para que serve a placa que o servidor abriu, pelo que ele deixa escrito embaixo. */
public enum SignKind {
    SEARCH, AMOUNT, PRICE, AUCTION, OTHER;

    /** O mais que cabe em uma linha que o servidor lê inteira. */
    private static final int WIDE = 15;

    public static SignKind of(String third, String fourth) {
        if (third.strip().endsWith("query") || fourth.strip().endsWith("query")) return SEARCH;
        if (third.contains("price")) return PRICE;
        if (third.strip().equals("Your auction") && fourth.strip().equals("starting bid")) return AUCTION;
        return fourth.strip().equals("to order") ? AMOUNT : OTHER;
    }

    /** Um nome grande vai em duas linhas, cortado entre palavras; o servidor junta as duas. */
    public static String[] split(String text) {
        String clean = text.strip();
        if (clean.length() <= WIDE) return new String[] {clean, ""};
        int cut = clean.lastIndexOf(' ', WIDE);
        if (cut <= 0) return new String[] {clean.substring(0, WIDE), clean.substring(WIDE, Math.min(clean.length(), 2 * WIDE))};
        String rest = clean.substring(cut + 1);
        return new String[] {clean.substring(0, cut), rest.length() > WIDE ? rest.substring(0, WIDE).strip() : rest};
    }
}
