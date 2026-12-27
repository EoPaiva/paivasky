package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Compost.Excess;
import com.exemplo.paivapack.core.Compost.Machine;
import com.exemplo.paivapack.core.Compost.Mix;
import com.exemplo.paivapack.core.Compost.Source;
import com.exemplo.paivapack.core.Compost.Up;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CompostTest {
    private static final long MIN = 60_000;

    private static Source buy(String id, double gives, double each) { return new Source(id, gives, 0, n -> n * each, 0); }

    private static Machine plain(double matter, double fuel) { return new Machine(0, 0, 0, 0, 0, matter, fuel, 0, 0); }

    /** C1 */
    @Test
    void theCheapestIsNotTheBiggest() {
        Mix m = Compost.cover(List.of(buy("G", 100, 900), buy("P", 20, 200)), 80, 80, Excess.LOST, false);
        assertEquals(800, m.cost());
        assertEquals(List.of(new Compost.Pick("P", 4, 0, 800, 0)), m.picks());
        assertTrue(m.proven());
        assertEquals("P", Compost.cover(List.of(buy("G", 100, 1), buy("P", 20, 200)), 80, 80, Excess.REFUSED, false).picks().getFirst().id(), "o que não cabe não entra");
    }

    @Test
    void theSearchAgreesWithEveryCombination() {
        Random r = new Random(3);
        for (int turn = 0; turn < 300; turn++) {
            List<Source> all = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                double each = 5 + r.nextInt(60);
                all.add(new Source("S" + i, 3 + r.nextInt(20), r.nextInt(4), n -> n * each, each * 0.8));
            }
            double need = 10 + r.nextInt(50);
            double least = Double.MAX_VALUE;
            for (int a = 0; a <= 20; a++) for (int b = 0; b <= 20; b++) for (int c = 0; c <= 20; c++) {
                int[] n = {a, b, c};
                double sum = 0;
                double cost = 0;
                for (int i = 0; i < 3; i++) {
                    Source s = all.get(i);
                    long own = Math.min(n[i], s.have());
                    sum += n[i] * s.gives();
                    cost += own * s.worth() + s.buy().applyAsDouble(n[i] - own);
                }
                if (sum >= need) least = Math.min(least, cost);
            }
            assertEquals(least, Compost.cover(all, need, 1000, Excess.LOST, false).cost(), 1e-6, "vez " + turn);
        }
    }

    @Test
    void yourOwnComesFirstWhenYouAsk() {
        List<Source> all = List.of(new Source("MEU", 10, 5, n -> n * 100, 95), buy("LOJA", 10, 50));
        assertEquals(0, Compost.cover(all, 50, 100, Excess.REFUSED, true).paid());
        assertEquals("LOJA", Compost.cover(all, 50, 100, Excess.REFUSED, false).picks().getFirst().id(), "vender o meu e comprar o outro rende mais");
    }

    @Test
    void aBigFillEndsAndCovers() {
        List<Source> all = new ArrayList<>();
        Compost.gives(Compost.MATTER).forEach((id, gives) -> all.add(buy(id, gives, gives * (0.9 + (id.hashCode() & 15) / 40.0))));
        long t = System.nanoTime();
        Mix m = Compost.cover(all, 789_000, 790_000, Excess.REFUSED, false);
        assertTrue(m.complete() && m.gives() <= 790_000.001, "" + m);
        assertTrue((System.nanoTime() - t) / 1e6 < 400, "lento");
        assertFalse(Compost.cover(List.of(new Source("SÓ", 10, 3, n -> 0, 1)), 80, 100, Excess.REFUSED, false).complete(), "sem compra, faltou");
    }

    /** C2 */
    @Test
    void itStopsWhenTheFirstOneEnds() {
        Machine m = plain(12_000, 4_000);
        assertEquals(20 * MIN, m.lasts());
        assertEquals(2, m.cycles(60 * MIN));
        assertEquals(Compost.FUEL, m.limit());
        assertEquals(2_000, m.missing(Compost.FUEL, 30 * MIN));
        assertEquals(0, m.missing(Compost.MATTER, 30 * MIN));
    }

    @Test
    void theCycleOnTheWayIsNotPaidTwice() {
        Machine m = new Machine(0, 0, 0, 0, 0, 6_000, 100_000, 5 * MIN, 0); // meio ciclo ainda gasta 2.000
        assertEquals(15 * MIN, m.lasts());
        assertEquals(1, m.cycles(14 * MIN));
        assertEquals(2, m.cycles(15 * MIN));
        Machine later = m.at(10 * MIN);
        assertEquals(2_000, later.matter(), 1e-6);
        assertEquals(5 * MIN, later.left());
        assertEquals(0, m.at(500 * MIN).matter(), 1e-6);
        assertEquals(0, m.at(500 * MIN).lasts(), "parada, e não negativa");
        assertEquals(m.lasts() - 10 * MIN, later.lasts());
    }

    @Test
    void theLevelsChangeWhatTheyShould() {
        Machine top = new Machine(25, 25, 25, 25, 25, 790_000, 850_000, 0, 0);
        assertEquals(100_000, top.cycle());
        assertEquals(3_000, top.per(Compost.MATTER));
        assertEquals(1_500, top.per(Compost.FUEL));
        assertEquals(790_000, top.most(Compost.MATTER));
        assertEquals(850_000, top.most(Compost.FUEL));
        assertEquals(63, Compost.crop(top, 60 * MIN, 0, 0, 1).mean(), 1e-9);
    }

    /** C3 */
    @Test
    void theAverageIsNotAPromise() {
        Machine m = new Machine(0, 0, 0, 0, 0, 40_000, 100_000, 0, 0);
        Compost.Yield y = Compost.crop(new Machine(0, 25, 0, 0, 0, 40_000, 100_000, 0, 0), 40 * MIN, 0, 0, 1);
        assertEquals(4, y.sure());
        assertEquals(7, y.mean(), 1e-9);
        assertEquals(5, Compost.mean(4, 0.25), 1e-9);
        double none = Compost.gain(m, Up.FUEL_CAP, 40 * MIN, 0.1, 0.1, 5_000);
        assertEquals(0, none, "cabe mais, mas nada parava");
        assertTrue(Double.isNaN(Compost.payback(1_000_000, none)));
        assertTrue(Compost.gain(m, Up.MATTER_CAP, 24 * 60 * MIN, 0.1, 0.1, 5_000) > 0, "aqui a matéria acabava antes");
    }

    /** C4 */
    @Test
    void theInvestmentComesBack() {
        assertEquals(20, Compost.payback(1_200_000, 60_000));
        assertTrue(Double.isNaN(Compost.payback(1_200_000, 0)));
        assertTrue(Double.isNaN(Compost.payback(1_200_000, -5)));
    }

    @Test
    void theMenuIsRead() {
        assertEquals(37_547.5, Compost.meter(List.of("                      37,547.5/130k"))[0]);
        assertEquals(130_000, Compost.meter(List.of("                      37,547.5/130k"))[1]);
        assertNull(Compost.meter(List.of("Click to insert")));
        assertEquals(62, Compost.ready(List.of("Compost Available: 62")));
        assertEquals(Map.entry(Up.MULTI, 3), Compost.up("Multi Drop III"));
        assertEquals(Map.entry(Up.MATTER_CAP, 0), Compost.up("Organic Matter Cap"));
        assertNull(Compost.up("Close"));
        Compost.Step s = Compost.step(0, List.of("When compost is produced, grants", "Next Tier: 3%", "", "Upgrade Cost:", "  16x Enchanted Hay Bale", "  Cropie x3", "  1,200 Brass", "", "Click to upgrade!"));
        assertEquals(1_200, s.coin);
        assertEquals("Brass", s.label);
        assertEquals(Map.of("Enchanted Hay Bale", 16, "Cropie", 3), s.items);
        assertNull(Compost.step(25, List.of("Maximum tier reached!")));
        assertEquals(0.33, Compost.gives(Compost.MATTER).get("POTATO_ITEM"));
        assertEquals(20_000, Compost.gives(Compost.FUEL).get("SUNFLOWER_OIL"));
    }

    @Test
    void theTimeIsWrittenInAnyWay() {
        var now = java.time.LocalTime.of(21, 0);
        assertEquals(8 * 3_600_000L, CompostPlan.span("8", now));
        assertEquals(8 * 3_600_000L, CompostPlan.span("8h", now));
        assertEquals(90 * 60_000L, CompostPlan.span("1h30", now));
        assertEquals(45 * 60_000L, CompostPlan.span("45m", now));
        assertEquals(90 * 60_000L, CompostPlan.span("22:30", now));
        assertEquals(10 * 3_600_000L, CompostPlan.span("7:00", now), "já é amanhã");
        for (String bad : new String[] {"", "0", "25:00", "abc", "-3h"}) assertEquals(-1, CompostPlan.span(bad, now), bad);
    }

    /** C4: o que um visitante reservou deixa de abastecer a máquina no mesmo instante. */
    @Test
    void whatAVisitorNeedsIsNotBurned() {
        Compost.Machine m = new Compost.Machine(0, 0, 0, 0, 0, 0, 100_000, 0, 0);
        Visits.Rates shop = new Visits.Rates() {
            @Override
            public double buy(String id, long n) { return id.equals("ENCHANTED_POTATO") ? 100.0 * n : id.equals("BIOFUEL") ? 2_000.0 * n : 0; }

            @Override
            public double sell(String id, long n) { return id.equals("COMPOST") ? 20_000.0 * n : id.equals("ENCHANTED_POTATO") ? 80.0 * n : 0; }
        };
        double one = Compost.gives(Compost.MATTER).get("ENCHANTED_POTATO");
        long ten = (long) Math.ceil(4000 / one);
        CompostPlan free = CompostPlan.of(m, 600_000, false, java.util.Map.of("ENCHANTED_POTATO", ten), shop, true, java.util.Map.of(), n -> n);
        assertEquals(0, free.paid(), 1e-6);
        CompostPlan kept = CompostPlan.of(m, 600_000, false, java.util.Map.of("ENCHANTED_POTATO", 0L), shop, true, java.util.Map.of(), n -> n);
        assertEquals(100.0 * ten, kept.paid(), 1e-6);
        assertEquals(1, kept.yield().sure());
        assertTrue(!kept.falls() && kept.yield().margin() > 0);
        CompostPlan far = CompostPlan.of(m, 100 * 3_600_000L, false, java.util.Map.of(), shop, true, java.util.Map.of(), n -> n);
        assertTrue(far.falls() && far.after().matter() <= m.most(Compost.MATTER) + 1e-6, "o que não cabe não entra");
    }
}
