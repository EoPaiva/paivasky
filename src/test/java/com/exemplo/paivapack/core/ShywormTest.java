package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShywormTest {
    private static final String HID = "The Shyworm hid back into the ground.";
    private final Shyworm worm = new Shyworm();
    private final UUID id = new UUID(0, 1);

    @Test
    void theNextSideOfTheSquare() {
        worm.seen(id, 0, 58.65, 0, 0);
        assertEquals(List.of(), worm.sides(0), "parado, ninguém sabe para onde vai");
        worm.seen(id, 3, 58.65, 0, 500);
        // Anda para +x; o canto é em x = 7 e dali ele vira para +z
        assertEquals(List.of(new Shyworm.Side(6.5, 0, 7.5, 7, 60, -1)), worm.sides(600));
        worm.seen(id, 7, 58.65, 0, 1_000);
        worm.seen(id, 7, 58.65, 2, 1_500);
        assertEquals(List.of(new Shyworm.Side(0, 6.5, 7, 7.5, 60, -1)), worm.sides(1_500));
        assertEquals(List.of(), worm.sides(1_500 + Shyworm.MOVING + 1), "parou de aparecer");
    }

    @Test
    void restsEightSecondsAndLeavesByTheSameSide() {
        worm.heard(HID, 0, 0, 0);
        assertEquals(List.of(), worm.sides(0), "nenhum foi visto");
        worm.seen(id, 0, 41, 0, 0);
        worm.seen(id, 0, 41, 3, 500);
        worm.heard("Party > Ana: " + HID, 0, 0, 900);
        assertEquals(-1, worm.sides(900).getFirst().rest());
        worm.heard(HID, 0, 0, 1_000);
        assertEquals(List.of(new Shyworm.Side(-0.5, 0, 0.5, 7, 43, 8_000)), worm.sides(1_000));
        assertEquals(2_000, worm.sides(7_000).getFirst().rest());
        assertEquals(0, worm.sides(12_000).getFirst().rest());
        worm.seen(id, 0, 41, 0, 13_000); // reaparece no começo: ainda não andou
        assertEquals(0, worm.sides(13_000).getFirst().rest());
        worm.seen(id, 0, 41, 2, 13_500);
        assertEquals(-1, worm.sides(13_500).getFirst().rest());
    }

    @Test
    void aJumpIsNotASide() {
        worm.seen(id, 0, 58.65, 0, 0);
        worm.seen(id, 30, 58.65, 0, 500);
        assertEquals(List.of(), worm.sides(500));
        worm.seen(id, 32, 58.65, 0, 900);
        worm.seen(id, 32, 58.65, -2, 1_000); // virou para o lado errado
        assertEquals(List.of(), worm.sides(1_000));
    }

    @Test
    void whatIsBuriedIsNotTold() {
        worm.seen(id, 0, 1, 0, 0);
        worm.seen(id, 3, 1, 0, 500);
        assertEquals(List.of(), worm.sides(500));
        worm.heard(HID, 0, 0, 600);
        assertEquals(List.of(), worm.sides(600));
    }

    @Test
    void theOneYouCaughtIsGoneAndTheOtherStays() {
        UUID other = new UUID(0, 2);
        for (long t = 0; t < 2; t++) {
            worm.seen(id, t * 2, 58.65, 0, t * 100);
            worm.seen(other, 40 + t * 2, 58.65, 0, t * 100);
        }
        assertEquals(2, worm.sides(100).size());
        worm.caught(1, 1, 200);
        assertEquals(1, worm.sides(200).size());
        assertTrue(worm.sides(200).getFirst().minX() > 40);
        assertEquals(List.of(), worm.sides(100 + Shyworm.LOST + 1));
        worm.clear();
        assertEquals(List.of(), worm.sides(200));
    }

    @Test
    void aBuriedOneKeepsTheHeadAndTheCount() {
        worm.seen(id, 0, 58.65, 0, 0);
        assertEquals(null, worm.lifted(id, 58.65));
        assertEquals(null, worm.timer(id, 0));
        worm.seen(id, 0, 1, 0, 500);
        assertEquals(58.65, worm.lifted(id, 1));
        worm.heard(HID, 0, 0, 1_000);
        assertEquals("7.0s", worm.timer(id, 2_000).getKey());
        assertEquals("moving soon...", worm.timer(id, 1_000 + Shyworm.REST).getKey());
        assertEquals(0, worm.away(java.util.Set.of(id)).size());
        assertEquals(1, worm.away(java.util.Set.of()).size());
    }
}
