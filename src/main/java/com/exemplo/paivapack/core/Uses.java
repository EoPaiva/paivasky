package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Para que serve cada item: as receitas ao contrário. */
public final class Uses {
    /** Vale parar para vender. */
    private static final double WORTH = 1_000_000;
    private static Map<String, List<String>> all;

    private Uses() { }

    /** O que se fabrica com ele. */
    public static synchronized List<String> of(String id) {
        if (all == null) {
            all = new HashMap<>();
            Recipes.all().forEach((made, ways) -> {
                for (Recipes.Way way : ways) for (Recipes.Part p : way.parts()) {
                    List<String> to = all.computeIfAbsent(p.id(), k -> new ArrayList<>());
                    if (!to.contains(made)) to.add(made);
                }
            });
        }
        return all.getOrDefault(id, List.of());
    }

    /** De onde ele costuma vir, do jeito mais fácil ao mais trabalhoso. */
    public static String source(boolean bazaar, boolean auction, boolean crafted) {
        List<String> ways = new ArrayList<>();
        if (bazaar) ways.add(t("Bazar", "Bazaar"));
        if (auction) ways.add(t("leilão", "auction"));
        if (crafted) ways.add(t("fabricando", "crafting"));
        return ways.isEmpty() ? t("drop, missão ou loja de NPC", "drop, quest or NPC shop") : String.join(", ", ways);
    }

    /** @param worth quanto a pilha vale à venda; @param npc quanto o NPC paga por ela */
    public static String advice(double worth, double npc, int uses) {
        if (worth >= WORTH) return t("vale dinheiro, não jogue fora", "worth money, do not throw it away");
        if (uses > 0) return t("guarde se for fabricar", "keep it if you will craft");
        if (worth > npc && worth > 0) return t("pode vender", "you can sell it");
        return npc > 0 ? t("pode vender a um NPC", "you can sell it to an NPC") : t("sem uso conhecido", "no known use");
    }
}
