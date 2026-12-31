package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * O que fazer com cada shard do Safari: anunciar, vender na hora ou trocar por Safari Essence.
 * A regra e os limites são os do Sparkling Mutuals 6.1.0 (LGPL-2.1-only, JohnCEO). Só orienta: nunca vende nem troca nada.
 */
public final class ShardSale {
    public static final String ESSENCE = "ESSENCE_SAFARI";
    /** Um preço mais velho que isto não serve para decidir. */
    public static final long FRESH = 180_000;
    /** Versão da tabela de essência por raridade: 1, 2, 4, 8 e 16. */
    public static final int TABLE = 1;
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY");

    public enum Way { OFFER, INSTANT, SALVAGE }

    public enum Why { ESSENCE_WINS, SMALL_GAIN_MANY, SMALL_GAIN_SLOW, QUICK, OFFER_WINS }

    /** Os três valores são brutos, do lote inteiro. @param weekly quantos por semana saem dos anúncios, ou NaN @param average a média dos 37, ou NaN se faltar algum */
    public record Choice(Way way, Why why, double offer, double instant, double salvage, double weekly, double average) {
        public double best() { return switch (way) { case OFFER -> offer; case INSTANT -> instant; case SALVAGE -> salvage; }; }

        /** A procura contra a média do Safari, ou NaN. */
        public double ratio() { return average > 0 ? weekly / average : Double.NaN; }

        /** O que chega à carteira: o Bazar cobra a taxa de venda; a essência é contada pelo preço de anunciar. */
        public double left() { return best() * (1 - Prices.BAZAAR_FEE); }
    }

    /** @param own quantos o jogador tem, ou -1 se a caixa ainda não mostrou @param choice nulo sem preço recente */
    public record Row(Attributes.Shard shard, long own, Choice choice) { }

    private ShardSale() { }

    /** Quanta essência cada um rende, ou 0 se a raridade é outra. */
    public static int essence(String rarity) {
        int at = TIERS.indexOf(rarity);
        return at < 0 ? 0 : 1 << at;
    }

    /** @param ask o anúncio mais barato @param bid a maior oferta de quem compra @param essence a essência, pelo preço de anunciar */
    public static Choice compare(double ask, double bid, double essence, int yield, long amount, double weekly, double average) {
        double offer = ask * amount, instant = bid * amount, salvage = essence * yield * amount;
        boolean slow = average > 0 && weekly < average * 0.5;
        boolean many = amount > weekly / 7;
        Way way = Way.OFFER;
        Why why = Why.OFFER_WINS;
        if (salvage >= offer && salvage >= instant) {
            way = Way.SALVAGE;
            why = Why.ESSENCE_WINS;
        } else if ((slow && offer <= salvage * 1.25 || many && offer <= salvage * 1.5) && salvage >= instant) {
            way = Way.SALVAGE;
            why = many ? Why.SMALL_GAIN_MANY : Why.SMALL_GAIN_SLOW;
        } else if ((slow || many) && instant >= salvage && offer <= instant * 1.1) {
            way = Way.INSTANT;
            why = Why.QUICK;
        }
        return new Choice(way, why, offer, instant, salvage, weekly, average);
    }

    /** O preço tem no máximo três minutos. */
    public static boolean fresh(long at, long now) { return at > 0 && now - at <= FRESH; }

    /**
     * Os 37 do Safari: primeiro o que o jogador tem, do que rende mais; depois os outros, pelo valor de um.
     *
     * @param own quantos ele tem, por id; os que faltam aqui a caixa ainda não mostrou
     * @param now nulo sem preço recente
     */
    public static List<Row> all(Prices now, Map<String, Long> own) {
        List<Attributes.Shard> shards = SafariList.all().stream().map(c -> Attributes.named(c.name())).filter(java.util.Objects::nonNull).toList();
        double sum = 0;
        for (Attributes.Shard s : shards) sum += now == null ? Double.NaN : now.demand(s.id());
        double average = sum / shards.size(); // um sem dado estraga a conta de propósito: a média é dos 37 ou de nenhum
        List<Row> rows = new ArrayList<>();
        for (Attributes.Shard s : shards) {
            long n = own.getOrDefault(s.id(), -1L);
            boolean known = now != null && now.ask(s.id()) > 0 && now.bid(s.id()) > 0 && now.ask(ESSENCE) > 0;
            rows.add(new Row(s, n, known ? compare(now.ask(s.id()), now.bid(s.id()), now.ask(ESSENCE), essence(s.rarity()), Math.max(1, n), now.demand(s.id()), average) : null));
        }
        rows.sort(Comparator.comparing((Row r) -> r.own <= 0).thenComparing(r -> r.choice == null ? 1 : -r.choice.best()).thenComparing(r -> r.shard.name()));
        return rows;
    }
}
