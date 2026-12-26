package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShaftTest {
    @Test
    void theTypeIsAtTheEndOfTheDateLine() {
        assertEquals("TOPA_1", ShaftMap.code(List.of("SKYBLOCK", "12/26/26 m12AB TOPA_1", "Cold: -4❄")));
        assertEquals("", ShaftMap.code(List.of("12/26/26 m12AB", "Topaz_1", "Purse: 12")), "nas outras ilhas a linha não tem tipo");
        assertEquals("Topaz 1", ShaftMap.name("TOPA_1"));
        assertEquals("Ruby com cristal", ShaftMap.name("RUBY_C"));
        assertEquals("Littlefoot", ShaftMap.name("LITT_L"));
        assertEquals("Vanguard", ShaftMap.name("FAIR_1"));
        assertEquals("NOVO_1", ShaftMap.name("NOVO_1"), "um tipo novo aparece pelo código");
        assertEquals("", ShaftMap.name(""));
    }

    @Test
    void eachTypeHasItsPlaces() {
        assertEquals(5, ShaftMap.of("TOPA_1").spots().size());
        assertEquals(6, ShaftMap.of("TOPA_1").fossil().length);
        assertNull(ShaftMap.of("RUBY_1").fossil());
        assertEquals(3, ShaftMap.of("RUBY_C").spots().size(), "os com cristal têm todos a mesma forma");
        assertEquals(ShaftMap.of("RUBY_C").spots(), ShaftMap.of("ONYX_C").spots());
        assertTrue(ShaftMap.of("NOVO_1").spots().isEmpty());
        for (String code : List.of("AMBE_1", "AMET_1", "AQUA_1", "AQUA_2", "CITR_1", "CITR_2", "FAIR_1", "JADE_1", "JASP_1", "LITT_L", "ONYX_1", "ONYX_2", "OPAL_1", "PERI_1", "PERI_2",
                "RUBY_1", "RUBY_2", "SAPP_1", "TITA_1", "TOPA_1", "TUNG_1", "UMBE_1")) {
            for (int[] spot : ShaftMap.of(code).spots()) {
                assertTrue(spot.length == 3 && spot[0] > -200 && spot[0] < -100 && spot[1] >= 0 && spot[1] < 40 && spot[2] > -200 && spot[2] < -150, code + " " + List.of(spot[0], spot[1], spot[2]));
            }
        }
    }

    @Test
    void theOrderWalksTheLeast() {
        // O mais perto primeiro andaria mais: ir a 1 e voltar passando por tudo
        List<double[]> line = List.of(new double[] {-3, 0, 0}, new double[] {4, 0, 0}, new double[] {-10, 0, 0});
        assertEquals(List.of(1, 0, 2), ShaftMap.order(new double[] {0, 0, 0}, line));
        assertEquals(List.of(), ShaftMap.order(new double[] {0, 0, 0}, List.of()));
        List<double[]> many = new java.util.ArrayList<>();
        for (int i = 9; i > 0; i--) many.add(new double[] {i, 0, 0});
        assertEquals(List.of(8, 7, 6, 5, 4, 3, 2, 1, 0), ShaftMap.order(new double[] {0, 0, 0}, many));
    }

    @Test
    void coldGetsFasterTheLongerYouStay() {
        assertEquals(50, ColdClock.left(90, 0, 0), 0.01);
        assertEquals(40, ColdClock.left(90, 0, 150), 0.01, "no segundo trecho, 25% mais rápido");
        assertEquals(75, ColdClock.left(90, 50, 0), 0.01);
        // 30 de frio em 150 s, 37,5 em mais 150 s, e o que sobra a 1,5
        assertEquals(300 + 32.5 * 5 / 1.5, ColdClock.left(0, 0, 0), 0.01);
        // 20 s neste trecho e o resto no próximo
        assertEquals(20 + 30 / 1.25, ColdClock.left(90, 0, 130), 0.01);
        assertEquals(0, ColdClock.left(100, 0, 500));
        assertEquals(0, ColdClock.left(120, 0, 500));
        assertEquals(1045, ColdClock.resistance(List.of("Stats:", " Speed: ✦400", " Cold Resistance: \uE0A21,045")));
        assertEquals(0, ColdClock.resistance(List.of("Stats:")));
    }

    @Test
    void aCorpseIsReadToItsLastLine() {
        LootText text = new LootText();
        assertNull(text.read("▬▬▬▬▬▬▬▬"), "a linha de cima também é um traço");
        assertNull(text.read("  UMBER CORPSE LOOT! "));
        assertNull(text.read("  +1 bonus drop!"));
        assertNull(text.read("  REWARDS"));
        assertNull(text.read("    ☠ Fine Onyx Gemstone x20"));
        assertNull(text.read("    Enchanted Book (Ice Cold I)"));
        assertNull(text.read("    ☠ Fine Onyx Gemstone x4"));
        LootText.Loot loot = text.read("▬▬▬▬▬▬▬▬");
        assertNotNull(loot);
        assertEquals("Umber", loot.kind());
        assertEquals(Map.of("Fine Onyx Gemstone", 24, "Enchanted Book (Ice Cold I)", 1), loot.items());
        assertNull(text.read("▬▬▬▬▬▬▬▬"));
        text.read("LUCKY! Your Resourceful perk saved your key from being consumed!");
        text.read("  TUNGSTEN CORPSE LOOT!");
        assertTrue(text.read("▬▬▬").saved());
        text.read("  LAPIS CORPSE LOOT!");
        assertTrue(!text.read("▬▬▬").saved(), "a sorte vale para um corpo só");
    }

    @Test
    void anExcavationTooEvenWithNothing() {
        LootText text = new LootText();
        text.read("  EXCAVATION COMPLETE ");
        text.read("    Tusk Fossil");
        text.read("    Fossil Dust x12");
        LootText.Loot loot = text.read("▬▬▬▬");
        assertEquals(LootText.EXCAVATION, loot.kind());
        assertEquals(2, loot.items().size());
        assertTrue(text.read("You didn't find anything. Maybe next time!").items().isEmpty());
        assertNull(text.read("EXCAVATION COMPLETE"), "alguém escreveu isso no chat");
        assertNull(text.read("▬▬▬▬"));
    }

    private static ShaftLog.Visit visit(String code, long time, double key, double... worth) {
        ShaftLog.Visit v = new ShaftLog.Visit();
        v.code = code;
        v.time = time;
        for (double w : worth) {
            ShaftLog.Corpse c = new ShaftLog.Corpse();
            c.kind = key > 0 ? "Umber" : "Lapis";
            c.key = key;
            c.items.add(new ShaftLog.Item("Coisa", 2, w));
            v.corpses.add(c);
        }
        return v;
    }

    @Test
    void theHistoryKnowsWhatPays(@TempDir Path folder) throws Exception {
        ShaftLog log = new ShaftLog();
        log.add(visit("TOPA_1", 120_000, 0, 1_000_000, 3_000_000));
        log.add(visit("TOPA_1", 60_000, 0));
        log.add(visit("UMBE_1", 180_000, 500_000, 6_500_000));
        assertEquals(10_000_000 * 3_600_000.0 / 360_000, ShaftLog.perHour(log.visits()), 1);
        assertEquals(0, ShaftLog.perHour(List.of()));
        assertEquals(List.of(new ShaftLog.Line("UMBE_1", 1, 6_000_000, 180_000), new ShaftLog.Line("TOPA_1", 2, 2_000_000, 90_000)), ShaftLog.shafts(log.visits()));
        assertEquals(List.of(new ShaftLog.Line("Umber", 1, 6_000_000, 0), new ShaftLog.Line("Lapis", 2, 2_000_000, 0)), ShaftLog.corpses(log.visits()));
        assertEquals(List.of(new ShaftLog.Item("Coisa", 6, 10_500_000)), ShaftLog.items(log.visits()));
        Path file = folder.resolve("a-mineshafts.json");
        log.save(file);
        assertEquals(ShaftLog.shafts(log.visits()), ShaftLog.shafts(ShaftLog.load(file).visits()));
        Files.writeString(file, "{\"visits\":[null,{\"code\":\"RUBY_1\",\"corpses\":[null,{\"kind\":\"Lapis\",\"items\":[null]}]}]}");
        assertEquals(1, ShaftLog.load(file).visits().getFirst().corpses.size());
        for (int i = 0; i < 1100; i++) log.add(visit("RUBY_1", 1, 0));
        assertEquals(1000, log.visits().size());
    }

    @Test
    void withManyPlacesItGoesFromOneToTheNearestNext() {
        List<double[]> line = new java.util.ArrayList<>();
        for (double x : new double[] {10, -12, 20, -30, 30, 40, 50, 60, 70}) line.add(new double[] {x, 0, 0});
        assertEquals(List.of(0, 2, 4, 5, 6, 7, 8, 1, 3), ShaftMap.order(new double[3], line));
    }

    @Test
    void theSessionCountsOnlyWhatCameAfterItBegan() {
        ShaftLog.Visit old = visit("TOPA_1", 60_000, 0, 1_000_000), now = visit("UMBE_1", 60_000, 500_000, 2_000_000);
        old.when = 100;
        now.when = 100;
        ShaftLog.Corpse late = new ShaftLog.Corpse();
        late.kind = "Lapis";
        late.when = 300;
        late.items.add(new ShaftLog.Item("Glacite Jewel", 2, 700_000));
        now.corpses.add(late);
        ShaftLog.Visit empty = visit("RUBY_1", 1000, 0);
        empty.when = 250;
        List<ShaftLog.Visit> part = ShaftLog.since(List.of(old, now, empty), 200);
        assertEquals(List.of("UMBE_1", "RUBY_1"), part.stream().map(v -> v.code).toList());
        assertEquals(700_000, part.stream().mapToDouble(ShaftLog.Visit::profit).sum(), "o corpo de antes não conta");
        assertEquals(2, now.corpses.size(), "o histórico não muda");
        assertEquals(0, ShaftLog.keys(part));
        assertEquals(500_000, ShaftLog.keys(List.of(old, now)));
        assertEquals(1_400_000, ShaftLog.perHour(part, 1_800_000));
        assertEquals(0, ShaftLog.perHour(part, 59_000));
    }

    @Test
    void gemsHaveAPriceEvenWithoutTheItemList() {
        Prices prices = Prices.parse("{\"products\":{\"FINE_ONYX_GEM\":{\"quick_status\":{\"sellPrice\":50000,\"buyPrice\":51000}}}}", "{}");
        assertTrue(DungeonChest.worth("Fine Onyx Gemstone", prices) >= 50_000);
    }
}
