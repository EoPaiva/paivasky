package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.BlazeWatch.Seen;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BlazeWatchTest {
    private static Seen blaze(int id, long health, double y) { return new Seen(id, id - 1, true, "[Lv15] Blaze " + health + "/" + health + "❤", y); }

    private static List<Long> health(BlazeWatch w) { return w.order().stream().map(id -> w.health(id)).toList(); }

    @Test
    void theRoomDecidesTheSide() {
        BlazeWatch tower = new BlazeWatch();
        tower.look(List.of(blaze(10, 900, 75), blaze(20, 300, 90), blaze(30, 600, 112)));
        assertEquals(List.of(300L, 600L, 900L), health(tower));
        BlazeWatch well = new BlazeWatch();
        well.look(List.of(blaze(10, 900, 25), blaze(20, 300, 40), blaze(30, 600, 60)));
        assertEquals(List.of(900L, 600L, 300L), health(well));
    }

    /** O corpo some antes do nome, e o nome fica um instante com a vida antiga: quem morreu não volta a ser o da vez. */
    @Test
    void theDeadNeverComeBack() {
        BlazeWatch w = new BlazeWatch();
        w.look(List.of(blaze(10, 300, 75), blaze(20, 600, 90)));
        w.look(List.of(new Seen(10, 9, false, "[Lv15] Blaze 300/300❤", 75), blaze(20, 600, 90)));
        assertEquals(List.of(600L), health(w));
        for (int i = 0; i < 30; i++) w.look(List.of(new Seen(10, 0, false, "[Lv15] Blaze 300/300❤", 75), blaze(20, 600, 90)));
        assertEquals(List.of(600L), health(w));
    }

    /** O corpo pode sumir sem a animação de morte. */
    @Test
    void aNameWithoutItsBodyIsNotATarget() {
        BlazeWatch w = new BlazeWatch();
        w.look(List.of(blaze(10, 300, 75), blaze(20, 600, 90)));
        for (int i = 0; i < 5; i++) w.look(List.of(new Seen(10, 0, false, "[Lv15] Blaze 300/300❤", 75), blaze(20, 600, 90)));
        assertEquals(List.of(600L), health(w));
        w.look(List.of(blaze(10, 300, 75), blaze(20, 600, 90)));
        assertEquals(List.of(300L, 600L), health(w), "só tinha saído de perto");
    }

    /** Do alto do poço só os de cima chegaram: a altura deles enganaria, a sala não. */
    @Test
    void theNameOfTheRoomWinsOverTheHeights() {
        BlazeWatch well = new BlazeWatch(true);
        well.look(List.of(blaze(10, 300, 75), blaze(20, 600, 80)));
        assertEquals(List.of(600L, 300L), health(well));
        assertEquals(2, well.seen());
    }

    @Test
    void waitsUntilAllArrived() {
        BlazeWatch w = new BlazeWatch();
        w.look(List.of(blaze(20, 600, 90)));
        assertFalse(w.settled());
        for (int i = 0; i < BlazeWatch.CALM; i++) w.look(List.of(blaze(20, 600, 90)));
        assertTrue(w.settled());
        w.look(List.of(blaze(20, 600, 90), blaze(10, 300, 75)));
        assertFalse(w.settled(), "chegou mais um: a ordem mudou");
        for (int i = 0; i < BlazeWatch.CALM; i++) w.look(List.of(blaze(20, 600, 90)));
        assertTrue(w.settled(), "morrer um não faz esperar");
    }

    /** Dez blazes de vida e altura ao acaso, nomes que atrasam e corpos que somem: o apontado é sempre o certo. */
    @Test
    void neverPointsAtTheWrongOne() {
        Random r = new Random(7);
        for (int run = 0; run < 500; run++) {
            boolean well = r.nextBoolean();
            List<Seen> all = new ArrayList<>();
            for (int i = 0; i < 10; i++) all.add(blaze(100 + 2 * i, 1000 + r.nextInt(900) * 10 + i, (well ? 20 : 71) + r.nextDouble() * 45));
            BlazeWatch w = new BlazeWatch();
            List<Seen> ghosts = new ArrayList<>();
            while (!all.isEmpty()) {
                List<Seen> now = new ArrayList<>(all);
                now.addAll(ghosts);
                w.look(now);
                Seen next = all.getFirst();
                for (Seen s : all) if (well == (BlazeOrder.health(s.name()) > BlazeOrder.health(next.name()))) next = s;
                assertEquals(next.stand(), w.order().getFirst(), "corrida " + run);
                all.remove(next);
                boolean animated = r.nextBoolean();
                if (animated) w.look(plus(all, new Seen(next.stand(), next.body(), false, next.name(), next.y())));
                Seen ghost = new Seen(next.stand(), 0, false, next.name(), next.y());
                for (int i = 0; !animated && i < BlazeWatch.GONE; i++) w.look(plus(all, ghost));
                if (r.nextBoolean()) ghosts.add(ghost);
            }
        }
    }

    private static List<Seen> plus(List<Seen> all, Seen one) {
        List<Seen> now = new ArrayList<>(all);
        now.add(one);
        return now;
    }
}
