package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Enchants.Grade;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EnchantsTest {
    private static final Prices NONE = Prices.parse("{\"products\":{\"ENCHANTMENT_TURBO_WHEAT_5\":{\"quick_status\":{\"sellPrice\":1}},\"ENCHANTMENT_NOVO_4\":{\"quick_status\":{\"sellPrice\":1}}}}", "{}");

    private static Grade grade(String id, int level) { return Enchants.grade(id, level, NONE); }

    @Test void gradesByLevel() {
        assertEquals(Grade.MAX, grade("sharpness", 7));
        assertEquals(Grade.NEAR, grade("sharpness", 6));
        assertEquals(Grade.LOW, grade("sharpness", 5));
        assertEquals(Grade.MAX, grade("ultimate_soul_eater", 5));
        assertEquals(Grade.MAX, grade("aqua_affinity", 1));
        assertEquals(Grade.MAX, grade("PROSECUTE", 6));
    }

    @Test void theBazaarIsNotTheTop() { assertEquals(Grade.LOW, grade("turbo_wheat", 5)); }

    @Test void newOnesUseTheBazaar() {
        assertEquals(Grade.NEAR, grade("novo", 3));
        assertEquals(Grade.LOW, grade("desconhecido", 9));
    }

    @Test void listsWhatCanGoUpCheapestFirst() {
        Prices p = Prices.parse("{\"products\":{\"ENCHANTMENT_SHARPNESS_7\":{\"quick_status\":{\"sellPrice\":1,\"buyPrice\":900}},\"ENCHANTMENT_CRITICAL_7\":{\"quick_status\":{\"sellPrice\":1,\"buyPrice\":50}}}}", "{}");
        List<Enchants.Step> up = Enchants.raise(Map.of("sharpness", 5, "critical", 6, "looting", 5, "expertise", 3, "first_strike", 5), p);
        assertEquals(List.of("critical", "sharpness"), up.stream().map(Enchants.Step::id).limit(2).toList());
        assertEquals(new Enchants.Step("sharpness", 5, 7, 900), up.get(1));
        assertTrue(up.stream().noneMatch(s -> s.id().equals("expertise")), "esse sobe sozinho, usando");
    }

    @Test void missingComesWithTopLevelAndPrice() {
        Prices p = Prices.parse("{\"products\":{\"ENCHANTMENT_CRITICAL_7\":{\"quick_status\":{\"sellPrice\":1,\"buyPrice\":50}}}}", "{}");
        List<Enchants.Step> left = Enchants.lacking("SWORD", Map.of("sharpness", 7, "thunderlord", 5), p);
        assertEquals(new Enchants.Step("critical", 0, 7, 50), left.getFirst());
        assertTrue(left.stream().noneMatch(s -> s.id().equals("thunderbolt") || s.id().equals("sharpness")));
    }
}
