package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MineEvents.Event;
import com.exemplo.paivapack.core.MineEvents.Kind;
import java.util.List;
import org.junit.jupiter.api.Test;

class MineEventsTest {
    private static final MineMap MAP = MineMap.load();
    private final MineEvents events = new MineEvents(MAP::place);

    @Test void theBarTellsEventPlaceAndTime() {
        events.bar("EVENT RAFFLE ACTIVE IN ROYAL PALACE for 02:10", 0);
        Event e = events.main();
        assertEquals(Kind.RAFFLE, e.kind());
        assertEquals("Royal Palace", e.place());
        assertEquals(130_000, e.left(0));
        events.bar("EVENT RAFFLE ACTIVE IN ROYAL PALACE for 02:09", 400);
        assertEquals(130_000, events.main().until(), "um segundo de diferença não faz o relógio pular");
        events.bar("EVENT RAFFLE ACTIVE IN ROYAL PALACE for 00:30", 1000);
        assertEquals(31_000, events.main().until());
        assertTrue(events.now(7000).isEmpty(), "a barra sumiu");
    }

    @Test void passiveEventsHaveNoPlace() {
        events.bar("PASSIVE EVENT 2X POWDER RUNNING FOR 14:59", 0);
        assertEquals(new Event(Kind.POWDER, "", 0, 899_000), events.main());
        events.bar("PASSIVE EVENT BETTER TOGETHER RUNNING FOR 45s", 0);
        assertEquals(Kind.TOGETHER, events.main().kind());
        assertEquals(1, events.now(0).size());
        for (String other : List.of("Wither", "EVENT SLAYER QUEST ACTIVE IN HUB for 1:00", "EVENT RAFFLE ACTIVE IN FAR RESERVE for soon")) events.bar(other, 0);
        assertEquals(Kind.TOGETHER, events.main().kind());
    }

    @Test void readsClocks() {
        assertEquals(272, MineEvents.seconds("4:32"));
        assertEquals(3723, MineEvents.seconds("1:02:03"));
        assertEquals(720, MineEvents.seconds("12m"));
        assertEquals(45, MineEvents.seconds("45s"));
        assertEquals(-1, MineEvents.seconds("soon"));
    }

    /** As linhas do chat, como na wiki. */
    @Test void theChatTellsTheRaid() {
        assertEquals(Kind.RAID, MineEvents.soon("⚑ The Goblin Raid event starts in 20 seconds!\nClick here to teleport to Garry and prepare!"));
        assertNull(MineEvents.soon("[VIP] Ana: The Goblin Raid event starts now"));
        events.hear("                    GOBLIN RAID STARTED!", 0);
        assertTrue(events.fresh(50).isEmpty(), "ainda falta o lugar");
        events.hear("                       Mining Event", 50);
        events.hear("               Kill all 500 goblins to win!", 50);
        events.hear("            Go to The Forge (or talk to Garry)", 60);
        assertEquals(List.of(new Event(Kind.RAID, "The Forge", 0, 300_000)), events.fresh(100));
        assertTrue(events.fresh(200).isEmpty(), "anuncia uma vez só");
        assertEquals(Kind.RAID, events.hear("                    GOBLIN RAID ENDED!", 100_000));
        assertNull(events.main());
        assertNull(events.hear("                    GOBLIN RAID ENDED!", 100_100));
    }

    @Test void theChatTellsTheGourmandInOneMessage() {
        events.hear("----\n          MITHRIL GOURMAND STARTED!\n   Active Mining Event\n\n   Don Expresso wants some Tasty Mithril from the Upper Mines.\n"
                + "   Bring 100-200 Tasty Mithril to him at the Dwarven Village!\n   Go to Upper Mines (or talk to Garry)", 0);
        assertEquals("Upper Mines", events.main().place());
        events.hear("Don Expresso is leaving in 1 minute! Make sure to feed him everything you have before he leaves!", 200_000);
        assertEquals(260_000, events.main().until());
    }

    @Test void playersCannotStartAnEvent() {
        events.hear("[VIP] Ana: RAFFLE STARTED!", 0);
        events.hear("Party > Ana: GOBLIN RAID STARTED!", 0);
        assertNull(events.main());
    }

    @Test void starsAndGhastsComeAlongsideTheMainEvent() {
        events.hear("      RAFFLE STARTED!", 0);
        events.hear("✯ A Fallen Star has crashed at Royal Mines! Nearby ore and Powder drops are amplified!", 10);
        events.hear("The sound of pickaxes clashing against the rock has attracted the attention of the POWDER GHAST!\nFind the Powder Ghast near the Rampart's Quarry!", 20);
        assertEquals("Royal Mines", events.get(Kind.STAR).place());
        assertEquals("Rampart's Quarry", events.get(Kind.GHAST).place());
        assertEquals(Kind.RAFFLE, events.main().kind());
        assertEquals(3, events.now(30).size());
        events.seen(Kind.GHAST, 59_000);
        assertNotNull(events.get(Kind.GHAST));
        assertEquals(74_000, events.get(Kind.GHAST).until());
        assertEquals(2, events.now(80_000).size());
    }

    @Test void theBoardCounts() {
        assertEquals(new MineEvents.Progress(12, -1, false), MineEvents.progress(List.of("Event: RAFFLE", "Tickets: 12 (4.1%)", "Pool: 291")));
        assertEquals(new MineEvents.Progress(7, 1204, false), MineEvents.progress(List.of("Remaining: 1,204 goblins", "Your kills: 7 ☠ (+1)")));
        assertEquals(new MineEvents.Progress(33, 0, true), MineEvents.progress(List.of("Remaining: FULL", "Your Tasty Mithril: 33")));
        assertEquals(new MineEvents.Progress(-1, -1, false), MineEvents.progress(List.of("Dwarven Mines")));
    }

    @Test void deliversAtTheEndWithTimeToWalk() {
        Event e = new Event(Kind.GOURMAND, "Upper Mines", 0, 600_000);
        assertFalse(MineEvents.deliver(e, 40, 300, 400_000));
        assertTrue(MineEvents.deliver(e, 40, 300, 490_000));
        assertFalse(MineEvents.deliver(e, 0, 300, 590_000));
    }

    /** Os dois inícios são os que a wiki usa no relógio dela. */
    @Test void theWeatherRunsOnTheRealClock() {
        long mist = 1_767_267_300_000L;
        assertEquals(new SkyTime.Weather(true, true, 1_200_000), SkyTime.weather(mist));
        assertEquals(new SkyTime.Weather(false, false, 2_400_000), SkyTime.weather(mist + 1_200_000));
        assertEquals(new SkyTime.Weather(true, false, 1_200_000), SkyTime.weather(1_767_270_900_000L));
        assertEquals(new SkyTime.Weather(true, false, 600_000), SkyTime.weather(mist + 2 * 3_600_000 + 600_000));
        assertEquals(new SkyTime.Weather(false, true, 1), SkyTime.weather(mist + 3 * 3_600_000 - 1));
        assertEquals(0, SkyTime.mistIn(mist + 5));
        assertEquals(1000, SkyTime.mistIn(mist - 1000));
    }

    @Test void theMapKnowsEveryPlace() {
        for (String place : List.of("Royal Palace", "Divan's Gateway", "Far Reserve", "The Forge", "Royal Mines", "Goblin Burrows", "Upper Mines", "Rampart's Quarry",
                "Great Ice Wall", "Cliffside Veins", "Forge Basin", "Lava Springs")) {
            assertEquals(place, MAP.place(place.toUpperCase()), place);
            assertFalse(MAP.area(place).isEmpty(), place);
        }
        assertEquals("The Forge", MAP.place("Forge"));
        assertEquals("Rampart's Quarry", MAP.place("the Rampart's Quarry"));
        assertEquals("New Cave", MAP.place("NEW CAVE"));
        assertTrue(MAP.area("New Cave").isEmpty());
        for (String who : List.of("Don Expresso", "Old Man Garry", "Star Cult")) assertFalse(MAP.person(who).isEmpty(), who);
    }

    /** Todo lugar que um guia oferece precisa existir no mapa e dar para ir a pé. */
    @Test void everyPlaceInTheGuidesCanBeReached() {
        MineMap.Reach reach = MAP.from(-48.5, 200, -121.5);
        List<MineEventPages.Page> pages = MineEventPages.all();
        for (Kind k : Kind.values()) assertEquals(1, pages.stream().filter(p -> p.kind() == k).count(), k.title);
        for (MineEventPages.Page p : pages) {
            assertFalse(p.steps().isEmpty(), p.id());
            for (String place : p.places()) assertNotNull(reach.to(MAP.area(place)), place);
            if (!p.person().isEmpty()) assertNotNull(reach.to(MAP.person(p.person())), p.person());
        }
    }

    @Test void theDrawingKnowsTheAreaOfEachPoint() {
        String[] regions = MAP.regions();
        List<Integer> ground = MAP.ground(4);
        assertTrue(ground.size() > 700 && ground.size() < 2600, "" + ground.size());
        for (int i : MAP.area("Royal Palace")) assertEquals("Royal Palace", regions[i]);
        for (String place : List.of("Far Reserve", "Goblin Burrows", "Royal Mines", "The Forge")) assertTrue(ground.stream().anyMatch(i -> place.equals(regions[i])), place);
        assertTrue(ground.stream().allMatch(i -> MAP.floor(i)[2] <= 190));
    }

    /** Alguém repetindo a frase no chat não derruba uma estrela. */
    @Test void aPlayerSayingItIsNotAnEvent() {
        events.hear("[MVP+] Fulano: A Fallen Star has crashed at Rampart's Quarry!", 0);
        assertNull(events.get(Kind.STAR));
        events.hear("✯ A Fallen Star has crashed at Rampart's Quarry!", 0);
        assertEquals("Rampart's Quarry", events.get(Kind.STAR).place());
    }
}
