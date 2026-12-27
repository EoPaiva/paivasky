package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OldLooksTest {
    private static Catalog.Entry listed(String id, String material, String skin) {
        return new Catalog.Entry(id, id, material, 0, skin, -1, false, "", "", 0, 0, "hypixel_skyblock:item/x", "", false, "", "");
    }

    @Test
    void anItemSentAsPaperGetsItsOldLookBack() {
        assertEquals("iron_sword", OldLooks.of("HYPERION", listed("HYPERION", "PAPER", "")).item());
        assertEquals("feather", OldLooks.of("KISMET_FEATHER", null).item());
        OldLooks.Look head = OldLooks.of("DAY_CRYSTAL", listed("DAY_CRYSTAL", "PAPER", ""));
        assertEquals("player_head", head.item());
        assertFalse(head.head().isEmpty());
    }

    @Test
    void anItemThatNeverHadAnotherLookKeepsTheServersOne() {
        assertNull(OldLooks.of("DIAMOND_FLESH", listed("DIAMOND_FLESH", "PAPER", "")), "virar papel é pior do que o desenho do servidor");
        assertNull(OldLooks.of("ITEM_QUE_NAO_EXISTE", null));
    }

    @Test
    void theOfficialListFillsWhatTheTableDoesNotHave() {
        assertEquals(new OldLooks.Look("", ""), OldLooks.of("ESPADA_NOVA", listed("ESPADA_NOVA", "IRON_SWORD", "")), "vale o material da lista");
        assertEquals(new OldLooks.Look("player_head", "abc"), OldLooks.of("CABECA_NOVA", listed("CABECA_NOVA", "SKULL_ITEM", "abc")));
    }

    @Test
    void someItemsChangeWithUse() {
        assertEquals("golden_shovel", OldLooks.form("CARNIVAL_SHOVEL", "item/carnival/carnival_shovel_gold", -1, "", false));
        assertEquals("golden_sword", OldLooks.form("HEARTFIRE_DAGGER", "item/x", 1, "", false));
        assertEquals("", OldLooks.form("HEARTFIRE_DAGGER", "item/x", 0, "", false));
        assertEquals("diamond_sword", OldLooks.form("STARRED_HEARTMAW_DAGGER", "item/x", 3, "", false));
        assertEquals("golden_sword", OldLooks.form("ATOMSPLIT_KATANA", "item/x", -1, "", true));
        assertEquals("", OldLooks.form("ATOMSPLIT_KATANA", "item/x", -1, "", false));
        assertEquals("brown_mushroom", OldLooks.form("FUNGI_CUTTER_2", "item/x", -1, "BROWN", false));
        assertEquals("", OldLooks.form("HYPERION", "item/x", 1, "RED", true));
    }

    @Test
    void onlyTextAndPanelsOfTheGameGoBack() {
        assertTrue(OldLooks.covers("shaders/core/text.vsh"));
        assertTrue(OldLooks.covers("textures/gui/sprites/tooltip/frame.png"));
        assertFalse(OldLooks.covers("shaders/core/item.fsh"), "o desenho dos itens do pacote precisa dele");
        assertFalse(OldLooks.covers("font/default.json"), "os símbolos do SkyBlock vivem na fonte do pacote");
    }

    @Test
    void aHeadWithoutAFaceInTheTableTakesTheOneOfTheList() {
        assertEquals("abc", OldLooks.of("CORAL_NPC", listed("CORAL_NPC", "SKULL_ITEM", "abc")).head());
        assertNull(OldLooks.of("CORAL_NPC", null));
    }
}
