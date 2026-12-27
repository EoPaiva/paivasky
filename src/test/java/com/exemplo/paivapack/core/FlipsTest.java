package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Flips.Flip;
import com.exemplo.paivapack.core.Flips.Kind;
import com.exemplo.paivapack.core.Flips.Risk;
import com.exemplo.paivapack.core.Flips.Want;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FlipsTest {
    private static String product(String id, double bid, double ask, double soldWeek, double boughtWeek) {
        return "\"" + id + "\":{\"quick_status\":{\"sellPrice\":" + bid + ",\"buyPrice\":" + ask + ",\"sellMovingWeek\":" + soldWeek + ",\"buyMovingWeek\":" + boughtWeek + "},"
                + "\"sell_summary\":[{\"amount\":100,\"pricePerUnit\":" + bid + ",\"orders\":2},{\"amount\":50,\"pricePerUnit\":" + (bid - 1) + ",\"orders\":1}],"
                + "\"buy_summary\":[{\"amount\":10,\"pricePerUnit\":" + ask + ",\"orders\":1},{\"amount\":500,\"pricePerUnit\":" + (ask + 1) + ",\"orders\":3}]}";
    }

    private static Prices prices(String averages, String... products) { return Prices.parse("{\"products\":{" + String.join(",", products) + "}}", "{}", averages); }

    private static final Want HOUR = new Want(1e9, 1, 0.01, false);

    private static List<Flip> find(Kind kind, Prices prices, List<String> recipes, Want want) {
        Map<String, List<Recipes.Way>> ways = Recipes.read(recipes);
        return Flips.find(kind, prices, new RawCost(ways, want.fast() ? prices : prices.patient()), ways, id -> id.equals("COAL") ? 15 : 0, want);
    }

    @Test void readsTheBook() {
        Prices p = prices("{}", product("COAL", 10, 20, 16_800, 33_600));
        assertEquals(10, p.bid("COAL"));
        assertEquals(20, p.ask("COAL"));
        assertEquals(100, p.soldPerHour("COAL"));
        assertEquals(200, p.boughtPerHour("COAL"));
        assertEquals(2, p.crowd("COAL", false));
        assertEquals(1, p.crowd("COAL", true));
        assertEquals(100, p.ahead("COAL", false, 9.5));
        assertEquals(0, p.ahead("COAL", false, 10));
        assertEquals(10, p.ahead("COAL", true, 20.5));
        assertEquals(0, p.bid("NADA"));
    }

    @Test void anOrderFlipUsesBothWaitsAndTheTax() {
        Flip f = find(Kind.ORDER, prices("{}", product("COAL", 10, 20, 16_800, 33_600)), List.of(), HOUR).getFirst();
        assertEquals(10.1, f.buyAt());
        assertEquals(19.9, f.sellAt());
        assertEquals(19.9 * 0.99 - 10.1, f.each(), 1e-9);
        assertEquals(66, f.amount()); // 66 chegam em 0,66 h e saem em 0,33 h
        assertEquals(0.99, f.hours(), 1e-9);
        assertEquals(f.each() * 66 / 0.99, f.hourly(), 1e-6);
    }

    @Test void theMoneyLimitsTheRound() {
        Flip f = find(Kind.ORDER, prices("{}", product("COAL", 10, 20, 16_800, 33_600)), List.of(), new Want(101, 1, 0.01, false)).getFirst();
        assertEquals(10, f.amount());
        assertEquals(Flips.HANDS * 3, f.hours(), 1e-9); // 0,15 h
        assertTrue(find(Kind.ORDER, prices("{}", product("COAL", 10, 20, 16_800, 33_600)), List.of(), new Want(5, 1, 0.01, false)).isEmpty());
    }

    @Test void noProfitOrNoTradeIsNotAFlip() {
        assertTrue(find(Kind.ORDER, prices("{}", product("COAL", 10, 10.2, 16_800, 33_600)), List.of(), HOUR).isEmpty());
        assertTrue(find(Kind.ORDER, prices("{}", product("COAL", 10, 20, 0, 33_600)), List.of(), HOUR).isEmpty());
    }

    @Test void warnsAboutStrangePrices() {
        Prices p = prices("{\"COAL\":10}", product("COAL", 5, 20, 16_800, 100));
        Flip f = Flips.order("COAL", p, new Want(1e9, 100, 0.01, false));
        assertEquals(Set.of(Risk.INFLATED, Risk.SLOW, Risk.WIDE), f.risks());
        assertFalse(f.steady());
        assertEquals(Set.of(Risk.FALLING), Flips.order("COAL", prices("{\"COAL\":40}", product("COAL", 10, 20, 16_800, 33_600)), HOUR).risks());
    }

    @Test void craftsFromWhatTheBazaarSells() {
        Prices p = prices("{}", product("COAL", 1, 2, 1_680_000, 1_680_000), product("BLOCK", 10, 40, 168_000, 168_000));
        List<String> recipe = List.of("BLOCK\tC1\tCOAL*10");
        Flip slow = find(Kind.CRAFT, p, recipe, HOUR).getFirst();
        assertEquals(11, slow.cost(), 1e-9); // dez a 1,1
        assertEquals(39.9 * 0.99, slow.back(), 1e-9);
        assertEquals(500, slow.amount()); // cada um: dez carvões a 10.000 por hora mais uma venda a 1.000 por hora
        Flip fast = find(Kind.CRAFT, p, recipe, new Want(1e9, 1, 0.01, true)).getFirst();
        assertEquals(1000, fast.amount());
        assertTrue(fast.cost() > 29, "as peças do fim custam mais: " + fast.cost());
        Prices tight = prices("{}", product("COAL", 1, 2, 1_680_000, 1_680_000), product("BLOCK", 10, 30, 168_000, 168_000));
        Flip few = find(Kind.CRAFT, tight, recipe, new Want(1e9, 1, 0.01, true)).getFirst();
        assertTrue(few.amount() < 10 && few.profit() > 0, "só os primeiros compensam: " + few.amount());
        assertTrue(find(Kind.CRAFT, p, List.of("BLOCK\tF1\tCOAL*10"), HOUR).stream().allMatch(f -> f.kind() == Kind.CRAFT));
    }

    @Test void eachPartFitsInOneOrder() {
        Prices p = prices("{}", product("COAL", 1, 2, 1e12, 1e12), product("BLOCK", 200, 400, 1e12, 1e12));
        assertEquals(448, find(Kind.CRAFT, p, List.of("BLOCK\tC1\tCOAL*160"), HOUR).getFirst().amount()); // 71.680 de 160 em 160
    }

    @Test void joinsBooks() {
        Prices p = prices("{}", product("ENCHANTMENT_ULTIMATE_WISE_1", 100, 110, 16_800, 16_800), product("ENCHANTMENT_ULTIMATE_WISE_3", 500, 900, 1680, 1680),
                product("ENCHANTMENT_SHARPNESS_1", 1, 2, 16_800, 16_800), product("ENCHANTMENT_SHARPNESS_5", 500, 900, 1680, 1680));
        List<Flip> all = find(Kind.BOOK, p, List.of(), HOUR);
        assertEquals(1, all.size());
        assertEquals("ENCHANTMENT_ULTIMATE_WISE_3", all.getFirst().id());
        assertEquals(400.4, all.getFirst().cost(), 1e-9); // quatro a 100,1
        assertEquals(4, all.getFirst().parts().getFirst().amount());
    }

    @Test void npcBothWays() {
        Prices p = prices("{}", product("COAL", 10, 14, 16_800, 33_600), product("ICE", 1, 5, 16_800, 168_000));
        Flip order = find(Kind.NPC, p, List.of(), HOUR).getFirst();
        assertEquals(10.1, order.cost());
        assertEquals(15, order.back());
        Flip now = find(Kind.NPC, p, List.of(), new Want(1e9, 1, 0.01, true)).getFirst();
        assertEquals(10, now.amount()); // só os dez a 14; os de 15 já não rendem
        Flip shop = find(Kind.SHOP, p, List.of("ICE\tN1\tCOIN*2"), HOUR).getFirst();
        assertEquals(2, shop.cost());
        assertEquals(Flips.SHOP, shop.amount());
        assertTrue(find(Kind.SHOP, p, List.of("ICE\tN1\tCOAL*2"), HOUR).isEmpty());
    }

    private static Prices pets(double before, double after, double usual) {
        return Prices.parse("{\"products\":{" + product("FISH", 90, 100, 1000, 1000) + "}}", "{\"PET-TIGER-EPIC\":" + before + ",\"PET-TIGER-LEGENDARY\":" + after + "}",
                usual > 0 ? "{\"PET-TIGER-LEGENDARY\":" + usual + "}" : "{}");
    }

    private static final Kat.Step TIGER = Kat.step("TIGER\tEPIC\t5000\t36000\tFISH:10");

    @Test void katCountsThePetTheCoinsAndTheItems() {
        Flip f = Flips.kat(TIGER, pets(10_000, 50_001, 60_000), HOUR);
        assertEquals("PET-TIGER-LEGENDARY", f.id());
        assertEquals(10_000 + 5000 + 10 * 100, f.cost());
        assertEquals(50_000, f.sellAt());
        assertEquals(49_500, f.back(), 1e-9); // um por cento de taxa
        assertEquals(10.5, f.hours(), 1e-9);
        assertTrue(f.steady());
    }

    @Test void katDoesNotTrustOneAuctionAlone() {
        assertEquals(29_999, Flips.kat(TIGER, pets(10_000, 9_000_000, 30_000), HOUR).sellAt());
        assertNull(Flips.kat(TIGER, pets(10_000, 9_000_000, 0), HOUR));
        assertEquals(Set.of(Risk.FALLING), Flips.kat(TIGER, pets(10_000, 50_000, 90_000), HOUR).risks());
    }

    @Test void katNeedsEveryPriceAndTheMoney() {
        assertNull(Flips.kat(Kat.step("TIGER\tEPIC\t5000\t36000\tNADA:1"), pets(10_000, 50_000, 50_000), HOUR));
        assertNull(Flips.kat(TIGER, pets(10_000, 50_000, 50_000), new Want(15_999, 1, 0.01, false)));
        assertNotNull(Flips.kat(TIGER, pets(10_000, 50_000, 50_000), new Want(16_000, 1, 0.01, false)));
    }

    @Test void readsEveryKatUpgrade() {
        assertEquals(246, Kat.all().size());
        Kat.Step shark = Kat.all().stream().filter(s -> s.from().equals("PET-MEGALODON-COMMON")).findFirst().orElseThrow();
        assertEquals("PET-MEGALODON-UNCOMMON", shark.to());
        assertEquals(List.of(new Recipes.Part("NURSE_SHARK_TOOTH", 16)), shark.items());
        Kat.Step whale = Kat.all().stream().filter(s -> s.from().equals("PET-BLUE_WHALE-EPIC")).findFirst().orElseThrow();
        assertEquals("PET-BLUE_WHALE-LEGENDARY", whale.to());
        assertEquals(9_000_000, whale.coins());
        assertEquals(12 * 86_400, whale.seconds());
        assertEquals(List.of(new Recipes.Part("ENCHANTED_COOKED_FISH", 8)), whale.items());
        assertTrue(Kat.all().stream().anyMatch(s -> s.items().contains(new Recipes.Part("LOG:1", 512)) || s.items().stream().anyMatch(p -> p.id().equals("LOG:1"))));
    }
}
