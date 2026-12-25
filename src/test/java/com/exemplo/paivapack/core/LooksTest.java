package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LooksTest {
    @TempDir Path dir;

    private Path file() { return dir.resolve("paivapack/opcoes.json"); }

    private Config load() { return Config.load(file(), dir.resolve("compactchat.txt")); }

    @Test
    void colorsGoAndComeBack() {
        for (int rgb : new int[] {0, 0xFFFFFF, 0x7A6252, 0xC24A55, 0x4FA877, 0x9A66CF, 0x0000FF, 0xFF0000, 0x00FF00, 0x808080, 0x123456}) assertEquals(rgb, Hsb.of(rgb).rgb(), Integer.toHexString(rgb));
        for (MapLook.Part p : MapLook.Part.values()) assertEquals(p.normal, Hsb.of(p.normal).rgb());
    }

    @Test
    void theAdjustmentsSurviveARestart() {
        Config c = load();
        c.look("mapa").size = 1.5;
        c.look("mapa").show("Sala", false);
        c.map.color(MapLook.Part.BLOOD, 0x112233);
        c.map.names = MapLook.ALWAYS;
        c.sizes.put(Size.MENUS, 1.25);
        c.save();
        Config back = load();
        assertEquals(1.5, back.look("mapa").size);
        assertEquals(java.util.List.of("Sala"), back.look("mapa").hidden);
        assertEquals(0x112233, back.map.color(MapLook.Part.BLOOD));
        assertEquals(0x112233, back.map.color(DungeonGrid.BLOOD));
        assertEquals(MapLook.Part.PUZZLE.normal, back.map.color((byte) 66));
        assertEquals(MapLook.ALWAYS, back.map.names);
        assertEquals(1.25, back.size(Size.MENUS));
        assertEquals(1, back.size(Size.ALERTS));
    }

    @Test
    void theOldSizeOfAMovedPanelIsKept() {
        Config c = load();
        c.panels.put("pesca", new Place(0.5, 0.5, 1.4));
        c.save();
        Config back = load();
        assertEquals(1.4, back.look("pesca").size);
        assertEquals(1, back.panels.get("pesca").scale);
        assertEquals(0.5, back.panels.get("pesca").x);
    }

    @Test
    void nonsenseInTheFileIsPutRight() throws Exception {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "{\"looks\":{\"mapa\":{\"size\":99,\"opacity\":-4,\"align\":7,\"titleColor\":-900,\"hidden\":null},\"x\":null},\"map\":{\"zoom\":0,\"names\":9,\"colors\":null,\"doors\":1e9},\"sizes\":{\"MENUS\":50,\"NADA\":2}}");
        Config c = load();
        PanelLook look = c.look("mapa");
        assertEquals(PanelLook.MOST, look.size);
        assertEquals(0.2, look.opacity);
        assertEquals(PanelLook.AUTO, look.align);
        assertEquals(PanelLook.NORMAL, look.titleColor);
        assertTrue(look.hidden.isEmpty());
        assertEquals(1, c.map.zoom);
        assertEquals(MapLook.LEAPING, c.map.names);
        assertEquals(14, c.map.doors);
        assertEquals(Size.MOST, c.size(Size.MENUS));
    }

    @Test
    void aPanelWithoutAdjustmentsLeavesNothingInTheFile() {
        Config c = load();
        assertEquals(1, c.seen("pesca").size);
        assertTrue(c.looks.isEmpty());
    }
}
