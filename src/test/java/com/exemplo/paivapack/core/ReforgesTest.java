package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReforgesTest {
    private static Reforges.Reforge named(String kind, String name) {
        return Reforges.of(List.of("Damage: +1", kind)).stream().filter(r -> r.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void eachKindOfItemHasItsOwnList() {
        assertEquals(9, Reforges.of(List.of("LEGENDARY DUNGEON SWORD")).size());
        assertEquals(9, Reforges.of(List.of("a MYTHIC DUNGEON BOW a")).size());
        assertEquals(9, Reforges.of(List.of("EPIC CHESTPLATE")).size());
        assertEquals(9, Reforges.of(List.of("RARE CLOAK")).size());
        assertEquals(5, Reforges.of(List.of("RARE AXE")).size());
        assertEquals(5, Reforges.of(List.of("RARE DRILL")).size());
        assertEquals(4, Reforges.of(List.of("RARE HOE")).size());
        assertTrue(Reforges.of(List.of("RARE ACCESSORY")).isEmpty());
        assertTrue(Reforges.of(List.of("oi")).isEmpty());
        assertTrue(Reforges.of(List.of()).isEmpty());
    }

    @Test
    void numbersFollowTheRarity() {
        assertEquals("100 Int, 40 Str", named("LEGENDARY SWORD", "Heroic").text(Reforges.rarity(List.of("LEGENDARY SWORD")), 2));
        assertEquals("125 Int, 50 Str", named("LEGENDARY SWORD", "Heroic").text(Reforges.rarity(List.of("a MYTHIC SWORD a")), 2));
        assertEquals(5, Reforges.rarity(List.of("VERY SPECIAL SWORD")));
        assertEquals("-32 Int, 22 CD, 20 CC", named("EPIC SWORD", "Odd").text(3, 3));
    }

    @Test
    void knowsTheNamesTheGameWrites() {
        assertTrue(named("RARE SWORD", "Odd").is("odd_sword"));
        assertTrue(named("RARE BOW", "Rich").is("rich_bow"));
        assertTrue(named("RARE HOE", "Green Thumb").is("green_thumb"));
        assertTrue(named("RARE AXE", "Lumberjack's").is("lumberjack"));
        assertTrue(named("RARE AXE", "Double-Bit").is("double_bit"));
        assertFalse(named("RARE SWORD", "Fair").is("fairy"));
        assertFalse(named("RARE SWORD", "Heroic").is(""));
    }
}
