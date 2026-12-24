package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que a loja da Elizabeth vende por Bits e quantas moedas cada Bit vira na revenda. */
public final class BitsShop {
    /** @param each moedas por Bit */
    public record Offer(String id, double bits, double coins, double each) { }

    private static final Pattern COST = Pattern.compile("(?:Cost:? )?([\\d,]+) Bits");
    private static final Map<String, Double> PRICES = new LinkedHashMap<>();

    static {
        String[] all = ("GOD_POTION_2 1500 KISMET_FEATHER 1350 KAT_FLOWER 500 KAT_BOUQUET 2500 HEAT_CORE 3000 HYPER_CATALYST_UPGRADE 300 ULTIMATE_CARROT_CANDY_UPGRADE 8000 "
                + "COLOSSAL_EXP_BOTTLE_UPGRADE 1200 JUMBO_BACKPACK_UPGRADE 4000 MINION_STORAGE_EXPANDER 1500 MATRIARCH_PARFUM 1200 HOLOGRAM 2000 DITTO_BLOB 600 BUILDERS_WAND 12000 "
                + "BLOCK_ZAPPER 5000 BITS_TALISMAN 15000 SHARD_BITBUG 5000 POCKET_SACK_IN_A_SACK 8000 LARGE_DUNGEON_SACK 14000 RUNE_SACK 14000 FLOWER_SACK 14000 DWARVEN_MINES_SACK 14000 "
                + "CRYSTAL_HOLLOWS_SACK 14000 PORTALIZER 4800 TRIO_CONTACTS_ADDON 6450 ABICASE_SUMSUNG_1 5000 ABICASE_REZAR 26000 ABICASE_BLUE_RED 17000 ABICASE_BLUE_BLUE 17000 "
                + "ABICASE_BLUE_GREEN 17000 ABICASE_BLUE_YELLOW 17000 ABICASE_BLUE_AQUA 17000 AUTOPET_RULES_2 21000 DYE_PURE_BLACK 250000 DYE_PURE_WHITE 250000 INFERNO_FUEL_BLOCK 56.25 "
                + "ENCHANTMENT_EXPERTISE_1 4000 ENCHANTMENT_COMPACT_1 4000 ENCHANTMENT_CULTIVATING_1 4000 ENCHANTMENT_ABSORB_1 4000 ENCHANTMENT_CHAMPION_1 4000 ENCHANTMENT_HECATOMB_1 6000 "
                + "ENCHANTMENT_TOXOPHILITE_1 4000 ACCESSORY_ENRICHMENT 5000").split(" ");
        for (int i = 0; i < all.length; i += 2) PRICES.put(all[i], Double.parseDouble(all[i + 1]));
    }

    private BitsShop() { }

    public static boolean is(String title) { return title.contains("Community Shop") || title.contains("Bits Shop"); }

    /** Quantos Bits a descrição do item pede; zero se ele não é vendido por Bits. */
    public static double cost(List<String> lore) {
        for (String line : lore) {
            Matcher m = COST.matcher(line.strip());
            if (m.matches()) return Digits.real(m.group(1).replace(",", ""));
        }
        return 0;
    }

    /** O preço que está na loja vale mais que o que o mod trouxe: ela muda. */
    public static void learn(String id, double bits) { if (id != null && bits > 0) PRICES.put(id, bits); }

    /** Do que mais rende por Bit para o que menos rende. O que não tem preço de venda fica fora. */
    public static List<Offer> best(ToDoubleFunction<String> sell) {
        List<Offer> all = new ArrayList<>();
        PRICES.forEach((id, bits) -> {
            double coins = sell.applyAsDouble(id);
            if (coins > 0) all.add(new Offer(id, bits, coins, coins / bits));
        });
        all.sort(Comparator.comparingDouble(o -> -o.each));
        return all;
    }
}
