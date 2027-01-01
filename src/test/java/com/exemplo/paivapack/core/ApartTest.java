package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Apart.Box;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ApartTest {
    private static Box at(int x, int y, int w, int h) { return new Box(x, y, w, h, Apart.PLACED); }

    private static List<Box> of(Box... all) { return Apart.of(List.of(all), 1920, 1080, 4, 8); }

    @Test
    void nobodyMovesWhenNothingCrosses() {
        List<Box> all = List.of(at(5, 0, 200, 40), at(205, 0, 180, 130), at(5, 40, 200, 200));
        assertSame(all, Apart.of(all, 1920, 1080, 4, 8));
    }

    /** O print do jogador: o totem cresceu e entrou no painel da pesca. */
    @Test
    void theNeighborGivesWayAndItsColumnFollows() {
        List<Box> got = of(at(232, 0, 190, 130), at(5, 2, 236, 38), at(5, 50, 224, 218), at(234, 140, 190, 120), at(5, 280, 246, 60));
        assertEquals(at(5, 2, 236, 38), got.get(1), "o da borda fica");
        assertEquals(at(248, 0, 190, 130), got.get(0), "anda de lado, só o necessário");
        assertEquals(at(250, 140, 190, 120), got.get(3), "o de baixo vai junto");
        assertEquals(at(5, 50, 224, 218), got.get(2));
        assertEquals(at(5, 280, 246, 60), got.get(4));
    }

    @Test
    void aTallerOnePushesTheColumnDown() {
        List<Box> got = of(at(8, 60, 200, 40), at(5, 0, 200, 72), at(6, 104, 200, 50));
        assertEquals(at(5, 0, 200, 72), got.get(1));
        assertEquals(at(8, 76, 200, 40), got.get(0));
        assertEquals(at(6, 120, 200, 50), got.get(2));
    }

    @Test
    void nearTheBottomItGoesUp() {
        List<Box> got = of(at(1700, 900, 200, 60), at(1700, 950, 200, 130));
        assertEquals(at(1700, 950, 200, 130), got.get(1));
        assertEquals(at(1700, 884, 200, 60), got.get(0));
    }

    @Test
    void theAutomaticOneMovesBeforeTheOnePlacedAndTheLockedStays() {
        Box auto = new Box(5, 0, 200, 50, Apart.AUTO), locked = new Box(100, 30, 200, 50, Apart.LOCKED);
        List<Box> got = of(auto, at(5, 20, 200, 50), locked);
        assertEquals(locked, got.get(2));
        assertFalse(Apart.crossed(got));
        assertEquals(at(5, 20, 50, 50), of(new Box(5, 0, 200, 50, Apart.AUTO), at(5, 20, 50, 50)).get(1));
    }

    @Test
    void nothingIsCoveredWhileThereIsRoom() {
        Random r = new Random(3);
        for (int n = 0; n < 2000; n++) {
            List<Box> all = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                int w = 80 + r.nextInt(240), h = 20 + r.nextInt(180);
                all.add(new Box(r.nextInt(1920 - w), r.nextInt(1080 - h), w, h, r.nextInt(2)));
            }
            List<Box> got = Apart.of(all, 1920, 1080, 4, 8);
            assertFalse(Apart.crossed(got), all.toString());
            for (Box b : got) assertTrue(b.x() >= 0 && b.y() >= 0 && b.x() + b.w() <= 1920 && b.y() + b.h() <= 1080);
            assertEquals(got, Apart.of(all, 1920, 1080, 4, 8));
        }
    }

    /** O relógio de um painel muda de largura a cada segundo. */
    @Test
    void aSmallChangeDoesNotMakeTheNeighborShake() {
        int first = of(at(5, 0, 233, 40), at(230, 0, 190, 130)).get(1).x();
        for (int w = 230; w <= 236; w++) assertEquals(first, of(at(5, 0, w, 40), at(230, 0, 190, 130)).get(1).x(), "largura " + w);
    }

    @Test
    void aFullScreenDoesNotBreak() {
        List<Box> all = List.of(at(0, 0, 300, 200), at(0, 0, 300, 200), at(0, 0, 300, 200));
        assertEquals(3, Apart.of(all, 320, 220, 4, 8).size());
    }
}
