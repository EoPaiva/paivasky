package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class EstimateTest {
    /** Um item de mentira: cada dado do jogo pelo nome. */
    private record Fake(Map<String, Object> data) implements ItemTag.Source {
        static Fake of(Object... pairs) {
            Map<String, Object> all = new HashMap<>();
            for (int i = 0; i < pairs.length; i += 2) all.put((String) pairs[i], pairs[i + 1]);
            return new Fake(all);
        }

        @Override public String text(String name) { return data.get(name) instanceof String s ? s : ""; }

        @Override public int count(String name) { return data.get(name) instanceof Integer n ? n : 0; }

        @Override @SuppressWarnings("unchecked") public Map<String, Integer> levels(String name) { return (Map<String, Integer>) data.getOrDefault(name, Map.of()); }

        @Override @SuppressWarnings("unchecked") public List<String> list(String name) { return (List<String>) data.getOrDefault(name, List.of()); }

        @Override @SuppressWarnings("unchecked") public Map<String, String> gems() { return (Map<String, String>) data.getOrDefault("gems", Map.of()); }

        @Override public List<String> open() { return list("open"); }

        @Override public String inside(String group, String name) { return text(group + "." + name); }
    }

    private static Prices prices(String text) {
        return Prices.parse("{\"products\":{}}", "{" + java.util.Arrays.stream(text.split(" ")).map(p -> "\"" + p.substring(0, p.indexOf('=')) + "\":" + p.substring(p.indexOf('=') + 1)).collect(Collectors.joining(",")) + "}");
    }

    private static Estimate.Group group(Estimate e, String label) { return e.groups().stream().filter(g -> g.label().equals(label) || g.key().equals(label)).findFirst().orElseThrow(() -> new AssertionError(label + " em " + e)); }

    private static Map<String, Integer> used(Estimate.Group g) { return g.parts().stream().collect(Collectors.toMap(Estimate.Part::key, Estimate.Part::count)); }

    /** Os números da foto que o jogador mandou: 950 essências e 30 dentes no prestígio, 26 de 55 estrelas com 11.005 essências e 21 pérolas. */
    @Test void kuudraArmor() {
        Estimate e = Estimate.of(Fake.of("id", "BURNING_AURORA_BOOTS", "modifier", "necrotic", "rarity_upgrades", 1, "upgrade_level", 6, "hot_potato_count", 10,
                "enchantments", Map.of("ultimate_wisdom", 5, "sugar_rush", 3)), 5,
                prices("AURORA_BOOTS=299000 BURNING_AURORA_BOOTS=35000000 NECROMANCER_BROOCH=6000 RECOMBOBULATOR_3000=10100000 KUUDRA_TEETH=5200 ESSENCE_CRIMSON=1100 HEAVY_PEARL=350000 "
                        + "HOT_POTATO_BOOK=40800 ENCHANTMENT_ULTIMATE_WISDOM_5=2200000 ENCHANTMENT_SUGAR_RUSH_3=1300000"));
        assertEquals("AURORA_BOOTS", e.groups().getFirst().key());
        assertEquals(299_000, e.groups().getFirst().coins());
        assertEquals("Burning", group(e, "Prestígio").note());
        assertEquals(Map.of("ESSENCE_CRIMSON", 950, "KUUDRA_TEETH", 30, Estimate.COIN, 7_000_000), used(group(e, "Prestígio")));
        assertEquals("26/55", group(e, "Estrelas").note());
        assertEquals(Map.of("ESSENCE_CRIMSON", 11_005, "HEAVY_PEARL", 21, Estimate.COIN, 3_955_000), used(group(e, "Estrelas")));
        assertEquals("Necrotic", group(e, "Reforge").note());
        assertEquals(106_000, group(e, "Reforge").coins());
        assertEquals("10/10", group(e, "HOT_POTATO_BOOK").note());
        assertEquals(List.of("ultimate_wisdom", "sugar_rush"), e.groups().getLast().parts().stream().map(Estimate.Part::key).toList());
        double prestige = 950 * 1100 + 30 * 5200 + 7e6;
        double stars = 11_005 * 1100 + 21 * 350_000 + 3_955_000;
        assertEquals(299_000 + 106_000 + 10_100_000 + prestige + stars + 408_000 + 3_500_000, e.coins());
        assertEquals(0, e.unknown());
    }

    /** Sem a peça do primeiro tier à venda, vale o preço da própria peça: contar o prestígio de novo cobraria duas vezes. */
    @Test void tierWithoutTheFirstOne() {
        Estimate e = Estimate.of(Fake.of("id", "BURNING_AURORA_BOOTS", "upgrade_level", 2), 4, prices("BURNING_AURORA_BOOTS=35000000 ESSENCE_CRIMSON=1000"));
        assertEquals("BURNING_AURORA_BOOTS", e.groups().getFirst().key());
        assertEquals("2/10", group(e, "Estrelas").note());
        assertEquals(35_000_000 + 1_900_000, e.coins());
    }

    @Test void hyperion() {
        Estimate e = Estimate.of(Fake.of("id", "HYPERION", "upgrade_level", 7, "hot_potato_count", 15, "stats_book", 12_345, "power_ability_scroll", "SAPPHIRE_POWER_SCROLL",
                "ability_scroll", List.of("IMPLOSION_SCROLL", "WITHER_SHIELD_SCROLL", "SHADOW_WARP_SCROLL"), "gems", Map.of("SAPPHIRE_0", "PERFECT"), "open", List.of("SAPPHIRE_0"),
                "enchantments", Map.of("smite", 7, "ender_slayer", 6, "champion", 10)), 5,
                prices("HYPERION=496000000 ESSENCE_WITHER=1800 FIRST_MASTER_STAR=10 SECOND_MASTER_STAR=20 HOT_POTATO_BOOK=40000 FUMING_POTATO_BOOK=1300000 BOOK_OF_STATS=5500000 SAPPHIRE_POWER_SCROLL=1400000 "
                        + "IMPLOSION_SCROLL=175 WITHER_SHIELD_SCROLL=170 SHADOW_WARP_SCROLL=170 PERFECT_SAPPHIRE_GEM=9 FLAWLESS_SAPPHIRE_GEM=5 ENCHANTMENT_SMITE_6=600000 SEVERED_HAND=9800000 "
                        + "ENCHANTMENT_ENDER_SLAYER_6=200000 ENCHANTMENT_CHAMPION_1=4300000"));
        assertEquals("5/5", group(e, "Estrelas").note());
        assertEquals(Map.of("ESSENCE_WITHER", 3350, Estimate.COIN, 35_000), used(group(e, "Estrelas")), "como na foto");
        assertEquals(30, group(e, "Estrelas mestre").coins());
        assertEquals("5/5", group(e, "FUMING_POTATO_BOOK").note());
        assertEquals(5_500_000, group(e, "BOOK_OF_STATS").coins(), "o número guardado são as mortes");
        assertEquals(515, group(e, "Pergaminhos").coins());
        assertEquals("1/2", group(e, "Encaixes abertos").note());
        assertEquals(250_020, group(e, "Encaixes abertos").coins());
        // Smite VII é o livro VI mais a mão, e não dois livros VI
        assertEquals(List.of("SEVERED_HAND0", "champion10", "smite6", "ender_slayer6"), e.groups().getLast().parts().stream().map(p -> p.key() + p.level()).toList());
        assertEquals(9_800_000 + 4_300_000 + 600_000 + 200_000, e.groups().getLast().coins());
    }

    @Test void toolsAndLooks() {
        Estimate drill = Estimate.of(Fake.of("id", "DIVAN_DRILL", "drill_part_engine", "amber_polished_drill_engine", "divan_powder_coating", 1, "enchantments", Map.of("efficiency", 10)), 4,
                prices("DIVAN_DRILL=1000 AMBER_POLISHED_DRILL_ENGINE=100 DIVAN_POWDER_COATING=50 SIL_EX=3 ENCHANTMENT_EFFICIENCY_5=1"));
        assertEquals(1000 + 100 + 50 + 5 * 3 + 1, drill.coins());
        Estimate rod = Estimate.of(Fake.of("id", "HELLFIRE_ROD", "hook.part", "treasure_hook", "sinker.part", "chum_sinker"), 4, prices("HELLFIRE_ROD=10 TREASURE_HOOK=5 CHUM_SINKER=6"));
        assertEquals(21, rod.coins());
        Estimate axe = Estimate.of(Fake.of("id", "FIG_AXE", "booster_tiers", Map.of("sweep", 2)), 2, prices("FIG_AXE=1 SWEEP_BOOSTER=2 SWEEP_BOOSTER_UNCOMMON=4"));
        assertEquals(7, axe.coins());
        Estimate helmet = Estimate.of(Fake.of("id", "NECRON_HELMET", "skin", "NECRON_DIAMOND_KNIGHT", "dye_item", "DYE_FLAME", "runes", Map.of("MUSIC", 3), "dungeon_item", 1), 4,
                prices("NECRON_HELMET=1 NECRON_DIAMOND_KNIGHT=10 DYE_FLAME=100 RUNE-MUSIC-3=1000"));
        assertEquals(1111, helmet.coins());
        Estimate pet = Estimate.of(Fake.of("id", "PET", "petInfo", "{\"type\":\"BAL\",\"tier\":\"EPIC\",\"heldItem\":\"PET_ITEM_X\",\"skin\":\"BAL_INFERNO\"}"), 3, prices("PET-BAL-EPIC=1 PET_ITEM_X=2 PET_SKIN_BAL_INFERNO=4"));
        assertEquals(7, pet.coins());
    }

    @Test void nothingToSay() {
        Prices p = prices("HYPERION=1 ENCHANTMENT_SHARPNESS_7=5");
        assertNull(Estimate.of(Fake.of("id", "HYPERION"), 4, p), "um item limpo não abre o painel");
        assertNull(Estimate.of(Fake.of(), 0, p));
        assertNull(Estimate.of(Fake.of("id", "ENCHANTED_BOOK", "enchantments", Map.of("sharpness", 7)), 0, p));
        assertNull(Estimate.of(Fake.of("id", "PET", "petInfo", "quebrado"), 0, p));
        Estimate book = Estimate.of(Fake.of("id", "ENCHANTED_BOOK", "enchantments", Map.of("sharpness", 7, "smite", 5)), 0, prices("ENCHANTMENT_SHARPNESS_7=5 ENCHANTMENT_SMITE_5=2"));
        assertEquals(7, book.coins(), "um livro com vários encantamentos vale a soma deles");
        assertEquals(1, book.groups().size());
        Estimate e = Estimate.of(Fake.of("id", "HYPERION", "rarity_upgrades", 1), 4, p);
        assertEquals(1, e.unknown(), "o que não tem preço é dito, e não somado como de graça");
        assertEquals(1, e.coins());
    }

    /** Toda peça da tabela de prestígio tem as estrelas de todos os tiers, senão o total sairia menor sem ninguém notar. */
    @Test void everyTierHasStars() {
        for (String set : List.of("AURORA", "CRIMSON", "TERROR", "FERVOR", "HOLLOW")) for (String piece : List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")) {
            String id = set + "_" + piece;
            Estimate e = Estimate.of(Fake.of("id", "INFERNAL_" + id, "upgrade_level", 15), 5, prices(id + "=1 ESSENCE_CRIMSON=1"));
            assertEquals("55/55", group(e, "Estrelas").note(), id);
            assertTrue(used(group(e, "Prestígio")).get(Estimate.COIN) == 37_000_000, id);
        }
    }
}
