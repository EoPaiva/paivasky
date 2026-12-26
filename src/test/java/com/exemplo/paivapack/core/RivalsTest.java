package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RivalsTest {
    private static final Prices PRICES = Prices.parse("{\"products\":{}}", "{\"HYPERION\":500000000,\"RECOMBOBULATOR_3000\":10000000,\"HOT_POTATO_BOOK\":100000,\"IMPLOSION_SCROLL\":200000000,\"FINE_SAPPHIRE_GEM\":50000}");

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    private static String ask(long coins, String who, String name, String flat, String enchants) {
        return "{\"startingBid\":" + coins + ",\"tag\":\"HYPERION\",\"itemName\":\"" + name + "\",\"auctioneerId\":\"" + who + "\",\"enchantments\":[" + enchants + "],\"reforge\":\"Heroic\",\"tier\":\"MYTHIC\",\"bin\":true,\"flatNbt\":{" + flat + "}}";
    }

    private static final String RECOMB = "\"rarity_upgrades\":\"1\",\"hpc\":\"10\"";

    @Test
    void readsWhatWasPutOnEachOne() {
        Rivals.Ask a = Rivals.read("[" + ask(700, "x", "Heroic Hyperion", RECOMB + ",\"upgrade_level\":\"5\",\"ability_scroll\":\"IMPLOSION_SCROLL WITHER_SHIELD_SCROLL\",\"SAPPHIRE_0\":\"FINE\",\"unlocked_slots\":\"COMBAT_0,SAPPHIRE_0\",\"RUNE_BITE\":\"3\"", "{\"type\":\"sharpness\",\"level\":6}") + "]").getFirst();
        ItemTag.Source s = a.item();
        assertEquals("HYPERION", s.text("id"));
        assertEquals("heroic", s.text("modifier"));
        assertEquals(1, s.count("rarity_upgrades"));
        assertEquals(10, s.count("hot_potato_count"));
        assertEquals(5, s.count("upgrade_level"));
        assertEquals(Map.of("sharpness", 6), s.levels("enchantments"));
        assertEquals(Map.of("BITE", 3), s.levels("runes"));
        assertEquals(List.of("IMPLOSION_SCROLL", "WITHER_SHIELD_SCROLL"), s.list("ability_scroll"));
        assertEquals("FINE", s.gems().get("SAPPHIRE_0"));
        assertEquals(List.of("COMBAT_0", "SAPPHIRE_0"), s.open());
        assertEquals(5, a.rarity());
    }

    @Test
    void theCheapestAsGoodAsMine() {
        List<Rivals.Ask> all = Rivals.read("[" + ask(900_000_000, "a", "Hyperion", RECOMB + ",\"ability_scroll\":\"IMPLOSION_SCROLL\"", "") + "," + ask(505_000_000, "b", "Hyperion", "", "")
                + "," + ask(530_000_000, "c", "Hyperion", RECOMB, "") + "," + ask(515_000_000, "eu", "Hyperion", RECOMB, "") + "]");
        ItemTag.Source mine = all.stream().filter(a -> a.coins() == 530e6).findFirst().orElseThrow().item();
        ItemTag.Source rich = all.stream().filter(a -> a.coins() == 900e6).findFirst().orElseThrow().item();
        assertEquals(530e6, Rivals.best(mine, 5, 0, "eu", all, PRICES), "nem o limpo, nem o meu próprio anúncio");
        assertEquals(900e6, Rivals.best(rich, 5, 0, "", all, PRICES));
        assertEquals(0, Rivals.best(rich, 5, 0, "", all.stream().filter(a -> a.coins() < 900e6).toList(), PRICES), "só há piores");
    }

    @Test
    void aPetOnlyAgainstItsLevelOrMore() {
        List<Rivals.Ask> all = Rivals.read("[" + ask(250, "a", "[Lvl 1] Ender Dragon", "", "") + "," + ask(300, "b", "§7[Lvl 100] §6Ender Dragon ✦", "", "") + "]");
        assertEquals(300, Rivals.best(all.getFirst().item(), 4, 80, "", all, PRICES));
        assertEquals(250, Rivals.best(all.getFirst().item(), 4, 1, "", all, PRICES));
        assertEquals(0, Rivals.best(all.getFirst().item(), 4, 150, "", all, PRICES));
        assertEquals(100, Rivals.level("§7[Lvl 100] §6Ender Dragon"));
        assertEquals(0, Rivals.level("Hyperion"));
    }

    @Test
    void asksOnlyForWhatIsAlike() {
        ItemTag.Source star = Rivals.read("[" + ask(1, "a", "Hyperion", RECOMB + ",\"upgrade_level\":\"5\"", "") + "]").getFirst().item();
        ItemTag.Source clean = Rivals.read("[" + ask(1, "a", "Hyperion", "", "") + "]").getFirst().item();
        String api = "https://sky.coflnet.com/api/auctions/tag/";
        assertEquals(api + "HYPERION/active/bin?Recombobulated=true&Stars=5-10&page=0", Rivals.url("HYPERION", star, 0, 0));
        assertEquals(api + "HYPERION/active/bin?page=2", Rivals.url("HYPERION", clean, 0, 2));
        assertEquals(api + "PET_ENDER_DRAGON/active/bin?Rarity=LEGENDARY&PetLevel=80-200&page=0", Rivals.url("PET-ENDER_DRAGON-LEGENDARY", clean, 80, 0));
    }

    @Test
    void whatGoesOnTheSign() {
        assertEquals(499, new Rivals.Quote(500, 505, 0, 0, 0, false).fill(), "limpo: 1 a menos que o menor");
        assertEquals(699, new Rivals.Quote(500, 800, 0, 700, 0, false).fill(), "com melhorias: 1 a menos que o parecido");
        assertEquals(800, new Rivals.Quote(500, 800, 0, 0, 0, false).fill(), "ninguém parecido: o valor estimado");
        assertEquals(0, new Rivals.Quote(500, 800, 0, 0, 0, true).fill(), "a resposta ainda não chegou");
        assertEquals(0, new Rivals.Quote(500, 0, 0, 0, 100, false).fill(), "pet alto sem nenhum igual: nunca o preço do nível 1");
        assertEquals(0, new Rivals.Quote(500, 800, 0, 0, 100, false).fill(), "nem somando o que o pet segura");
        assertEquals(299, new Rivals.Quote(200, 0, 0, 300, 100, false).fill());
        assertEquals(499, new Rivals.Quote(500, 0, 0, 0, 1, false).fill());
        assertEquals(0, new Rivals.Quote(0, 0, 0, 0, 0, false).fill());
    }
}
