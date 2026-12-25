package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SightingsTest {
    private final Sightings<String> seen = new Sightings<>();

    private static Sightings.Mark at(double x, long time) { return new Sightings.Mark(x, 70, 0, 0, time); }

    @Test
    void showsOnlyWhatIsGoneForAWhile() {
        seen.see("zumbi", at(20, 1000));
        assertEquals(List.of(), seen.lost(1000 + Sightings.WAIT - 1));
        assertEquals(List.of(at(20, 1000)), seen.lost(1000 + Sightings.WAIT));
        assertEquals(List.of(), seen.lost(1001 + Sightings.KEEP));
    }

    @Test
    void seeingAgainMovesTheMark() {
        seen.see("zumbi", at(20, 1000));
        seen.see("zumbi", at(25, 3000));
        assertEquals(List.of(), seen.lost(3100));
        assertEquals(List.of(at(25, 3000)), seen.lost(4000));
    }

    @Test
    void goesAwayWhenReachedDeadOrOld() {
        seen.see("perto", at(1, 1000));
        seen.see("longe", at(20, 1000));
        seen.clean(1100, 0, 70, 0);
        assertEquals(2, seen.lost(2000).size()); // ainda à vista: chegar perto não apaga
        seen.clean(2000, 0, 70, 0);
        assertEquals(List.of(at(20, 1000)), seen.lost(2000));
        seen.forget("longe");
        assertEquals(List.of(), seen.lost(2000));
        seen.see("velho", at(20, 1000));
        seen.clean(1001 + Sightings.KEEP, 0, 70, 0);
        assertEquals(false, seen.keys().iterator().hasNext());
    }

    @Test
    void fades() {
        assertEquals(1, at(0, 1000).left(1000));
        assertEquals(0.5F, at(0, 1000).left(1000 + Sightings.KEEP / 2));
        assertEquals(0, at(0, 1000).left(99999));
    }
}
