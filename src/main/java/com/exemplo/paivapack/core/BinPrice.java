package com.exemplo.paivapack.core;

/**
 * Quanto sobra de um leilão BIN. A taxa de anunciar sobe por faixa e vale sobre o preço inteiro, então pedir um pouco menos às vezes rende mais.
 * O preço do tempo do anúncio fica de fora: ele muda com a duração. Números de https://hypixelskyblock.minecraft.wiki/w/Auction_House
 */
public final class BinPrice {
    private static final double SMALL = 10_000_000;
    private static final double BIG = 100_000_000;
    /** Receber até este valor não tem taxa, e a taxa nunca deixa menos do que ele. */
    private static final double FREE = 1_000_000;

    private BinPrice() { }

    /** O que se paga para anunciar. */
    public static double listing(double price) { return price * (price > BIG ? 0.025 : price >= SMALL ? 0.02 : 0.01); }

    /** O que se paga ao receber. Com a Derpy, quatro vezes mais. */
    public static double claiming(double price, boolean derpy) { return price <= FREE ? 0 : Math.min(price * (derpy ? 0.04 : 0.01), price - FREE); }

    public static double left(double price, boolean derpy) { return price - listing(price) - claiming(price, derpy); }

    /** Um preço menor que deixa mais dinheiro, ou zero se não há. */
    public static double better(double price, boolean derpy) {
        double under = price > BIG ? BIG : price >= SMALL ? SMALL - 1 : 0;
        return under > 0 && left(under, derpy) > left(price, derpy) ? under : 0;
    }

    /** Uma moeda abaixo do mais barato. */
    public static double under(double lowest) { return Math.max(1, Math.floor(lowest) - 1); }
}
