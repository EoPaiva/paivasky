package com.exemplo.paivapack.core;

/** Vender um shard na hora ou anunciar. Só vale esperar quando o ganho é de verdade e os compradores chegam logo. Nada aqui vende. */
public final class ShardSell {
    public enum Way { OFFER, INSTANT, ESSENCE }

    /** O ganho precisa passar dos dois: uma parte do valor e um tanto de coins. */
    private static final double PART = 0.1;
    private static final double COINS = 10_000;
    /** Mais que isto esperando, o preço já é outro. */
    private static final double HOURS = 24;

    /** @param offer o que fica de anunciar, já sem a taxa @param instant o que fica de vender agora @param hours quanto os compradores levam para pegar tudo; infinito se ninguém compra */
    public record Advice(Way way, double offer, double instant, double hours) {
        public double best() { return way == Way.OFFER ? offer : instant; }
    }

    private ShardSell() { }

    /** @return nulo sem preço no Bazar */
    public static Advice of(Prices now, String id, String rarity, long amount) {
        if (now == null || amount <= 0) return null;
        double ask = now.ask(id), keep = 1 - Prices.BAZAAR_FEE;
        // Vender na hora só alcança os pedidos que existem
        double reach = Math.min(amount, now.bids(id));
        double instant = reach <= 0 ? 0 : now.sell(id, reach) * keep, offer = ask * amount * keep;
        if (ask <= 0 && instant <= 0) return null;
        double flow = now.boughtPerHour(id), hours = flow > 0 ? amount / flow : Double.POSITIVE_INFINITY;
        boolean worth = offer - instant >= Math.max(COINS, instant * PART) && hours <= HOURS;
        Attributes.Shard shard = Attributes.byId().get(id);
        double essence = shard != null && SafariList.named(shard.name()) != null ? now.ask(ShardSale.ESSENCE) * ShardSale.essence(rarity) * amount * keep : 0;
        Way way = essence > (worth ? offer : instant) ? Way.ESSENCE : worth ? Way.OFFER : Way.INSTANT;
        return new Advice(way, offer, instant, hours);
    }
}
