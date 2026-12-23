package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EaseTest {
    @Test void startsAtZeroEndsAtOneAndStaysThere() {
        assertEquals(0, Ease.expoOut(-1), 1e-6);
        assertEquals(0, Ease.expoOut(0), 1e-6);
        assertEquals(1, Ease.expoOut(1), 1e-6);
        assertEquals(1, Ease.expoOut(9), 1e-6);
        assertTrue(Ease.expoOut(0.2F) > 0.7F, "quase tudo acontece logo no começo");
    }

    @Test void followsTheTargetTheSameWayAtAnyFrameRate() {
        float slow = Ease.follow(0, 1, 0.1F, 12);
        float fast = 0;
        for (int i = 0; i < 10; i++) fast = Ease.follow(fast, 1, 0.01F, 12);
        assertEquals(slow, fast, 1e-4);
        assertEquals(1, Ease.follow(0.9999F, 1, 0.1F, 12), 0, "para no alvo em vez de chegar perto para sempre");
    }
}
