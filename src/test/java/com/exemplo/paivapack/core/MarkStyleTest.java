package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.google.gson.Gson;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkStyleTest {
    @Test void everyKindStartsPlainAndNamed() {
        for (Kind k : Kind.values()) {
            assertTrue(k.normal.plain(k), k.name());
            assertTrue(k.normal.copy().plain(k), k.name());
            assertFalse(k.label().isBlank());
        }
    }

    @Test void aBrokenFileFallsBack() {
        MarkStyle m = new Gson().fromJson("{\"shape\":\"BOLHA\",\"width\":900,\"fill\":-3,\"color\":99999999,\"line\":0}", MarkStyle.class).fix(Kind.SECRET);
        assertEquals(Shape.CORNERS, m.shape);
        assertEquals(4, m.width);
        assertEquals(0, m.fill);
        assertEquals(0, m.line);
        assertEquals(0x123456, m.color(0x123456));
        assertEquals(Shape.LINE, new Gson().fromJson("{\"shape\":\"BODY\"}", MarkStyle.class).fix(Kind.ROUTE).shape);
        assertEquals(Shape.CORNERS, new Gson().fromJson("{\"shape\":\"BODY\"}", MarkStyle.class).fix(Kind.KEY).shape);
    }

    @Test void oneLookForAllKeepsColorsAndLines() {
        MarkStyle red = Kind.SECRET.normal.copy();
        red.color = 0xFF0000;
        red.width = 2;
        red.shape = Shape.EDGES;
        MarkStyle route = Kind.ROUTE.normal.copy();
        route.take(red);
        assertEquals(Shape.LINE, route.shape);
        assertEquals(2, route.width);
        assertEquals(-1, route.color);
        MarkStyle star = Kind.STAR.normal.copy();
        star.take(red);
        assertEquals(Shape.EDGES, star.shape);
    }

    @Test void beadsKeepTheirDistanceAroundCorners() {
        List<double[]> at = Beads.along(List.of(new double[] {0, 0, 0}, new double[] {3, 0, 0}, new double[] {3, 0, 0}, new double[] {3, 0, 4}), 1, 2, 10);
        assertEquals(4, at.size());
        assertArrayEquals(new double[] {1, 0, 0}, at.get(0), 1e-9);
        assertArrayEquals(new double[] {3, 0, 0}, at.get(1), 1e-9);
        assertArrayEquals(new double[] {3, 0, 4}, at.get(3), 1e-9);
        assertEquals(2, Beads.along(List.of(new double[] {0, 0, 0}, new double[] {100, 0, 0}), 0, 1, 2).size());
        assertTrue(Beads.along(List.of(), 0, 1, 5).isEmpty());
    }

    @Test void namesDoNotCoverEachOther() {
        Spread s = new Spread();
        assertEquals(100, s.place(10, 100, 50, 20));
        assertEquals(79, s.place(30, 105, 50, 20));
        assertEquals(100, s.place(200, 100, 50, 20));
        for (int i = 0; i < 4; i++) s.place(10, 100, 50, 20);
        assertTrue(Float.isNaN(s.place(10, 100, 50, 20)), "longe demais do lugar, melhor não mostrar");
    }

    @Test
    void whatYouLookForStaysStrongBehindWalls() {
        for (Kind k : new Kind[] {Kind.SECRET, Kind.NOW, Kind.KEY, Kind.ROUTE, Kind.OPEN_DOOR, Kind.WITHER_DOOR, Kind.BLOOD_DOOR}) assertEquals(0.85, k.normal.behind, k.name());
        assertEquals(0.6, Kind.OTHER_SECRET.normal.behind);
    }
}
