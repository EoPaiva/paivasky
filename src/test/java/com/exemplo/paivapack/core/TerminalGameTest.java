package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TerminalGameTest {
    private static final List<TerminalGame.Thing> THINGS = IntStream.range(0, 60).mapToObj(i -> new TerminalGame.Thing("item_" + i, (char) ('A' + i % 6) + "coisa " + i)).toList();

    private static TerminalGame game(TerminalGame.Kind kind, int seed) { return new TerminalGame(kind, new Random(seed), THINGS); }

    @Test
    void theHelpSolvesEveryKind() {
        for (TerminalGame.Kind kind : TerminalGame.Kind.values()) for (int seed = 0; seed < 40 && kind != TerminalGame.Kind.MELODY; seed++) {
            TerminalGame g = game(kind, seed);
            assertFalse(g.done(), kind + " já nasceu pronto");
            for (int i = 0; i < 60 && !g.done(); i++) {
                Terminal.Mark m = g.hints().getFirst();
                assertTrue(g.click(m.slot(), m.text().startsWith("-"), 0), kind + " recusou a ajuda");
            }
            assertTrue(g.done(), kind + " não terminou");
            assertEquals(0, g.misses());
        }
    }

    @Test
    void wrongClicksCount() {
        TerminalGame g = game(TerminalGame.Kind.ORDER, 1);
        int second = g.hints().get(1).slot();
        assertFalse(g.click(second, false, 0));
        assertFalse(g.click(0, false, 0));
        assertFalse(g.click(-1, false, 0));
        assertEquals(3, g.misses());
        assertEquals(14, g.cells().stream().filter(c -> c.item().startsWith("red")).count());
    }

    @Test
    void melodyIsAboutTime() {
        TerminalGame g = game(TerminalGame.Kind.MELODY, 3);
        for (int lane = 0; lane < 4; lane++) {
            int target = g.cells().subList(1, 6).stream().filter(c -> c.item().startsWith("magenta")).findFirst().orElseThrow().slot() - 1;
            int button = (lane + 1) * 9 + 7;
            assertFalse(g.click(button, false, (target == 0 ? 1 : 0) * 500L));
            g.tick(target * 500L);
            assertEquals("lime_stained_glass_pane", g.cells().get((lane + 1) * 9 + 1 + target).item());
            assertTrue(g.click(button, false, target * 500L));
            g.tick(0);
        }
        assertTrue(g.done());
        assertEquals(4, g.misses());
    }
}
