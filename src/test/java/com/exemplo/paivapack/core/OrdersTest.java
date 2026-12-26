package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Orders.Want;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrdersTest {
    @Test
    void theSameItemOfTwoVisitorsIsOneLine() {
        Map<String, Map<String, Integer>> visitors = new LinkedHashMap<>();
        visitors.put("Librarian", Map.of("Enchanted Potato", 12));
        Map<String, Integer> jack = new LinkedHashMap<>();
        jack.put("Enchanted Potato", 30);
        jack.put("Enchanted Sugar", 5);
        visitors.put("Jack", jack);
        List<Want> all = Orders.of(visitors);
        assertEquals(List.of(new Want("Enchanted Potato", 42, Map.of("Librarian", 12, "Jack", 30)), new Want("Enchanted Sugar", 5, Map.of("Jack", 5))), all);
        assertEquals(List.of("Librarian", "Jack"), List.copyOf(all.getFirst().by().keySet()));
        assertEquals(32, all.getFirst().left(10));
        assertEquals(0, all.getFirst().left(50));
        assertTrue(Orders.of(Map.of()).isEmpty());
    }

    @Test
    void theSearchGetsAPlainName() {
        assertEquals("bz Enchanted Potato", Orders.buy("Enchanted Potato", false));
        assertEquals("ahs Fine Flour", Orders.buy("☘ Fine Flour", true));
    }

    @Test
    void theListStaysInTheBazaarOnly() {
        for (String title : List.of("Bazaar ➜ Farming", "Farming ➜ Enchanted Potato", "Enchanted Potato ➜ Instant Buy", "How many do you want?", "Confirm Instant Buy")) assertTrue(Orders.shop(title), title);
        for (String title : List.of("SkyMart", "Large Chest", "Auction House", "Composter")) assertFalse(Orders.shop(title), title);
    }
}
