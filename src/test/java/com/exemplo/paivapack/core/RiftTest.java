package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RiftTest {
    @Test void bar() {
        assertEquals(684, RiftText.time("11m24s\uE020 Left     30❤     100✎ Mana"));
        assertEquals(684, RiftText.time("11m 24sф Left"));
        assertEquals(40, RiftText.time("40s ф"));
        assertEquals(-1, RiftText.time("2000/2000❤     350❈ Defense"));
        assertArrayEquals(new int[] {4, 2}, RiftText.combo("[⬛⬛⬛⬛⬜ x2 ⬜⬜⬜⬜⬜]"));
        assertNull(RiftText.combo("2000/2000❤"));
    }

    @Test void boardAndItems() {
        assertEquals(137_242, RiftText.motes(List.of("The Rift", " Motes: 137,242")));
        assertEquals(-1, RiftText.motes(List.of("Purse: 3")));
        assertEquals(List.of(1, 5), RiftText.standing(List.of(true, false, true, true, true, false)));
        var crux = RiftText.cruxes(List.of("Crux Talisman", "  3 Shy: 88/100 kills", "  - Volt: 6/10 kills", "  4 Puff: MAXED"));
        assertEquals(3, crux.size());
        assertEquals(new RiftText.Crux("Shy", 88, 100), crux.getFirst());
        assertTrue(crux.getLast().full());
        assertEquals(3, RiftText.stacks("You have 3 Grubber Stacks! These grant you"));
        assertEquals(11.5, RiftText.price(10, 3), 1e-9);
    }

    @Test void chat() {
        assertEquals("JustFired", RiftText.punched("PUNCHCARD! You punched [VIP] JustFired and both regained +25\uE020 Rift Time!"));
        assertEquals("real_Dream", RiftText.punched("PUNCHCARD! You punched real_Dream and both regained +25ф Rift Time!"));
        assertEquals(2250, RiftText.arena("⚠ Get back in the arena or you will DIE!!! ⚠"));
        assertEquals("Bac", RiftText.grows("Ba is growing into Bac!"));
        assertEquals("RED", RiftText.terminal("You've set the color of this terminal to RED!"));
        assertEquals(36_539, RiftText.race("RIFT RACING Race finished in 00:36.539!"));
        assertEquals(32_794, RiftText.race("RIFT RACING Race finished in 00:32.794! PERSONAL BEST!"));
        assertTrue(RiftText.shy("Eek!"));
    }

    @Test void kloon() {
        List<String> names = new ArrayList<>(java.util.Collections.nCopies(54, "x"));
        List<String> answers = List.of("aa", "bb", "cc", "dd", "ee");
        names.set(11, "aa"); // linha 0 já certa
        names.set(20, "bb"); // linha 1: o certo ainda está em outra coluna
        var marks = RiftText.hack(names, answers);
        assertArrayEquals(new int[] {11, 1}, marks.getFirst());
        assertArrayEquals(new int[] {21, 0}, marks.get(1));
        assertArrayEquals(new int[] {20, 2}, marks.get(2));
        assertEquals("RED", RiftText.nearest(-68, 65, -62, 8).color());
        assertNull(RiftText.nearest(0, 65, 0, 8));
    }

    @Test void snake() {
        LapisSnake s = new LapisSnake();
        for (int i = 0; i < 4; i++) s.appeared(new LapisSnake.Block(i, 0, 0), i * 100);
        s.appeared(new LapisSnake.Block(50, 0, 0), 400);
        assertEquals(2, s.all().size());
        var first = s.all().getFirst();
        assertEquals(3, first.head().x());
        assertFalse(first.calm(9000), "ainda nascendo");
        s.vanished(new LapisSnake.Block(0, 0, 0));
        assertTrue(first.calm(9000));
        assertEquals(1, first.tail().x());
        s.vanished(new LapisSnake.Block(50, 0, 0));
        assertEquals(1, s.all().size());
    }

    @Test void places() {
        assertEquals(81, Places.souls("Hub").size());
        assertEquals(List.of(), Places.souls("The Rift"));
        assertTrue(Places.mirror().size() > 150);
    }
}
