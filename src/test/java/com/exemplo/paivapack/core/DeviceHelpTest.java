package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DeviceHelpTest {
    @Test
    void aimsWhereOneShotCoversTwo() {
        // 0 1 2 / 3 4 5 / 6 7 8: o par mais perto do que foi atirado agora
        assertEquals(List.of(3, 4), NextTarget.after(0, Set.of()));
        assertEquals(List.of(1, 2), NextTarget.after(0, Set.of(3)));
        assertEquals(List.of(4, 5), NextTarget.after(8, Set.of(0, 1, 2, 3, 6, 7)));
    }

    @Test
    void thenTheLastOnes() {
        assertEquals(List.of(6), NextTarget.after(1, Set.of(0, 2, 3, 4, 5, 7)));
        assertEquals(List.of(), NextTarget.after(8, Set.of(0, 1, 2, 3, 4, 5, 6, 7)));
    }

    @Test
    void simonBreaksWhenTheLightsStopAndNoButtonCame() {
        SimonWatch s = new SimonWatch();
        assertEquals(SimonWatch.News.NONE, s.look(false, false, 0)); // ainda não começou
        assertEquals(SimonWatch.News.NONE, s.look(true, false, 10));
        assertEquals(SimonWatch.News.NONE, s.look(false, false, 15));
        assertEquals(SimonWatch.News.BROKE, s.look(false, false, 23));
        assertEquals(SimonWatch.News.NONE, s.look(false, false, 40));
        assertEquals(SimonWatch.News.AGAIN, s.look(true, false, 60));
    }

    @Test
    void simonIsFineWithButtonsOrDone() {
        SimonWatch s = new SimonWatch();
        s.look(true, false, 0);
        assertEquals(SimonWatch.News.NONE, s.look(false, true, 30));
        s.done();
        assertEquals(SimonWatch.News.NONE, s.look(false, false, 60));
    }
}
