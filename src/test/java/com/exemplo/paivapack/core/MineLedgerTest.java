package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MineLedgerTest {
    private final Notebook session = new Notebook();
    private final Notebook ever = new Notebook();
    private final MineLedger mine = new MineLedger();

    @BeforeEach
    void start() {
        mine.write(session, ever);
        mine.enter("hollows", 0);
        mine.inventory(Map.of("COAL", 10), false, 0);
    }

    private long has(String id) { return session.get("mina.hollows.item." + id); }

    @Test
    void countsWhatEntersTheInventoryAndTheSacks() {
        mine.inventory(Map.of("COAL", 74), false, 1000);
        mine.sack("MITHRIL_ORE", 1200, 2000);
        assertEquals(64, has("COAL"));
        assertEquals(1200, has("MITHRIL_ORE"));
        assertEquals(1200, ever.get("mina.hollows.item.MITHRIL_ORE"));
    }

    @Test
    void compactingIsNotExtraProfit() {
        mine.inventory(Map.of("COAL", 170), false, 1000);
        mine.inventory(Map.of("COAL", 10, "ENCHANTED_COAL", 1), false, 2000);
        assertEquals(0, has("COAL"));
        assertEquals(1, has("ENCHANTED_COAL"));
    }

    @Test
    void storingInTheSackDoesNotCountTwice() {
        mine.inventory(Map.of("COAL", 74), false, 1000);
        mine.inventory(Map.of(), true, 2000); // guardou tudo pelo menu: os 10 de antes e os 64 de agora
        mine.sack("COAL", 74, 5000);
        assertEquals(64, has("COAL"));
    }

    @Test
    void takingFromTheSackDoesNotCount() {
        mine.inventory(Map.of("COAL", 74), false, 1000);
        mine.sack("COAL", -64, 9000);
        assertEquals(0, has("COAL"));
    }

    @Test
    void sellingFromTheSackKeepsTheProfit() {
        mine.sack("MITHRIL_ORE", 500, 1000);
        mine.sack("MITHRIL_ORE", -500, 200_000);
        assertEquals(500, has("MITHRIL_ORE"));
    }

    @Test
    void droppingAndPickingUpChangesNothing() {
        mine.inventory(Map.of(), false, 1000);
        mine.inventory(Map.of("COAL", 10), false, 3000);
        assertEquals(0, has("COAL"));
    }

    @Test
    void whatComesFromAMenuIsNotMined() {
        mine.inventory(Map.of("COAL", 10, "HYPERION", 1), true, 1000);
        mine.inventory(Map.of("COAL", 10, "HYPERION", 1), false, 2000);
        assertEquals(0, has("HYPERION"));
    }

    @Test
    void aUsedKeyIsACost() {
        mine.inventory(Map.of("COAL", 10, "UMBER_KEY", 1), true, 1000);
        mine.inventory(Map.of("COAL", 10), false, 2000);
        assertEquals(1, session.get("mina.hollows.cost.UMBER_KEY"));
        assertEquals(0, has("UMBER_KEY"));
    }

    @Test
    void theClockStopsWhenNothingComes() {
        mine.sack("COAL", 1, 10_000);
        mine.sack("COAL", 1, 40_000);
        mine.sack("COAL", 1, 4_000_000);
        assertEquals(30_000 + MineLedger.IDLE, session.get("mina.hollows.time"));
        assertEquals(30_000 + MineLedger.IDLE + 5_000, session.get("mina.hollows.time") + mine.running(4_005_000));
    }

    @Test
    void powderOnlyGrows() {
        mine.powder(Map.of("Mithril", 1000L), 0);
        mine.powder(Map.of("Mithril", 1500L), 1000);
        mine.powder(Map.of("Mithril", 200L), 2000); // gastou na montanha
        mine.powder(Map.of("Mithril", 260L), 3000);
        assertEquals(560, session.get("mina.hollows.powder.Mithril"));
    }

    @Test
    void aLateSackMessageGoesToTheLastPlace() {
        mine.leave(1000);
        mine.sack("COAL", 30, 20_000);
        mine.sack("COAL", 30, 90_000);
        assertEquals(30, has("COAL"));
        mine.inventory(Map.of("COAL", 500), false, 21_000); // fora das minas o inventário não conta
        assertEquals(30, has("COAL"));
    }

    @Test
    void sumsPlacesAndTakesTheCosts() {
        mine.sack("COAL", 100, 1000);
        mine.count("chest", 2, 1000);
        mine.enter("shaft", 2000);
        mine.sack("COAL", 50, 3000);
        session.add("mina.shaft.cost.UMBER_KEY", 2);
        MineLedger.Report all = MineLedger.report(session, "", id -> id.equals("COAL") ? 10 : 100);
        assertEquals(1300, all.coins());
        assertEquals(200, all.spent());
        assertEquals(new MineLedger.Line("COAL", 150, 1500), all.lines().getFirst());
        assertEquals(2, all.counts().get("chest"));
        assertEquals(1000, MineLedger.report(session, "hollows", id -> 10).coins());
    }

    @Test
    void whatArrivesJustAfterAMenuClosesIsNotMined() {
        mine.inventory(Map.of("COAL", 10), true, 1000);
        mine.inventory(Map.of("COAL", 10, "FINE_RUBY_GEM", 5), false, 1500); // comprado no Bazar, entregue com o menu já fechado
        assertEquals(0, has("FINE_RUBY_GEM"));
        mine.inventory(Map.of("COAL", 10, "FINE_RUBY_GEM", 7), false, 2100);
        assertEquals(2, has("FINE_RUBY_GEM"), "depois disso, o que entra foi minerado");
    }

    @Test
    void equipmentIsNeverProfit() {
        for (String c : List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "CLOAK", "ACCESSORY", "SWORD", "DRILL", "PICKAXE")) assertTrue(MineLedger.gear("X", c), c);
        assertFalse(MineLedger.gear("PICKONIMBUS", "PICKAXE"), "esta sai dos baús das Crystal Hollows");
        assertFalse(MineLedger.gear("REFINED_TUNGSTEN", ""));
        assertFalse(MineLedger.gear("DWARVEN_OS_METALLIC_MINIS", "CONSUMABLE"), "esta sai dos corpos");
    }

    @Test
    void whatWasSavedWrongLeavesTheTotal() {
        session.add("mina.shaft.item.SHADOW_ASSASSIN_CHESTPLATE", 2);
        session.add("mina.shaft.item.REFINED_TUNGSTEN", 1);
        MineLedger.Report all = MineLedger.report(session, "", id -> 100, id -> id.startsWith("SHADOW_"));
        assertEquals(100, all.coins());
        assertEquals(1, all.lines().size());
    }

    @Test
    void theClockKeepsGoingFromOneMineToAnother() {
        mine.sack("COAL", 1, 10_000);
        mine.enter("glacite", 30_000);
        assertEquals(20_000, session.get("mina.hollows.time"), "os segundos antes de trocar contam");
        mine.sack("COAL", 1, 40_000);
        assertEquals(10_000, session.get("mina.glacite.time"), "e os até o primeiro ganho também");
        mine.leave(50_000);
        mine.enter("shaft", 55_000); // cinco segundos carregando não contam
        mine.sack("COAL", 1, 60_000);
        assertEquals(20_000, session.get("mina.glacite.time"));
        assertEquals(5_000, session.get("mina.shaft.time"));
    }

    @Test
    void comingBackLaterStartsAFreshClock() {
        mine.sack("COAL", 1, 10_000);
        mine.leave(20_000);
        mine.enter("shaft", 20_000 + MineLedger.IDLE);
        assertEquals(0, mine.running(300_000));
        mine.enter("hollows", 300_000);
        assertEquals(0, mine.running(310_000), "parado, trocar de lugar não liga o relógio");
    }
}
