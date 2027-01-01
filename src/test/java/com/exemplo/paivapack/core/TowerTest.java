package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

class TowerTest {
    /** Além do que o jogo desenha, o feixe vem para perto sem sair da direção do lugar. */
    @Test void farPlacesStayInSightAndInTheSameDirection() {
        double[] at = Tower.pull(10, 70, 10, 1010, 170, 10, 100);
        assertArrayEquals(new double[] {110, 80, 10}, at, 1e-9);
        assertArrayEquals(new double[] {40, 60, 50}, Tower.pull(10, 70, 10, 40, 60, 50, 100), 1e-9, "dentro do alcance, fica no lugar");
        assertArrayEquals(new double[] {10, 200, 10}, Tower.pull(10, 70, 10, 10, 200, 10, 100), 1e-9, "em cima do jogador");
    }

    @Test void itNeverGetsTooThinNorBlocksTheView() {
        assertEquals(Tower.half(5, 1), Tower.half(20, 1), 1e-9);
        assertTrue(Tower.half(300, 1) > 4 * Tower.half(20, 1), "de longe ele engrossa");
        assertEquals(2 * Tower.half(50, 1), Tower.half(50, 2), 1e-9);
        assertEquals(0, Tower.near(1));
        assertEquals(1, Tower.near(12));
        assertTrue(Tower.near(4) > 0 && Tower.near(4) < 1);
    }

    private static double[] parts(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, most = Math.max(r, Math.max(g, b)), least = Math.min(r, Math.min(g, b));
        return new double[] {most == 0 ? 0 : (most - least) / (double) most, most / 255.0};
    }

    @Test void pastelsBecomeStrongAndKeepTheirHue() {
        for (int soft : new int[] {0xC9B8FF, 0x9BE8BF, 0xFFD58A, 0xFF8A8A, 0x5FD0E6, 0xFF9ECF, 0x7C9CFF}) {
            int strong = Vivid.of(soft);
            assertTrue(parts(strong)[0] >= 0.5 && parts(strong)[0] >= parts(soft)[0], Integer.toHexString(soft) + " -> " + Integer.toHexString(strong));
            assertEquals(1, parts(strong)[1], 0.01);
            assertTrue(Vivid.light(strong) >= 0.2, Integer.toHexString(strong) + " ficou escura demais");
            assertEquals(Vivid.hue(soft), Vivid.hue(strong), 0.02);
        }
        for (int plain : new int[] {0xFFFFFF, 0xB4B4B4, 0x000000}) assertEquals(plain, Vivid.of(plain), "sem cor, continua sem cor");
    }

    @Test void whatThePlayerPickedIsNeverTouched() {
        MarkStyle m = Kind.WAYPOINT.normal.copy();
        assertEquals(Vivid.of(0xC9B8FF), m.color(0xC9B8FF));
        m.color = 0xC9B8FF;
        assertEquals(0xC9B8FF, m.color(0x123456));
        m.color = -1;
        m.strong = false;
        assertEquals(0xC9B8FF, m.color(0xC9B8FF));
    }

    /** Quem já tinha mexido em uma marca também recebe o feixe e a cor forte, sem perder o que escolheu. */
    @Test void oldFilesGetTheNewLook() {
        MarkStyle old = new Gson().fromJson("{\"shape\":\"CORNERS\",\"width\":2,\"fill\":0.05}", MarkStyle.class).fix(Kind.MINE_PLACE);
        assertTrue(old.tower && old.strong);
        assertEquals(2, old.width);
        assertEquals(0.05, old.fill);
        assertFalse(new Gson().fromJson("{\"shape\":\"CORNERS\"}", MarkStyle.class).fix(Kind.SECRET).tower);
        MarkStyle off = Kind.WAYPOINT.normal.copy();
        off.tower = off.strong = false;
        MarkStyle back = new Gson().fromJson(new Gson().toJson(off), MarkStyle.class).fix(Kind.WAYPOINT);
        assertFalse(back.tower || back.strong);
        MarkStyle broken = new Gson().fromJson("{\"shape\":\"TEXT\",\"towerWidth\":99,\"towerLine\":-4}", MarkStyle.class).fix(Kind.WAYPOINT);
        assertEquals(4, broken.towerWidth);
        assertEquals(0, broken.towerLine);
    }

    @Test void beamsStartWhereYouTravelAndNotInsideDungeonRooms() {
        for (Kind k : new Kind[] {Kind.WAYPOINT, Kind.MINE_PLACE, Kind.CORPSE, Kind.DIANA, Kind.FINDS, Kind.RACE, Kind.KUUDRA, Kind.RIFT, Kind.FARM}) assertTrue(k.tall() && k.normal.tower, k.name());
        for (Kind k : new Kind[] {Kind.SECRET, Kind.OTHER_SECRET, Kind.CLICK, Kind.BOOM, Kind.NOTE}) assertTrue(k.tall() && !k.normal.tower, k.name());
        for (Kind k : new Kind[] {Kind.STAR, Kind.ROUTE, Kind.NOW, Kind.ALERT, Kind.BLOCK, Kind.CRITTER}) assertFalse(k.tall() || k.normal.tower, k.name());
        // Quem mudou "Fora da dungeon" não pode ligar ou apagar o feixe das outras sem querer
        for (Kind k : Kind.values()) if (k.tall() && k.parent() != null) assertEquals(k.parent().normal.tower, k.normal.tower, k.name());
    }

    @Test void useOnAllDoesNotSpreadBeams() {
        MarkStyle secret = Kind.SECRET.normal.copy();
        secret.take(Kind.MINE_PLACE.normal);
        assertFalse(secret.tower);
        assertTrue(Kind.MINE_PLACE.normal.copy().tower);
    }
}
