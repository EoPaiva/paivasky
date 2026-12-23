package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SeasonTest {
    private static final long DAY = 1_200_000;
    private static final long HOUR = DAY / 24;
    private static final long YEAR = 372 * DAY;

    @Test
    void solvesSums() {
        assertEquals(80, Calculator.solve("(10*2)+12*5"));
        assertEquals(132, Calculator.solve("12x11"));
        assertEquals("33333333.3", Calculator.written(Calculator.solve("100m/3"))); // nunca 3.3E7: a placa manda isto ao servidor
        assertEquals("1500000", Calculator.written(1_500_000));
        assertEquals("0.5", Calculator.written(0.5));
        assertNull(Calculator.written(1 / 30.0)); // arredondaria para zero
        assertNull(Calculator.written(Double.NaN));
        assertNull(Calculator.written(-3));
        assertEquals(1_500_000, Calculator.solve("1.5m"));
        assertEquals(6400, Calculator.solve("100st"));
        assertEquals(-8, Calculator.solve("-2^3"));
        assertEquals(22_500_000, Calculator.solve("1,5k * 1500"), "vírgula é separador de milhar");
        assertEquals(0.5, Calculator.solve("50%"));
        for (String bad : new String[] {"", "oi", "2+", "(1", "1..2", "2 2x", "x"}) assertTrue(Double.isNaN(Calculator.solve(bad)), bad);
    }

    @Test
    void eggsFollowTheCalendar() {
        long start = SkyTime.EPOCH + 480 * YEAR;
        assertEquals(0, Eggs.born(0, start + 6 * HOUR));
        assertEquals(start + 7 * HOUR, Eggs.born(0, start + 8 * HOUR));
        assertEquals(start + DAY + 14 * HOUR, Eggs.next(4, start + 8 * HOUR), "Déjeuner só no segundo dia");
        assertEquals(start + 2 * DAY + 7 * HOUR, Eggs.next(0, start + 8 * HOUR));
        assertTrue(Eggs.ready(0, 0, start + 8 * HOUR));
        assertFalse(Eggs.ready(0, start + 7 * HOUR + 1, start + 8 * HOUR));
        assertFalse(Eggs.season(start + 94 * DAY));
        assertEquals(0, Eggs.next(0, start + 93 * DAY - 1));
        for (long now = start; now < start + 5 * DAY; now += HOUR / 2) {
            long soon = Long.MAX_VALUE;
            for (int meal = 0; meal < 6; meal++) soon = Math.min(soon, Eggs.next(meal, now) - now);
            assertEquals(SkyTime.eggIn(now), soon, "" + now);
        }
    }

    @Test
    void readsTheHunt() {
        assertEquals(0, SeasonText.found("HOPPITY'S HUNT You found a Chocolate Breakfast Egg on a ledge next to the stairs up!"));
        assertEquals(4, SeasonText.found("You have already collected this Chocolate Déjeuner Egg! Try again when it respawns!"));
        assertEquals(-1, SeasonText.found("[MVP+] Fulano: HOPPITY'S HUNT You found a Chocolate Lunch Egg here!"));
        assertEquals(2, SeasonText.born("HOPPITY'S HUNT A Chocolate Dinner Egg has appeared!"));
        assertTrue(SeasonText.rabbit("NEW RABBIT! +2 Chocolate and +0.003x Chocolate per second!").fresh());
        assertEquals(6_759_912, SeasonText.rabbit("DUPLICATE RABBIT! +6,759,912 Chocolate").chocolate());
        assertNull(SeasonText.rabbit("oi"));
    }

    @Test
    void readsTheOtherEvents() {
        assertEquals(Map.entry("Glacial Fragment", 1), SeasonText.frozen("FROZEN TREASURE! You found a Glacial Fragment!"));
        assertEquals(Map.entry("Ice Bait", 16), SeasonText.frozen("FROZEN TREASURE! You found Ice Bait x16!"));
        assertEquals(Map.entry("Enchanted Ice", 1), SeasonText.frozen("COMPACT! You found an Enchanted Ice!"));
        assertEquals("16x Enchanted Potato", SeasonText.orb("SHINY! You received a Shiny Token and 16x Enchanted Potato from the Shiny Pig's orb!"));
        assertEquals("+19,500 Coins, and Harvesting VI", SeasonText.orb("SHINY! You received a Shiny Token, +19,500 Coins, and Harvesting VI from the Shiny Pig's orb!"));
        assertEquals(60, SeasonText.bottle("You consumed a Refined Bottle of Jyrre and gained +300 Intelligence for 60m!"));
        assertTrue(SeasonText.drake("WOAH! [MVP+] DulceLyncis summoned TWO Reindrakes from the depths!"));
        assertFalse(SeasonText.drake("[MVP+] DulceLyncis: WOAH! eu summoned a Reindrake from the depths!"));
        assertEquals("Party Chest", SeasonText.chest("PARTY! A Party Chest has appeared!"));
        assertEquals(12, SeasonText.fear(List.of(" Speed: 400", " Fear: ☠12")));
        assertEquals(324_000, SeasonText.fearRest(12));
        assertEquals(Map.entry("Warmed Flakes", 64), SeasonText.stew(List.of("Fulana quer um cozido", "", "Requires:", "Warmed Flakes x64", "", "Click to give ingredients!")));
        assertNull(SeasonText.stew(List.of("Requires:", "Warmed Flakes x64", "You've already eaten this stew!")));
    }

    @Test
    void fruitCluesNarrowTheField() {
        FruitDig field = new FruitDig();
        FruitDig.Pick first = field.best(new Random(1));
        assertNotNull(first);
        assertEquals(10 / 49.0, first.bomb(), 0.06);
        int corner = FruitDig.cell(0, 0);
        field.dug(corner);
        field.found(corner, FruitDig.Thing.APPLE);
        assertTrue(SeasonText.clue("MINES! There are 3 bombs hidden nearby.", field));
        double[][] chance = field.chances(new Random(2));
        for (int cell : new int[] {FruitDig.cell(0, 1), FruitDig.cell(1, 0), FruitDig.cell(1, 1)}) assertEquals(1, chance[cell][FruitDig.Thing.BOMB.ordinal()], 1e-9);
        FruitDig.Pick next = field.best(new Random(3));
        assertTrue(next.row() > 1 || next.column() > 1, "nunca manda cavar onde há bomba");
        assertFalse(SeasonText.clue("Fulano: MINES! There are 3 bombs hidden nearby.", field));
    }

    @Test
    void fruitNamedIsTheBiggestAround() {
        FruitDig field = new FruitDig();
        int at = FruitDig.cell(3, 3);
        field.dug(at);
        field.found(at, FruitDig.Thing.RUM);
        assertTrue(SeasonText.clue("TREASURE! There is a Dragonfruit nearby.", field));
        double[][] chance = field.chances(new Random(4));
        double near = 0;
        for (int r = 2; r <= 4; r++) for (int c = 2; c <= 4; c++) near += chance[FruitDig.cell(r, c)][FruitDig.Thing.DRAGON_FRUIT.ordinal()];
        assertEquals(1, near, 1e-9);
        assertEquals(FruitDig.Thing.POMEGRANATE, SeasonText.shown("Pomegranate (+300)"));
        assertNull(SeasonText.shown("Carnival Pirateman"));
    }

    /** Joga partidas inteiras: as escolhas têm de render bem mais que cavar ao acaso. */
    @Test
    void fruitPicksBeatLuck() {
        int smart = 0;
        int luck = 0;
        for (int game = 0; game < 24; game++) {
            FruitDig.Thing[] real = deal(new Random(100 + game));
            smart += play(real, true, new Random(game));
            luck += play(real, false, new Random(game));
        }
        assertTrue(smart > luck * 1.25, smart + " contra " + luck);
    }

    private static FruitDig.Thing[] deal(Random random) {
        FruitDig.Thing[] all = new FruitDig.Thing[49];
        int at = 0;
        for (FruitDig.Thing t : FruitDig.Thing.values()) for (int i = 0; i < t.count; i++) all[at++] = t;
        for (int i = 48; i > 0; i--) {
            int j = random.nextInt(i + 1);
            FruitDig.Thing keep = all[i];
            all[i] = all[j];
            all[j] = keep;
        }
        return all;
    }

    private static int play(FruitDig.Thing[] real, boolean smart, Random random) {
        FruitDig field = new FruitDig();
        int points = 0;
        double times = 1;
        java.util.Map<FruitDig.Thing, Integer> before = new java.util.EnumMap<>(FruitDig.Thing.class);
        while (field.digs() < FruitDig.DIGS) {
            int cell;
            if (smart) {
                FruitDig.Pick p = field.best(random);
                if (p == null) break;
                cell = FruitDig.cell(p.row(), p.column());
            } else {
                do cell = random.nextInt(49); while (!field.open(cell));
            }
            field.dug(cell);
            field.found(cell, real[cell]);
            FruitDig.Thing now = real[cell];
            int same = before.merge(now, 1, Integer::sum);
            double worth = now == FruitDig.Thing.APPLE ? 100 * same : now == FruitDig.Thing.CHERRY && same == 2 ? 500 : now.points;
            points += (int) (worth * times);
            times = now == FruitDig.Thing.POMEGRANATE ? 1.5 : now == FruitDig.Thing.DURIAN ? 0.5 : 1;
            FruitDig.Thing most = null;
            for (int r = -1; r <= 1; r++) for (int c = -1; c <= 1; c++) {
                int n = FruitDig.cell(cell / 7 + r, cell % 7 + c);
                if (n < 0 || n == cell || !field.open(n)) continue;
                if (real[cell] == FruitDig.Thing.BOMB && real[n].fruit()) {
                    field.destroyed(n);
                    continue;
                }
                if (real[n].fruit() && (most == null || real[n].rank() > most.rank())) most = real[n];
            }
            field.named(most, true);
        }
        return points;
    }

    @Test
    void kingsTakeTurns() {
        long now = SkyTime.EPOCH + 3 * DAY;
        assertEquals(0, Kings.next(now, 0));
        int here = Kings.now(now);
        long wait = Kings.next(now, 1L << here);
        assertEquals(DAY, wait);
        assertEquals(Kings.NAMES[(here + 1) % 7], Kings.name(now + wait));
        assertEquals(-1, Kings.next(now, 127));
    }

    @Test
    void perkCosts() {
        assertEquals(8 + 27, HotmCost.between("Mining Speed", 1, 3));
        HotmCost.Cost cost = HotmCost.of("Mining Speed", List.of("Level 3/50", "", "Grants +60"));
        assertEquals(new HotmCost.Cost(3, 50, 35, HotmCost.between("Mining Speed", 3, 50)), cost);
        assertEquals(1_625_624 - 35, cost.left(), 1);
        assertNull(HotmCost.of("Fulano", List.of("Level 3/50")));
        assertEquals(0, HotmCost.of("Mole", List.of("Level 200")).left());
    }

    @Test
    void shopDeals() {
        java.util.function.ToDoubleFunction<String> price = name -> name.equals("Enchanted Hay Bale") ? 1000 : 0;
        ShopDeal deal = ShopDeal.of(List.of("Lapis", "", "Cost", "20 Agatha's Coupon", "8,000 Coins", "Enchanted Hay Bale x2", "", "Click to trade!"), 110_000, price);
        assertEquals("Agatha's Coupon", deal.currency());
        assertEquals(5000, deal.each());
        assertEquals(1000, ShopDeal.of(List.of("Cost", "1 Gold medal", "2 Silver medals"), 12_000, price).each());
        assertNull(ShopDeal.of(List.of("Cost", "5,000 Coins"), 9000, price));
        assertNull(ShopDeal.of(List.of("Cost", "5 Copper", "3 Bits"), 9000, price));
        assertNull(ShopDeal.of(List.of("Cost", "5 Copper"), 0, price));
    }

    @Test
    void dnaColumnsConnect() {
        int[][] clean = new int[9][];
        Arrays.setAll(clean, i -> new int[] {0, 1, 2, 3});
        assertEquals(0, DnaBoard.solve(clean).size());
        Random random = new Random(5);
        for (int round = 0; round < 50; round++) {
            int[][] board = new int[9][];
            for (int i = 0; i < 9; i++) board[i] = new int[] {0, 1, 2, 3};
            for (int i = 1; i < 8; i++) for (int k = 0; k < 4; k++) {
                int j = random.nextInt(4);
                int keep = board[i][k];
                board[i][k] = board[i][j];
                board[i][j] = keep;
            }
            List<int[]> swaps = DnaBoard.solve(board);
            for (int[] s : swaps) {
                int keep = board[s[0]][s[1]];
                board[s[0]][s[1]] = board[s[0]][s[2]];
                board[s[0]][s[2]] = keep;
                assertTrue(s[0] > 0 && s[0] < 8);
            }
            for (int i = 1; i < 9; i++) assertTrue(DnaBoard.joins(board[i - 1], board[i]));
        }
        clean[4] = new int[] {0, 0, 2, 3};
        assertNull(DnaBoard.solve(clean));
    }

    @Test
    void findsTheLeafByDistance() {
        LeafFinder finder = new LeafFinder();
        double[] leaf = {12, -7};
        double[][] stops = {{0, 0}, {6, 1}, {3, -9}};
        for (double[] s : stops) assertTrue(finder.hear(s[0], s[1], Math.hypot(leaf[0] - s[0], leaf[1] - s[1])));
        assertFalse(finder.hear(3.2, -9, 5), "parado no mesmo lugar não conta de novo");
        List<double[]> spots = finder.spots();
        assertEquals(1, spots.size());
        assertEquals(12, spots.getFirst()[0], 0.2);
        assertEquals(-7, spots.getFirst()[1], 0.2);
        assertEquals(15, GardenText.leaf("block.note_block.basedrum", 0.61F, 0.5F), 0.01);
        assertEquals(-1, GardenText.leaf("block.note_block.harp", 0.61F, 0.5F));
    }

    @Test
    void readsTheGarden() {
        assertEquals("Barn", GardenText.plot(0, 0));
        assertEquals("5", GardenText.plot(-96, -96));
        assertEquals("24", GardenText.plot(239, 239));
        assertNull(GardenText.plot(500, 0));
        int[] corner = GardenText.corner("5");
        assertEquals("5", GardenText.plot(corner[0] + 1, corner[1] + 1));
        assertEquals(new GardenText.Spray("7", "Plant Matter"), GardenText.sprayed("SPRAYONATOR! You sprayed Plot - 7 with 3 Plant Matter!"));
        assertEquals(new GardenText.Spray("6", "Compost"), GardenText.sprayed("SPRAYONATOR! You sprayed Plot - 6 with Compost!"));
        assertEquals(6_020_000, GardenText.stage(List.of("", "Next Stage: 1h 40m 20s")));
        assertEquals("Slug", GardenText.pest("Mushroom").name());
        assertEquals("Moth", GardenText.vinyl("Wings of Harmony Vinyl").name());
        assertEquals(new GardenText.Kill("Locust", "Enchanted Potato", 7), GardenText.killed("You received 7x Enchanted Potato for killing a Locust!"));
        assertNull(GardenText.killed("[VIP] Fulano: You received 7x Enchanted Potato for killing a Locust!"));
        assertEquals("Mutant Nether Wart x9", GardenText.dropped("RARE DROP! Mutant Nether Wart x9 (+134)"));
    }
}
