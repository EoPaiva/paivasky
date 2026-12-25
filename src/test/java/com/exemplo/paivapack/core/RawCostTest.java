package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RawCostTest {
    private static String offers(String id, String... levels) {
        StringBuilder all = new StringBuilder("\"" + id + "\":{\"quick_status\":{\"sellPrice\":1,\"buyPrice\":999},\"buy_summary\":[");
        for (int i = 0; i < levels.length; i++) {
            String[] part = levels[i].split("@");
            all.append(i == 0 ? "" : ",").append("{\"amount\":").append(part[0]).append(",\"pricePerUnit\":").append(part[1]).append(",\"orders\":1}");
        }
        return all + "]}";
    }

    private static Prices market(String auctions, String... products) { return Prices.parse("{\"products\":{" + String.join(",", products) + "}}", auctions); }

    private static RawCost of(Prices prices, String... recipes) { return new RawCost(Recipes.read(List.of(recipes)), prices); }

    @Test void paysOfferByOffer() {
        Prices p = market("{}", offers("IRON", "10@2", "5@3", "100@10"));
        assertEquals(20 + 15 + 50, p.buy("IRON", 20));
        assertEquals(35, of(p, "SWORD\tC1\tIRON*15").of("SWORD").coins());
    }

    @Test void sharedMaterialIsBoughtOnce() { // a mesma oferta barata não pode ser contada duas vezes
        Prices p = market("{}", offers("IRON", "10@1", "100@5"));
        RawCost.Cost c = of(p, "PLATE\tC1\tIRON*10", "BLADE\tC1\tIRON*10", "SWORD\tC1\tPLATE*1,BLADE*1").of("SWORD");
        assertEquals(10 + 50, c.coins());
        assertEquals(List.of(new RawCost.Part("IRON", 20, 60)), c.parts());
    }

    @Test void craftsAPartOnlyWhenCheaper() {
        Prices p = market("{\"BLADE\":100,\"HANDLE\":500}", offers("IRON", "999@2"));
        String[] recipes = {"BLADE\tC1\tIRON*20", "HANDLE\tC1\tIRON*300", "SWORD\tC1\tBLADE*1,HANDLE*1"};
        assertEquals(40 + 500, of(p, recipes).of("SWORD").coins());
    }

    @Test void picksTheCheapestRecipeAndSplitsTheBatch() {
        Prices p = market("{}", offers("DIAMOND", "9999@10"), offers("BLOCK", "9999@80"));
        assertEquals(1422, Math.round(of(p, "ENCHANTED\tC1\tDIAMOND*160", "ENCHANTED\tC9\tBLOCK*160").of("ENCHANTED").coins()));
    }

    @Test void buysWholeBatches() { // 10 de uma receita que faz 9 são duas receitas
        Prices p = market("{}", offers("BLOCK", "99@9"));
        assertEquals(18, of(p, "LAPIS\tC9\tBLOCK*1", "DYE\tC1\tLAPIS*10").of("DYE").coins());
    }

    @Test void doesNotAskForMoreThanOneOrder() { // o Bazar aceita 71.680 de uma vez: melhor o item já comprimido
        Prices p = market("{}", offers("GOLD", "9999999@1"), offers("ENCHANTED_GOLD", "9999@170"));
        String[] recipes = {"ENCHANTED_GOLD\tC1\tGOLD*160", "SWORD\tC1\tENCHANTED_GOLD*500", "RING\tC1\tENCHANTED_GOLD*2"};
        assertEquals("ENCHANTED_GOLD", of(p, recipes).of("SWORD").parts().getFirst().id());
        assertEquals("GOLD", of(p, recipes).of("RING").parts().getFirst().id());
    }

    @Test void backAndForthRecipesEnd() {
        Prices p = market("{}", offers("INGOT", "1@1", "9999@50"), offers("BLOCK", "1@9", "9999@500"));
        assertTrue(of(p, "INGOT\tC9\tBLOCK*1", "BLOCK\tC1\tINGOT*9", "SWORD\tC1\tBLOCK*4").of("SWORD").coins() > 0);
    }

    @Test void shopAndForgeCount() {
        Prices p = market("{}", offers("IRON", "99@5"));
        RawCost.Cost c = of(p, "HILT\tN1\tCOIN*70", "SWORD\tF1\tHILT*1,IRON*2,COIN*100").of("SWORD");
        assertEquals(180, c.coins());
        assertTrue(c.forge());
        assertNull(of(p, "HILT\tN1\tCOIN*70").of("HILT"), "comprar na loja não é fabricar");
    }

    @Test void saysWhatHasNoPrice() {
        RawCost.Cost c = of(market("{}", offers("IRON", "99@5")), "SWORD\tC1\tSOUL*3,IRON*2").of("SWORD");
        assertEquals(10, c.coins());
        assertEquals(1, c.unknown());
        assertNull(of(market("{}"), "SWORD\tC1\tSOUL*3").of("SWORD"), "sem preço nenhum não há o que dizer");
    }

    @Test void everyRecipeOfTheGameEnds() {
        Prices p = market("{}", offers("DIAMOND", "99999@10"), offers("IRON_INGOT", "99999@3"));
        RawCost all = new RawCost(Recipes.all(), p);
        assertTrue(Recipes.all().size() > 3000);
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> Recipes.all().keySet().forEach(all::of));
        assertEquals(1600, all.of("ENCHANTED_DIAMOND").coins());
    }
}
