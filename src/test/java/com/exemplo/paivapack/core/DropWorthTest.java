package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** O leilão tem itens esquecidos com o código de um comum: uma cenoura já virou drop de 10 milhões no canal RNG. */
class DropWorthTest {
    private static final Prices PRICES = Prices.parse("{\"products\":{\"CARROT_ITEM\":{\"quick_status\":{\"sellPrice\":3,\"buyPrice\":4}},\"ENCHANTMENT_PROSECUTE_6\":{\"quick_status\":{\"sellPrice\":90000000,\"buyPrice\":95000000}}}}",
            "{\"CARROT\":9999999,\"POTATO\":9999999,\"BEACON\":6000000,\"GREATER_BACKPACK\":550000,\"WARDEN_HEART\":54000000,\"COISA_VELHA\":20000000,\"ESPADA_BOA\":30000000,\"PET-ROCK-COMMON\":80000000}",
            "{\"GREATER_BACKPACK\":500000,\"ESPADA_BOA\":8000000}");

    private static double worth(String name, int count, boolean rarest, String id) { return new DropText(name, count, "", rarest, 0).worth(PRICES, id); }

    @Test void aCarrotIsWorthACarrot() {
        DropText carrot = DropText.read("RARE DROP! Carrot (+86 Magic Find)", "", "Eu");
        assertEquals(3, carrot.worth(PRICES, "CARROT_ITEM"));
        assertEquals(30, worth("Carrot", 10, false, "CARROT_ITEM"));
        assertEquals(0, carrot.worth(PRICES, null), "sem a lista de itens, um anúncio sem venda não prova nada");
    }

    @Test void anotherItemsPriceIsNotUsed() {
        assertEquals(0, worth("Potato", 1, false, "POTATO_ITEM"));
        assertEquals(0, worth("Potato", 1, true, "POTATO_ITEM"), "nem se o jogo gritar");
        assertEquals(500_000, worth("Greater Backpack", 1, false, "RED_GREATER_BACKPACK"), "este vende: o nome só tem outro código na lista");
    }

    @Test void anAdNobodyBoughtIsNoPrice() {
        assertEquals(0, worth("Coisa Velha", 1, false, "COISA_VELHA"));
        assertEquals(8_000_000, worth("Espada Boa", 1, false, "ESPADA_BOA"), "vale o que se paga, não o que se pede");
        assertEquals(0, new DropText("Rock", 1, "COMMON", false, 0).worth(PRICES, null));
    }

    @Test void rareDropsKeepTheirPrice() {
        assertEquals(54_000_000, worth("Warden Heart", 1, false, "WARDEN_HEART"));
        assertEquals(20_000_000, worth("Coisa Velha", 1, true, "COISA_VELHA"));
        assertEquals(90_000_000, worth("Prosecute VI", 1, true, null));
        assertEquals(0, new DropText("Carrot", 1, "", false, 0).worth(null, "CARROT_ITEM"));
    }

    @Test void menusDoNotBorrowThePriceEither() {
        Map<String, String> ids = Map.of("Beacon", "BEACON_SKULL", "Greater Backpack", "RED_GREATER_BACKPACK");
        assertNull(PriceKey.named("Beacon", false, ids::get, PRICES));
        assertEquals("GREATER_BACKPACK", PriceKey.named("Greater Backpack", false, ids::get, PRICES));
    }

    @Test void aGuessedCodeNeedsAReason() {
        assertFalse(PriceKey.own("CARROT", "CARROT_ITEM", PRICES), "outro código, sem venda e fora do Bazar");
        assertTrue(PriceKey.own("CARROT", "CARROT", PRICES), "é o próprio");
        assertTrue(PriceKey.own("CARROT", null, PRICES), "sem a lista de itens não há como negar");
        assertTrue(PriceKey.own("CARROT_ITEM", "CARROT", PRICES), "está no Bazar");
        assertTrue(PriceKey.own("ESPADA_BOA", "OUTRA", PRICES), "alguém comprou nos últimos dias");
    }

    @Test void theChannelStartsOnAndRespectsWhoSaidNo() {
        assertTrue(new Config().rngPost);
        Config old = new Config();
        old.rngPost = false;
        old.fill();
        assertTrue(old.rngPost, "quem nunca respondeu passa ao novo padrão");
        old.rngPost = false;
        old.rngAsked = true;
        old.fill();
        assertFalse(old.rngPost, "o não continua não");
        Config seen = new Config();
        seen.rngNoted = true;
        seen.rngPost = false;
        seen.fill();
        assertFalse(seen.rngPost);
    }
}
