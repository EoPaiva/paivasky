package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O que a Forge faz e quanto rende, pela lista do SkyCofl. */
public final class ForgeFlips {
    public static final String ADDRESS = Cofl.SITE + "/api/flip/forge";
    /** Menos vendas por dia que isto, e o item fica parado na mão. */
    private static final double SLOW = 1;
    /** O que o Bazar e a casa de leilões ficam. */
    private static final double FEE = 0.0125;
    private static final double AUCTION_FEE = 0.02;

    /**
     * @param seconds quanto demora
     * @param hotm    o nível do Heart of the Mountain que ela pede
     * @param perDay  quantos são vendidos por dia
     * @param parts   os materiais e quanto cada um custa
     */
    public record Flip(String id, String name, double sell, double cost, double seconds, int hotm, double perDay, Map<String, Part> parts) {
        public double profit() { return sell - cost; }

        /** Um lugar da Forge trabalhando sem parar, sem passar do que o mercado compra: o que leva segundos não rende bilhões. */
        public double hourly() { return profit() * Math.min(3600 / seconds, perDay / 24); }
    }

    public record Part(double count, double cost) { }

    private ForgeFlips() { }

    /** Só o que dá lucro e tem quem compre, do que mais rende por hora para o que menos rende. */
    public static List<Flip> read(String json, java.util.function.Predicate<String> bazaar) {
        List<Flip> all = new ArrayList<>();
        for (Tree t : Tree.parse(json).list("")) {
            Tree c = t.at("craftData");
            String id = c.text("itemId");
            double seconds = t.number("duration");
            double median = c.number("median");
            // Um leilão sozinho pode pedir qualquer preço: a venda conta pelo menor entre ele e a mediana
            double sell = median > 0 ? Math.min(median, c.number("sellPrice")) : c.number("sellPrice");
            sell *= 1 - (bazaar.test(id) ? FEE : AUCTION_FEE);
            double cost = c.number("craftCost");
            if (id.isEmpty() || seconds <= 0 || cost <= 0 || sell <= cost || c.number("volume") < SLOW) continue;
            Map<String, Part> parts = new LinkedHashMap<>();
            for (Tree p : c.list("ingredients")) parts.put(p.text("itemId"), new Part(p.number("count"), p.number("cost")));
            all.add(new Flip(id, c.text("itemName").replaceAll("§.", ""), sell, cost, seconds, (int) t.whole("requiredHotMLevel"), c.number("volume"), parts));
        }
        all.sort(Comparator.comparingDouble(f -> -f.hourly()));
        return all;
    }
}
