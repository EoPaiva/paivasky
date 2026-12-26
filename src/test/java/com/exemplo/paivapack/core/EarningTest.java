package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class EarningTest {
    private static final long MIN = 60_000;

    private static void run(RunLog log, Notebook book, String floor, long when, double coins) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when * MIN;
        r.time = 5 * MIN;
        log.add(r);
        if (coins != 0) FloorMoney.add(book, floor, coins, true);
    }

    @Test
    void onlyWhatHasEnoughHistoryAndPays() {
        RunLog log = new RunLog();
        Notebook book = new Notebook();
        for (int i = 0; i < 4; i++) run(log, book, "M7", i * 6, 3_000_000);
        for (int i = 0; i < 3; i++) run(log, book, "F1", 1000 + i * 6, -50_000);
        for (int i = 0; i < 2; i++) run(log, book, "F7", 2000 + i * 6, 9_000_000);
        List<Earning> all = Earning.of(log, book);
        assertEquals(List.of(new Earning("M7", 3_000_000, 6 * MIN, true)), all);
        assertEquals(30_000_000, all.getFirst().hourly());
    }

    @Test
    void whatFitsInTheTime() {
        Earning big = new Earning("M7", 5_000_000, 20 * MIN, true);
        Earning small = new Earning("F7", 1_000_000, 6 * MIN, true);
        Earning mine = new Earning("Mineração", 6_000_000, 60 * MIN, false);
        // Em 19 minutos não cabe nenhuma M7, por mais que ela renda por hora
        assertEquals(List.of(new Earning.Fit(small, 3, 3_000_000), new Earning.Fit(mine, 0, 1_900_000)), Earning.fit(List.of(mine, big, small), 19 * MIN));
        assertEquals(big, Earning.fit(List.of(mine, big, small), 40 * MIN).getFirst().of());
        assertEquals(List.of(), Earning.fit(List.of(big, small), 5 * MIN));
    }

    @Test
    void priceInYourOwnHours() {
        Earning m7 = new Earning("M7", 2_200_000, 6 * MIN, true); // 22M por hora
        assertEquals("41 h de M7", m7.hours(900_000_000));
        assertEquals("1,5 h de M7", m7.hours(33_000_000));
        assertEquals("2 h de M7", m7.hours(44_000_000));
        assertEquals("", m7.hours(10_000_000));
        assertEquals("", m7.hours(1e15));
        assertEquals("", m7.hours(0));
    }
}
