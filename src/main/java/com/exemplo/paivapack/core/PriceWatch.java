package com.exemplo.paivapack.core;

/** Um preço que o jogador está esperando. */
public final class PriceWatch {
    public String id = "";
    public String name = "";
    public double price;
    /** Se espera o preço subir; senão, espera cair. */
    public boolean up;

    PriceWatch() { }

    /** @param now o preço de agora, que diz se o jogador espera subir ou cair */
    public PriceWatch(String id, String name, double price, double now) {
        this.id = id;
        this.name = name;
        this.price = price;
        up = price > now;
    }

    /** @param now o preço de agora, ou zero se não há */
    public boolean reached(double now) { return now > 0 && (up ? now >= price : now <= price); }

    /** O valor escrito, como "450m" ou "1.2k". Zero se não dá para entender. */
    public static double read(String text) {
        String clean = text.strip().toLowerCase(java.util.Locale.ROOT);
        return clean.matches("\\d[\\d,]*(?:\\.\\d+)?[kmb]?") ? Digits.amount(clean) : 0;
    }
}
