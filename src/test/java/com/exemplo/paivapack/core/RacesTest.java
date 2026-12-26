package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Races.Event;
import com.exemplo.paivapack.core.Races.Track;
import com.exemplo.paivapack.core.Races.Way;
import java.util.List;
import org.junit.jupiter.api.Test;

class RacesTest {
    @Test
    void hearsEachRace() {
        assertEquals(new Races.Word("THE END", Event.STARTED, 0), Races.hear("THE END RACE Race started! Good luck!"));
        assertEquals(new Races.Word("WOODS", Event.FINISHED, 31_520), Races.hear("WOODS RACING Race finished in 00:31.520!"));
        assertEquals(new Races.Word("GIANT MUSHROOM", Event.FINISHED, 92_794), Races.hear("GIANT MUSHROOM RACE Race finished in 01:32.794! PERSONAL BEST!"));
        assertEquals(new Races.Word("WOODS", Event.FINISHED, 18_400), Races.hear("WOODS RACING Race finished in 00:18.4!"));
        assertEquals(new Races.Word("CRYSTAL CORE", Event.CANCELLED, 0), Races.hear("CRYSTAL CORE RACE Race cancelled! You left the racing area!"));
        assertNull(Races.hear("[MVP+] Ana: WOODS RACING Race started! Good luck!"));
        assertNull(Races.hear("Party > Ana: THE END RACE Race started! Good luck!"));
        assertNull(Races.hear("Race started!"));
    }

    @Test
    void readyWaysOfTheDungeonHub() {
        for (String race : List.of("CRYSTAL CORE", "GIANT MUSHROOM", "PRECURSOR RUINS")) {
            Way way = Races.ready(race);
            assertTrue(way.size() > 40, race);
            assertEquals(86.1, way.point(0)[1], 1e-6, "os pés ficam em cima do bloco");
        }
        assertEquals(-136.5, Races.ready("PRECURSOR RUINS").point(Races.ready("PRECURSOR RUINS").size() - 1)[0], 1e-6);
        assertNull(Races.ready("CHICKEN"));
        assertEquals(List.of(), Races.marks("CHICKEN"));
    }

    private static double away(double[] a, double[] b) { return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2)); }

    /** Quem corre a rota inteira, meio bloco por tique, sempre vê o trecho em que está. */
    private static void run(Way way, String race) {
        int at = 0;
        for (int i = 0; i + 1 < way.size(); i++) {
            double[] a = way.point(i), b = way.point(i + 1);
            assertTrue(away(a, b) <= 2.01, race + ": buraco no ponto " + i);
            for (double d = 0; d < 1; d += 0.25) {
                at = way.near(at, a[0] + (b[0] - a[0]) * d, a[1] + (b[1] - a[1]) * d, a[2] + (b[2] - a[2]) * d);
                assertTrue(away(way.point(at), a) < 6, race + ": no ponto " + i + " o guia estava no " + at);
            }
        }
        assertTrue(at >= way.size() - 2, race + ": não chegou ao fim, parou no " + at + " de " + way.size());
    }

    @Test
    void readyWaysThereAndBack() {
        for (String race : List.of("WOODS", "THE END")) {
            Way way = Races.ready(race);
            List<double[]> marks = Races.marks(race);
            assertTrue(away(way.point(0), marks.getLast()) < 2.5, race + " começa na largada");
            assertTrue(away(way.point(way.size() - 1), marks.getLast()) < 2.5, race + " termina na largada");
            int turn = 0;
            for (int i = 0; i < way.size(); i++) if (away(way.point(i), marks.getFirst()) < away(way.point(turn), marks.getFirst())) turn = i;
            assertTrue(away(way.point(turn), marks.getFirst()) < 2.5 && turn > way.size() / 3 && turn < way.size() * 2 / 3, race + " passa pela volta no meio");
        }
    }

    @Test
    void theGuideFollowsWhoRunsEveryReadyWay() {
        for (String race : List.of("CRYSTAL CORE", "GIANT MUSHROOM", "PRECURSOR RUINS", "WOODS", "THE END", "RIFT")) run(Races.ready(race), race);
        assertEquals("RIFT", Races.hear("RIFT RACING Race started! Good luck!").race());
    }

    private static Track straight(int ticks, double each) {
        Track t = new Track();
        for (int i = 0; i <= ticks; i++) t.step(i * each, 70, 0);
        return t;
    }

    @Test
    void theWayAhead() {
        Way way = Way.of(straight(400, 0.5).finish().ghost());
        assertEquals(0, way.near(0, 0, 70, 0));
        int at = way.near(0, 20, 70, 1);
        assertEquals(20, way.point(at)[0], 1.01);
        assertEquals(40, way.tick(at), 4);
        List<double[]> ahead = way.ahead(at, 30);
        assertEquals(20, ahead.getFirst()[0], 1.01);
        assertEquals(50, ahead.getLast()[0], 2.1);
        assertEquals(at, way.near(at, 21, 120, 60), "longe do caminho, espera ele voltar");
        assertEquals(150, way.point(way.near(at, 150, 70, 0))[0], 2.1, "atalho: continua de onde ele voltou");
    }

    @Test
    void goingAndComingBackByTheSamePath() {
        Track t = new Track();
        for (int i = 0; i <= 600; i++) t.step(i <= 300 ? i * 0.5 : (600 - i) * 0.5, 70, 0);
        Races.Result r = t.finish();
        assertTrue(r.back());
        assertFalse(r.jumps());
        Way way = Way.of(r.ghost());
        assertEquals(60, way.point(way.near(0, 60, 70, 0))[0], 1.1);
        assertTrue(way.tick(way.near(0, 60, 70, 0)) < 300, "na ida, é o trecho da ida");
    }

    @Test
    void theWayBackNextToTheWayThere() {
        Track t = new Track();
        for (int i = 0; i <= 600; i++) t.step(i <= 300 ? i * 0.5 : (600 - i) * 0.5, 70, i <= 300 ? 0 : 1);
        Way way = Way.of(t.finish().ghost());
        int at = way.near(0, 20, 70, 0);
        assertTrue(way.tick(way.near(at, 30, 70, 1)) < 300, "um passo para o lado não pula para a volta");
    }

    @Test
    void theTeleportAtTheEndIsNotPartOfTheRace() {
        Track t = straight(200, 0.5);
        for (int i = 0; i < 5; i++) t.step(0, 70, 0);
        Races.Result r = t.finish();
        assertFalse(r.back(), "o jogo levou ele de volta, ele não voltou");
        assertFalse(r.jumps());
        Way way = Way.of(r.ghost());
        assertEquals(100, way.point(way.size() - 1)[0], 2.1);
    }

    @Test
    void teleportingItemsMakeAnotherRecord() {
        Track t = new Track();
        for (int i = 0; i <= 200; i++) t.step(i * 0.5 + (i > 100 ? 8 : 0), 70, 0);
        assertTrue(t.finish().jumps());
        assertFalse(straight(200, 1.6).finish().jumps(), "correr com 500 de velocidade não é teletransporte");
    }

    @Test
    void anEndlessRaceIsNotKept() {
        Track t = straight(Ghost.LONGEST + 5, 0.01);
        assertNull(t.finish());
        assertNull(new Track().finish());
    }

    @Test
    void files() {
        assertEquals("the-end-0", Races.file("THE END", 0));
        assertEquals("giant-mushroom-3", Races.file("GIANT MUSHROOM", 3));
        assertEquals("Giant Mushroom", Races.name("GIANT MUSHROOM"));
        assertEquals("0:31.5", Races.time(31_520));
        assertEquals("1:02.0", Races.time(62_049));
    }
}
