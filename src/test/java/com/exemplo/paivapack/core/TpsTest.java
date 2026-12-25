package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TpsTest {
    private final Tps tps = new Tps();

    private void run(int seconds, int realMs, long tick, long now) { for (int i = 0; i <= seconds; i++) tps.time(tick + i * 20L, now + (long) i * realMs); }

    @Test
    void aHealthyServerLosesNothing() {
        tps.count();
        run(60, 1000, 500, 0);
        assertEquals(0, tps.lost());
        assertEquals(20, tps.value());
    }

    @Test
    void slowSecondsAddUp() {
        run(5, 1000, 0, 0);
        assertEquals(0, tps.lost(), "ainda não estava contando");
        tps.count();
        run(30, 1000, 200, 10_000);
        run(20, 1250, 820, 41_000); // 16 por segundo
        assertEquals(5000, tps.lost());
    }

    @Test
    void anotherWorldOrAFrozenClockIsNotLag() {
        tps.count();
        run(10, 1000, 9000, 0);
        tps.time(20, 12_000);
        assertEquals(0, tps.lost());
        tps.count();
        for (int i = 0; i < 20; i++) tps.time(20, 13_000 + i * 1000L);
        assertEquals(0, tps.lost());
    }
}
