package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.exemplo.paivapack.core.ItemLook.Dye;
import com.exemplo.paivapack.core.ItemLook.Frame;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemLookTest {
    private static final int RED = 0xFF0000;
    private static final int BLUE = 0x0000FF;
    private static final List<Frame> TWO = List.of(new Frame(RED, 0), new Frame(BLUE, 1));

    @Test
    void aColorGoesAndComesBack() {
        Dye dye = new Dye(TWO, true, 0, 2);
        assertEquals(RED, dye.at(0));
        assertEquals(BLUE, dye.at(2));
        assertEquals(RED, dye.at(4));
        assertEquals(dye.at(1), dye.at(3));
        assertEquals(dye.at(0.5), dye.at(3.5));
    }

    @Test
    void withoutComingBackItStartsAgain() {
        Dye dye = new Dye(TWO, false, 0, 2);
        assertEquals(RED, dye.at(0));
        assertEquals(RED, dye.at(2));
        assertEquals(dye.at(0.5), dye.at(2.5));
    }

    /** O mesmo começo que o do Skyblocker: com atraso, a peça chega à primeira cor só depois dele. */
    @Test
    void theDelayMovesThePieceBehind() {
        Dye first = new Dye(TWO, true, 0, 2);
        Dye late = new Dye(TWO, true, 0.5F, 2);
        for (double t = 0; t < 8; t += 0.25) assertEquals(first.at(t), late.at(t + 0.5));
        assertEquals(RED, late.at(0.5));
    }

    @Test
    void theMiddleFramesKeepTheirPlace() {
        Dye dye = new Dye(List.of(new Frame(RED, 0), new Frame(0x00FF00, 0.25F), new Frame(BLUE, 1)), false, 0, 4);
        assertEquals(0x00FF00, dye.at(1));
        Dye same = new Dye(List.of(new Frame(RED, 0), new Frame(BLUE, 0), new Frame(BLUE, 1)), false, 0, 4);
        assertEquals(BLUE, same.at(1)); // dois pontos no mesmo lugar não dividem por zero
    }

    @Test
    void aBrokenFileLosesOnlyWhatDoesNotWork() {
        ItemLook look = new Gson().fromJson("{\"model\":\"Nome Ruim\",\"armor\":\"diamond\",\"glint\":false,\"head\":\"../x\",\"live\":\"a b\",\"trimPattern\":\"minecraft:silence\","
                + "\"dye\":{\"keyframes\":[null],\"duration\":0},\"color\":-65536}", ItemLook.class).clean();
        assertNull(look.model);
        assertEquals("diamond", look.armor);
        assertFalse(look.glint);
        assertNull(look.head);
        assertNull(look.live);
        assertNull(look.trimPattern); // sem o material, o enfeite não existe
        assertNull(look.dye);
        assertEquals(0xFFFF0000, look.color);
    }

    @Test
    void whatIsSavedComesBackTheSame() {
        ItemLook look = new ItemLook();
        assertTrue(look.empty());
        look.dye = new Dye(TWO, true, 0.5F, 3);
        look.trimMaterial = "minecraft:gold";
        look.trimPattern = "minecraft:silence";
        look.live = "SENTINEL_WARDEN_RED";
        ItemLook back = new Gson().fromJson(new Gson().toJson(look), ItemLook.class).clean();
        assertEquals(look.dye, back.dye);
        assertEquals("minecraft:gold", back.trimMaterial);
        assertEquals(look.live, back.live);
        ItemLook copy = back.copy();
        copy.live = null;
        assertNotNull(back.live);
        assertFalse(copy.empty());
    }

    @Test
    void theListsAreWhole() {
        assertTrue(HeadList.still().size() > 3900);
        assertTrue(HeadList.still().stream().allMatch(h -> !h.name().isEmpty() && h.texture().matches("[0-9a-f]{30,64}")));
        assertTrue(HeadList.live().size() > 1800);
        for (var e : HeadList.live().entrySet()) {
            ItemLook look = new ItemLook();
            look.live = e.getKey();
            assertNotNull(look.clean().live, e.getKey()); // o nome precisa sobreviver a guardar e abrir
            assertNotNull(e.getValue().at(123456789L), e.getKey());
        }
        assertEquals(42, HeadList.dyes().values().stream().filter(c -> c.size() == 1).count());
        assertTrue(HeadList.dyes().values().stream().noneMatch(List::isEmpty));
        assertEquals("Sentinel Warden Red", HeadList.title("SENTINEL_WARDEN_RED"));
    }
}
