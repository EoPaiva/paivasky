package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.TabInfo.Commission;
import java.util.List;
import org.junit.jupiter.api.Test;

class MineGuideTest {
    private static final MineMap MAP = MineMap.load();
    private final MineGuide guide = new MineGuide(MAP);

    private static Commission of(String name) { return new Commission(name, 0.2); }

    @Test void everyCommissionWithAPlaceHasPoints() {
        for (String area : List.of("Lava Springs", "Cliffside Veins", "Rampart's Quarry", "Upper Mines", "Royal Mines")) for (String ore : List.of(" Mithril", " Titanium")) {
            assertFalse(MAP.goals(area + ore).isEmpty(), area + ore);
        }
        for (String c : List.of("Goblin Slayer", "Glacite Walker Slayer", "Treasure Hoarder Puncher", "Mithril Miner", "Titanium Miner", "Tungsten Collector", "Umber Collector")) {
            assertFalse(MAP.goals(c).isEmpty(), c);
        }
        for (String gem : List.of("Ruby", "Amber", "Sapphire", "Jade", "Amethyst", "Topaz", "Onyx", "Peridot", "Citrine", "Aquamarine")) {
            assertFalse(MAP.goals(gem + " Gemstone Collector").isEmpty(), gem);
        }
        for (String none : List.of("Goblin Raid", "Lucky Raffle", "2x Mithril Powder Collector", "Star Sentry Puncher")) assertTrue(MAP.goals(none).isEmpty(), none);
        assertEquals(8, MAP.emissaries().size());
    }

    /** Do começo da ilha se chega a todos os lugares, também aos túneis de gelo, sempre por passos curtos. */
    @Test void everyPlaceIsReachableOnFoot() {
        MineMap.Reach reach = MAP.from(-48.5, 200, -121.5);
        for (String c : List.of("Lava Springs Mithril", "Cliffside Veins Titanium", "Rampart's Quarry Mithril", "Upper Mines Titanium", "Royal Mines Mithril",
                "Goblin Slayer", "Glacite Walker Slayer", "Ruby Gemstone Collector", "Umber Collector")) {
            MineMap.Way way = reach.to(MAP.goals(c));
            assertNotNull(way, c);
            assertTrue(way.points().size() > 5, c);
        }
    }

    @Test void theWayStartsAtThePlayerAndEndsAtTheVein() {
        MineMap.Way way = MAP.from(-48.5, 200, -121.5).to(MAP.goals("Upper Mines Mithril"));
        assertEquals(-48.5, way.points().getFirst()[0]);
        assertEquals(MAP.floor(way.goal())[0] + 0.5, way.points().getLast()[0]);
    }

    @Test void keepsTheSameCommissionOnTheWay() {
        List<Commission> two = List.of(of("Upper Mines Mithril"), of("Royal Mines Titanium"));
        MineGuide.Target first = guide.choose(two, true, -48.5, 200, -121.5);
        double[] half = first.way().points().get(first.way().points().size() / 2);
        assertEquals(first.name(), guide.choose(two, true, half[0], half[1], half[2]).name());
    }

    @Test void quietAtTheVeinAndBackAfterLeavingIt() {
        List<Commission> one = List.of(of("Upper Mines Mithril"));
        MineGuide.Target t = guide.choose(one, true, -48.5, 200, -121.5);
        int[] vein = MAP.floor(t.way().goal());
        assertNull(guide.choose(one, true, vein[0], vein[1], vein[2]));
        assertNotNull(guide.choose(one, true, -48.5, 200, -121.5));
    }

    @Test void aFinishedCommissionGoesToAnEmissary() {
        List<Commission> done = List.of(new Commission("Goblin Slayer", 1), of("Goblin Raid"));
        MineGuide.Target t = guide.choose(done, true, -48.5, 200, -121.5);
        assertTrue(t.hand());
        assertTrue(t.name().startsWith("Emissary "), t.name());
        assertNull(guide.choose(done, false, -48.5, 200, -121.5), "com o pombo real não precisa andar");
    }

    @Test void nothingToDo() { assertNull(guide.choose(List.of(of("Goblin Raid")), true, 0, 200, 0)); }

    /** Minerar em qualquer lugar não pode esconder a comissão que pede para andar. */
    @Test void anywhereCommissionsComeLast() {
        assertEquals("Royal Mines Titanium", guide.choose(List.of(of("Mithril Miner"), of("Royal Mines Titanium")), true, -48.5, 200, -121.5).name());
        assertEquals("Mithril Miner", new MineGuide(MAP).choose(List.of(of("Mithril Miner")), true, -48.5, 200, -121.5).name());
    }

    @Test void tellsTheWarpThatSavesTheWalk() {
        assertEquals("/warp base", guide.choose(List.of(of("Umber Collector")), true, -48.5, 200, -121.5).warp());
        assertEquals("/warp mines", new MineGuide(MAP).choose(List.of(of("Upper Mines Mithril")), true, 0.5, 128, 230).warp());
        assertEquals("", new MineGuide(MAP).choose(List.of(of("Upper Mines Mithril")), true, -48.5, 200, -121.5).warp());
    }

    /** Ele fica perto de onde se chega na ilha e teleporta até o evento. */
    @Test void garryIsTheShortWayToAnEvent() {
        List<Integer> reserve = MAP.area("Far Reserve");
        assertEquals(MineGuide.GARRY, guide.visit("Raffle: Far Reserve", reserve, true, false, -48.5, 200, -121.5).name());
        MineGuide.Target alone = guide.visit("Powder Ghast: Far Reserve", reserve, false, false, -48.5, 200, -121.5);
        assertEquals("Powder Ghast: Far Reserve", alone.name());
        int[] end = MAP.floor(alone.way().goal());
        assertTrue(reserve.contains(alone.way().goal()));
        assertNull(guide.visit("Powder Ghast: Far Reserve", reserve, false, false, end[0], end[1], end[2]), "já chegou");
        assertNull(guide.visit("Raffle: Far Reserve", reserve, true, true, -48.5, 200, -121.5), "o jogo diz que já está lá");
        assertNull(guide.visit("Raffle: New Cave", MAP.area("New Cave"), true, false, -48.5, 200, -121.5));
    }

    /** De longe do Garry, vale voltar para o começo da ilha; de perto do evento, vale andar. */
    @Test void fromFarAwayTheWarpHelpsAndFromCloseItIsBetterToWalk() {
        List<Integer> palace = MAP.area("Royal Palace");
        int[] cave = MAP.floor(MAP.goals("Umber Collector").getFirst());
        MineGuide.Target far = guide.visit("Raffle: Royal Palace", palace, true, false, cave[0], cave[1], cave[2]);
        assertEquals(MineGuide.GARRY, far.name());
        assertEquals("/warp mines", far.warp());
        int[] bridge = MAP.floor(MAP.area("Palace Bridge").getFirst());
        assertEquals("Raffle: Royal Palace", guide.visit("Raffle: Royal Palace", palace, true, false, bridge[0], bridge[1], bridge[2]).name());
    }

    @Test void theNextVeinWithTheSameNameIsAnotherPlace() {
        List<Integer> umber = MAP.veins("Umber");
        int one = umber.getFirst();
        int[] at = MAP.floor(one);
        int near = umber.stream().filter(v -> v != one).min(java.util.Comparator.comparingDouble(v -> MAP.straight(List.of(v), at[0], at[1], at[2]))).get();
        assertNull(guide.visit("Umber", List.of(one), false, false, at[0], at[1], at[2]), "minerando");
        assertNotNull(guide.visit("Umber", List.of(near), false, false, at[0], at[1], at[2]), "o próximo está perto, e a linha tem de aparecer");
    }
}
