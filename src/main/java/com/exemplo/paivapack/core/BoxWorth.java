package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Quanto vale o que está na Hunting Box, e quanto disso o mod consegue mesmo ver. */
public final class BoxWorth {
    /** @param offer anunciando no preço de agora @param instant vendendo tudo na hora, uma oferta depois da outra @param deep há compradores para a quantidade toda */
    public record Row(Attributes.Shard shard, long own, double offer, double instant, boolean deep) { }

    /** @param rows do que vale mais para o que vale menos @param priceless os que o Bazar não tem */
    public record Total(List<Row> rows, List<Attributes.Shard> priceless, double offer, double instant) {
        /** Depois da taxa de quem vende. */
        public double left() { return offer * (1 - Prices.BAZAAR_FEE); }
    }

    private BoxWorth() { }

    /** @param own quantos de cada, por id @param by os shards por id */
    public static Total of(Prices now, Map<String, Long> own, Map<String, Attributes.Shard> by) {
        List<Row> rows = new ArrayList<>();
        List<Attributes.Shard> priceless = new ArrayList<>();
        double offer = 0, instant = 0;
        for (var e : own.entrySet()) {
            Attributes.Shard s = by.get(e.getKey());
            long n = e.getValue();
            if (s == null || n <= 0) continue;
            double ask = now == null ? 0 : now.buy(s.id());
            if (ask <= 0) {
                priceless.add(s);
                continue;
            }
            Row r = new Row(s, n, ask * n, now.sell(s.id(), n), now.bids(s.id()) >= n);
            rows.add(r);
            offer += r.offer;
            instant += r.instant;
        }
        rows.sort(Comparator.comparingDouble(Row::offer).reversed().thenComparing(r -> r.shard.name()));
        priceless.sort(Comparator.comparing(Attributes.Shard::name));
        return new Total(rows, priceless, offer, instant);
    }
}
