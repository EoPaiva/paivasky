package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PricesTest {
    private final Prices prices = Prices.parse(
            "{\"success\":true,\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1264.5}},"
            + "\"ENCHANTMENT_SHARPNESS_5\":{\"quick_status\":{\"sellPrice\":100}},\"DEAD\":{\"quick_status\":{\"sellPrice\":0}}}}",
            "{\"HYPERION\":9e8,\"DEAD\":5,\"PET-BEE-EPIC\":2000,\"ENCHANTED_BOOK-ANGLER-6\":70}");

    @Test void bazaarThenAuction() {
        assertEquals(1264.5, prices.of("ENCHANTED_DIAMOND"));
        assertEquals(9e8, prices.of("HYPERION"));
        assertEquals(5, prices.of("DEAD")); // ninguém comprando no Bazaar
        assertEquals(0, prices.of("NAO_EXISTE"));
        assertEquals(0, prices.of(null));
    }

    @Test void petsAndBooks() {
        assertEquals(2000, prices.of(Prices.key("PET", "{\"type\":\"BEE\",\"tier\":\"EPIC\",\"exp\":1}", Map.of())));
        assertEquals(100, prices.of(Prices.key("ENCHANTED_BOOK", "", Map.of("sharpness", 5))));
        assertEquals(70, prices.of(Prices.key("ENCHANTED_BOOK", "", Map.of("angler", 6))));
        assertNull(Prices.key("PET", "quebrado", Map.of()));
        assertNull(Prices.key("", "", Map.of()));
    }

    @Test void brokenAnswerThrows() { assertThrows(RuntimeException.class, () -> Prices.parse("<html>", "{}")); }

    @Test void readable() {
        assertEquals("950", Prices.format(950));
        assertEquals("12.3k", Prices.format(12_340));
        assertEquals("1M", Prices.format(999_999));
        assertEquals("2.5B", Prices.format(2.5e9));
    }
}
