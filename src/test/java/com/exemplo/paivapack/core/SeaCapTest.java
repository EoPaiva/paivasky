package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class SeaCapTest {
    private final SeaCap cap = new SeaCap();
    /** O que existe perto: o número da entidade e {x, z}. */
    private final Map<Integer, Object[]> world = new TreeMap<>();
    private long now = 1_000_000;
    private double player;

    private void put(int id, String name, double x) { world.put(id, new Object[] {name, x}); }

    private void pass(int times) {
        for (int i = 0; i < times; i++) {
            now += 200;
            world.forEach((id, e) -> { if (Math.abs((double) e[1] - player) < 60) cap.look(id, (String) e[0], (double) e[1], 62, 0, now); });
            cap.end(player, 60, 0, now);
        }
    }

    private void fish(int id, String name) {
        cap.caught(name, 1, 3, 60, 0, now);
        put(id, name, 3.5);
        pass(2);
    }

    @Test
    void onlyYourCatchesCount() {
        for (int i = 0; i < 12; i++) put(i, "Squid", 3);
        pass(10);
        assertEquals(0, cap.count(), "as que já estavam ali são dos outros");
        cap.caught("Squid", 1, 3, 60, 0, now);
        pass(1);
        assertEquals(0, cap.count(), "a sua ainda não nasceu, e as velhas não servem");
        put(50, "Squid", 30);
        put(51, "Sea Walker", 3);
        pass(1);
        assertEquals(0, cap.count(), "longe da boia, ou com outro nome");
        put(52, "Squid", 4);
        pass(1);
        assertEquals(1, cap.count());
        put(53, "Squid", 4);
        pass(1);
        assertEquals(1, cap.count(), "uma fisgada é uma criatura");
    }

    @Test
    void theCreatureMayComeBeforeTheMessageAndInPairs() {
        put(1, "Squid", 3);
        pass(2);
        cap.caught("Squid", 2, 3, 60, 0, now);
        assertEquals(1, cap.count());
        put(2, "Squid", 2);
        pass(1);
        assertEquals(2, cap.count(), "Double Hook");
        cap.caught("Squid", 1, 3, 60, 0, now);
        pass(10);
        put(3, "Squid", 3);
        pass(1);
        assertEquals(2, cap.count(), "tarde demais para ser a da mensagem");
    }

    @Test
    void ringsOnceWhenItGetsThere() {
        for (int i = 1; i <= 9; i++) fish(i, "Squid");
        assertFalse(cap.rings(10, false, now));
        assertTrue(new SeaCap().rings(0, false, now));
        fish(10, "Sea Walker");
        assertEquals(10, cap.count());
        assertTrue(cap.rings(10, false, now));
        fish(11, "Squid");
        assertFalse(cap.rings(10, false, now), "já avisou");
        assertFalse(cap.rings(10, true, now + 4000));
        assertTrue(cap.rings(10, true, now + 5000), "insiste até matar");
        world.remove(1);
        world.remove(2);
        pass(4);
        assertEquals(9, cap.count());
        assertFalse(cap.rings(10, true, now + 20_000));
        fish(12, "Squid");
        assertTrue(cap.rings(10, false, now), "encheu de novo");
    }

    @Test
    void whatIsOutOfSightIsStillAlive() {
        fish(1, "Squid");
        player = 100;
        pass(50);
        assertEquals(1, cap.count(), "você só se afastou");
        world.remove(1);
        player = 10;
        pass(10);
        assertEquals(1, cap.count(), "acabou de voltar: ela ainda pode aparecer");
        pass(20);
        assertEquals(0, cap.count());
        fish(2, "Squid");
        player = 100;
        pass(1900);
        assertEquals(0, cap.count(), "em seis minutos o jogo tira");
    }

    @Test
    void theOnesThatSplitAreStillOne() {
        fish(1, "Magma Slug");
        world.remove(1);
        for (int i = 2; i < 5; i++) put(i, "Baby Magma Slug", 4);
        pass(5);
        assertEquals(1, cap.count());
        world.remove(2);
        world.remove(3);
        pass(5);
        assertEquals(1, cap.count());
        world.remove(4);
        pass(5);
        assertEquals(0, cap.count());
        fish(9, "Magma Slug");
        world.remove(9);
        pass(20);
        assertEquals(0, cap.count(), "morreu sem se dividir");
    }

    @Test
    void anotherLobbyStartsFromZero() {
        fish(1, "Squid");
        cap.clear();
        assertEquals(0, cap.count());
        pass(3);
        assertEquals(0, cap.count());
    }
}
