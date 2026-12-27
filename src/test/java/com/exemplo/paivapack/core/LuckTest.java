package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LuckTest {
    private static RunLog.Run run(double cost, RunLog.Thing... items) {
        RunLog.Run r = new RunLog.Run();
        RunLog.Loot l = new RunLog.Loot();
        l.cost = cost;
        for (RunLog.Thing i : items) {
            l.items.add(i);
            l.value += i.worth();
        }
        r.chests.add(l);
        return r;
    }

    private static RunLog.Thing thing(String name, double worth) { return new RunLog.Thing(name, name, worth); }

    @Test
    void oneDropDoesNotPassForSteadyIncome() {
        List<RunLog.Run> runs = new ArrayList<>();
        for (int i = 0; i < 9; i++) runs.add(run(1_000_000, thing("Essence", 3_000_000)));
        runs.add(new RunLog.Run()); // sem baú aberto não entra na conta
        assertFalse(Luck.of(runs).lucky());
        assertEquals(9, Luck.of(runs).runs());
        runs.add(run(100_000_000, thing("Necron's Handle", 500_000_000), thing("Essence", 3_000_000)));
        Luck luck = Luck.of(runs);
        assertEquals("Necron's Handle", luck.item());
        assertEquals(10, luck.runs());
        assertEquals((9 * 2_000_000 + 403_000_000) / 10.0, luck.each(), 0.01);
        assertEquals(1_800_000, luck.steady(), 0.01); // sem o Handle, esse baú ficaria fechado, e não com 97M de prejuízo
        assertTrue(luck.lucky());
        assertNull(Luck.of(List.of(new RunLog.Run())));
    }

    @Test
    void whenThePlayerComesBack() {
        LocalTime noon = LocalTime.of(12, 0);
        long hour = 3_600_000;
        assertEquals(8 * hour, ForgePlan.until("8h", noon));
        assertEquals(hour + hour / 2, ForgePlan.until("1h30", noon));
        assertEquals(7 * hour, ForgePlan.until("19:00", noon));
        assertEquals(7 * hour + hour / 2, ForgePlan.until("às 19h30", noon));
        assertEquals(7 * hour, ForgePlan.until("as 19", noon));
        assertEquals(20 * hour, ForgePlan.until("8:00", noon)); // já passou: amanhã
        assertEquals(24 * hour, ForgePlan.until("12:00", noon));
        for (String bad : new String[] {"", "19", "25:00", "às 7h99", "amanhã", "8h café"}) assertEquals(0, ForgePlan.until(bad, noon), bad);
    }

    @Test
    void onlyWhatIsReadyInTimeAndFitsThePurse() {
        ForgeFlips.Flip quick = new ForgeFlips.Flip("QUICK", "Quick", 200, 100, 3600, 0, 50, Map.of());
        ForgeFlips.Flip slow = new ForgeFlips.Flip("SLOW", "Slow", 900, 100, 30 * 3600, 0, 50, Map.of());
        ForgeFlips.Flip dear = new ForgeFlips.Flip("DEAR", "Dear", 9_000, 5_000, 7200, 0, 50, Map.of());
        List<ForgeFlips.Flip> all = List.of(quick, slow, dear);
        assertEquals(List.of(dear, quick), ForgePlan.best(all, 8 * 3_600_000, 0));
        assertEquals(List.of(quick), ForgePlan.best(all, 8 * 3_600_000, 1_000));
        assertEquals(List.of(slow, quick), ForgePlan.best(all, 30 * 3_600_000, 1_000));
        assertEquals(List.of(), ForgePlan.best(all, 60_000, 0));
    }
}
