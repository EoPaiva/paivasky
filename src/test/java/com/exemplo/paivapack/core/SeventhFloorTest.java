package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SeventhFloor.News;
import com.exemplo.paivapack.core.SeventhFloor.What;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeventhFloorTest {
    private final SeventhFloor floor = new SeventhFloor();

    private long left(What what, long now) {
        return floor.timers(now).stream().filter(t -> t.what() == what).mapToLong(SeventhFloor.Timer::left).findFirst().orElse(-1);
    }

    @Test void maxorStartsAndLetsTheCrystalsBack() {
        floor.hear("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!", 100, false);
        assertEquals(83, left(What.START, 100));
        assertEquals(1, left(What.START, 182));
        assertEquals(-1, left(What.START, 183));
        assertEquals(News.STUNNED, floor.hear("[BOSS] Maxor: YOU TRICKED ME!", 300, false));
        assertEquals(34, left(What.CRYSTALS, 300));
    }

    @Test void stormPadRepeatsUntilTheBossFalls() {
        floor.hear("[BOSS] Storm: Pathetic Maxor, just like expected.", 1000, false);
        assertEquals(20, left(What.PAD, 1000));
        assertEquals(1, left(What.PAD, 1019));
        assertEquals(20, left(What.PAD, 1020));
        assertEquals(520, left(What.LIGHTNING, 1000));
        floor.hear("[BOSS] Storm: ENERGY HEED MY CALL!", 1100, false);
        floor.hear("[BOSS] Storm: THUNDER LET ME BE YOUR CATALYST!", 1150, false);
        assertEquals(12, left(What.PILLAR, 1150), "só a primeira fala conta");
        assertEquals(News.CRUSHED, floor.hear("[BOSS] Storm: Oof", 1200, false));
        assertEquals(News.STORM_DOWN, floor.hear("[BOSS] Storm: I should have known that I stood no chance.", 1300, false));
        assertEquals(List.of(new SeventhFloor.Timer(What.TERMINALS, 64)), floor.timers(1300));
    }

    private News step(String who, String what, int done, int all, long now) {
        return floor.hear(who + (what.equals("terminal") ? " activated a " : " completed a ") + what + "! (" + done + "/" + all + ")", now, false);
    }

    @Test void sectionEndsWithTheLastTerminalAndTheGate() {
        floor.hear("[BOSS] Goldor: Who dares trespass into my domain?", 0, false);
        assertEquals(60, left(What.GOLDOR, 0));
        assertEquals(1, floor.section());
        for (int i = 1; i <= 4; i++) step("Ana", "terminal", i, 7, 20 * i);
        step("Bia", "lever", 5, 7, 100);
        step("Bia", "lever", 6, 7, 110);
        assertEquals(4, floor.terminals());
        assertEquals(2, floor.levers());
        assertFalse(floor.device());
        assertEquals(News.SECTION, step("Bia", "device", 7, 7, 200));
        assertTrue(floor.device());
        assertEquals(1, floor.section(), "o portão ainda está de pé");
        assertEquals(News.GATE, floor.hear("The gate has been destroyed!", 240, false));
        assertEquals(2, floor.section());
        assertEquals(5, floor.terminalsAll());
        assertEquals(List.of(240L), floor.took());
        assertEquals(0, floor.terminals());
        assertFalse(floor.gate());
        assertEquals("Ana", floor.work().getFirst().getKey());
        assertEquals(new SeventhFloor.Work(0, 2, 1), floor.work().getLast().getValue());
    }

    @Test void gateMayFallFirst() {
        floor.hear("[BOSS] Goldor: Who dares trespass into my domain?", 0, false);
        step("Ana", "terminal", 1, 7, 10);
        assertEquals(News.GATE, floor.hear("The gate has been destroyed!", 50, false));
        assertTrue(floor.gate());
        assertEquals(1, floor.section());
        step("Ana", "terminal", 7, 7, 90);
        assertEquals(2, floor.section());
        assertEquals(40, floor.sectionTime(130));
        assertEquals(News.CORE, floor.hear("The Core entrance is opening!", 200, false));
        assertEquals(List.of(90L, 110L), floor.took());
        assertEquals(0, floor.section());
        assertTrue(floor.timers(200).isEmpty());
    }

    @Test void deviceOfAnotherSectionDoesNotCount() {
        floor.hear("[BOSS] Goldor: Who dares trespass into my domain?", 0, false);
        step("Ana", "terminal", 1, 7, 10);
        step("Bia", "device", 1, 7, 20);
        assertFalse(floor.device());
        step("Bia", "device", 2, 7, 30);
        assertTrue(floor.device());
    }

    @Test void relicsOnlyInMasterMode() {
        assertEquals(News.NECRON_DOWN, floor.hear("[BOSS] Necron: All this, for nothing...", 10, false));
        assertTrue(floor.timers(10).isEmpty());
        floor.hear("[BOSS] Necron: All this, for nothing...", 10, true);
        assertEquals(61, left(What.RELICS, 10));
        assertArrayEquals(new String[] {"Ana_1", "Red"}, SeventhFloor.relic("Ana_1 picked the Corrupted Red Relic!"));
        assertNull(SeventhFloor.relic("Ana: picked the Corrupted Red Relic!"));
        assertNull(floor.hear("Party > Ana: The Core entrance is opening!", 10, true));
    }

    @Test void ticksAsSeconds() {
        assertEquals("1.25", SeventhFloor.seconds(25));
        assertEquals("0.05", SeventhFloor.seconds(1));
        assertEquals("3.00", SeventhFloor.seconds(60));
    }
}
