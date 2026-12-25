package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Burrows.Kind;
import com.exemplo.paivapack.core.Burrows.Point;
import com.exemplo.paivapack.core.Burrows.Spot;
import java.util.List;
import org.junit.jupiter.api.Test;

class DianaTest {
    /** Uma flecha no chão, de base em direção a um bloco. */
    private static void arrow(Burrows b, Point base, Spot target) {
        Point way = new Point(target.x() + 0.5 - base.x(), target.y() + 2 - base.y(), target.z() + 0.5 - base.z());
        double size = Math.sqrt(way.x() * way.x() + way.y() * way.y() + way.z() * way.z());
        Point d = new Point(way.x() / size, way.y() / size, way.z() / size);
        for (int i = 0; i < 20; i++) b.arrow(new Point(base.x() + d.x() * i * 0.1, base.y() + d.y() * i * 0.1, base.z() + d.z() * i * 0.1), 0, 117, s -> true);
        b.arrow(new Point(base.x() + d.x() * 1.8 + 0.1, base.y() + d.y() * 1.8, base.z() + d.z() * 1.8 + 0.05), 0, 117, s -> true);
    }

    @Test void eachChainKeepsItsOwnGuess() {
        Burrows b = new Burrows();
        Spot one = new Spot(43, 76, -88);
        Spot two = new Spot(-51, 73, 37);
        arrow(b, new Point(0.5, 72, 0.5), one);
        arrow(b, new Point(5.5, 72, -10.5), two);
        assertEquals(List.of(one, two), b.guesses());
        b.dug(new Spot(44, 76, -88));
        assertEquals(List.of(two), b.guesses());
    }

    @Test void theRealBurrowTakesTheGuessPlace() {
        Burrows b = new Burrows();
        Spot at = new Spot(43, 76, -88);
        arrow(b, new Point(0.5, 72, 0.5), at);
        b.trace(at, null, 0);
        b.trace(at, Kind.MOB, 0);
        assertTrue(b.guesses().isEmpty());
        assertEquals(1, b.seen().size());
    }

    @Test void aWrongGuessGoesAwayOnceChecked() {
        Burrows b = new Burrows();
        arrow(b, new Point(0.5, 72, 0.5), new Spot(43, 76, -88));
        b.doubt(0, s -> true);
        b.doubt(3000, s -> false); // saiu de perto: a contagem recomeça
        b.doubt(5000, s -> true);
        b.doubt(8000, s -> true);
        assertEquals(1, b.guesses().size());
        b.doubt(9100, s -> true);
        assertTrue(b.guesses().isEmpty());
        assertNull(b.guess());
    }

    @Test void theWarpHasToBeWorthIt() {
        assertEquals("castle", HubWarps.best(0, 70, 0, -240, 90, 60, w -> false));
        assertEquals("crypt", HubWarps.best(100, 70, 100, -170, 62, -120, w -> false));
        assertNull(HubWarps.best(0, 70, 0, 30, 70, 30, w -> false), "perto demais");
        assertNull(HubWarps.best(-240, 90, 0, -240, 90, 65, w -> false), "a viagem não poupa nada");
        assertNotEquals("castle", HubWarps.best(100, 70, 100, -240, 90, 60, w -> w.equals("castle")));
    }

    @Test void theSphinxGetsItsAnswer() {
        Sphinx s = new Sphinx();
        assertNull(s.hear("Which of these is NOT a pet?", 0));
        assertNull(s.hear("   A) Bee", 10));
        assertEquals(new Sphinx.Answer(1, "Slime"), s.hear("   B) Slime", 20));
        assertNull(s.hear("   B) Slime", 30));
        assertNull(s.hear("[MVP+] Bob: how do I kill pests?", 40));
        assertNull(s.hear("   C) Sprayonator", 50));
    }
}
