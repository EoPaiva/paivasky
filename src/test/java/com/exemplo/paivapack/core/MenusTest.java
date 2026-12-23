package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MenusTest {
    @Test void titles() {
        assertEquals(Menus.Kind.EQUIPMENT, Menus.kind("Stats & Equipment"));
        assertEquals(Menus.Kind.EQUIPMENT, Menus.kind("(1/2) Loadouts"));
        assertEquals(Menus.Kind.SETS, Menus.kind("(1/2) Equipment Sets"));
        assertEquals(Menus.Kind.PETS, Menus.kind("(1/3) Pets"));
        assertEquals(Menus.Kind.PETS, Menus.kind("Pets"));
        assertNull(Menus.kind("Mining Sack"));
        assertNull(Menus.kind("Pet Sitter Pets Shop"));
    }

    @Test void equipmentColumn() {
        Map<Integer, String> names = new HashMap<>(Map.of(1, "", 10, "Molten Necklace", 19, "Empty Cloak Slot",
                28, "Molten Belt", 37, "Molten Bracelet", 46, "", 11, "Helmet"));
        assertEquals(List.of(10, -1, 28, 37), Menus.equipmentSlots(names, 1));
        names.remove(37); // o menu ainda está carregando
        assertNull(Menus.equipmentSlots(names, 1));
    }

    @Test void petNames() {
        assertEquals("Scatha", Menus.petName("[Lvl 100] Scatha"));
        assertEquals("Golden Dragon", Menus.petName("⭐ [Lvl 200] Golden Dragon ✦"));
        assertNull(Menus.petName("Diamond Sword"));
    }

    @Test void petLevel() {
        assertEquals("81", Menus.petLevel("⭐ [Lvl 81] Scatha"));
        assertNull(Menus.petLevel("Scatha"));
    }

    @Test void petMessages() {
        assertEquals("Scatha", Menus.petSummoned("Autopet equipped your [Lvl 100] Scatha! VIEW RULE"));
        assertEquals("Rabbit", Menus.petSummoned("You summoned your Rabbit ✦!"));
        assertNull(Menus.petSummoned("Fulano: You summoned your Rabbit!"));
        assertTrue(Menus.petDespawned("You despawned your Golden Dragon!"));
        assertFalse(Menus.petDespawned("Fulano: You despawned your Bee!"));
    }

    @Test void profileId() {
        assertEquals("0a1b2c3d-1111-2222-3333-444455556666",
                Menus.profileId("Profile ID: 0a1b2c3d-1111-2222-3333-444455556666"));
        assertNull(Menus.profileId("Fulano: Profile ID: 0a1b2c3d-1111-2222-3333-444455556666"));
    }
}
