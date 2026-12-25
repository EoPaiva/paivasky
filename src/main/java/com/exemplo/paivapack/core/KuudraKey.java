package com.exemplo.paivapack.core;

import java.util.List;

/** Quanto custa a chave que abre o baú pago do Kuudra, na loja das facções e sem o desconto de reputação. Fonte: hypixelskyblock.minecraft.wiki/w/Kuudra_Keys */
public final class KuudraKey {
    private static final int[] COINS = {200_000, 400_000, 750_000, 1_500_000, 3_000_000};
    private static final int[] BLOCKS = {2, 4, 16, 40, 80};
    private static final int STARS = 2;

    private KuudraKey() { }

    /** @param floor como "K5"; zero se não é do Kuudra */
    public static double cost(String floor, Prices prices) {
        int tier = floor == null || !floor.matches("K[1-5]") ? 0 : floor.charAt(1) - '0';
        if (tier == 0) return 0;
        double sand = prices.buy("ENCHANTED_RED_SAND");
        double mycelium = prices.buy("ENCHANTED_MYCELIUM");
        double block = sand <= 0 ? mycelium : mycelium <= 0 ? sand : Math.min(sand, mycelium); // cada facção pede um
        return COINS[tier - 1] + BLOCKS[tier - 1] * Math.max(0, block) + STARS * Math.max(0, prices.buy("CORRUPTED_NETHER_STAR"));
    }

    /** O baú pago pede a chave do tier. */
    public static boolean needed(String chest, List<String> lore) {
        return chest.startsWith("Paid") || lore.stream().anyMatch(l -> l.strip().endsWith("Kuudra Key"));
    }
}
