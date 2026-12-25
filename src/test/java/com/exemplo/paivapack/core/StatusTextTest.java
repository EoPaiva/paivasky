package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.StatusText.Vitals;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatusTextTest {
    @Test void readsBothIconSets() {
        Vitals v = new Vitals(1234, 2000, 500, 300, 800, 0);
        assertEquals(v, StatusText.vitals("1,234/2,000❤     500❈ Defense     300/800✎ Mana", null));
        assertEquals(v, StatusText.vitals(Legacy.strip("1,234/2,000\uE010     500\uE008 Defense     300/800\uE003 Mana"), null));
        assertEquals(7404, v.effective());
        assertNull(StatusText.vitals("+5 Farming (10/100)", null));
    }

    @Test void keepsManaWhileAnAbilityShows() {
        Vitals before = new Vitals(100, 100, 50, 300, 800, 0);
        assertEquals(new Vitals(90, 100, 50, 300, 800, 0), StatusText.vitals("90/100❤     -50 Mana (Instant Transmission)", before));
    }

    @Test void overflowAndCuts() {
        String bar = "90/100❤+5▂     20❈ Defense     10/20✎ 30ʬ     5/9 Secrets";
        assertEquals(30, StatusText.vitals(bar, null).extra());
        StringBuilder left = new StringBuilder(bar);
        for (int[] cut : StatusText.shown(bar).reversed()) left.delete(cut[0], cut[1]);
        assertEquals("5/9 Secrets", left.toString().strip());
    }

    @Test void damage() {
        assertEquals("✧1.2M✧", StatusText.damage("✧1,234,567✧"));
        assertEquals("12.3k", StatusText.damage("12,345"));
        assertNull(StatusText.damage("999"));
        assertNull(StatusText.damage("[Lv100] Zombie 10/20❤"));
        assertTrue(StatusText.critical("✯500✯"));
        assertFalse(StatusText.critical("500"));
        assertNull(StatusText.critical("Zealot"));
    }

    @Test void buffs() {
        List<String> footer = List.of("", "Active Effects", "You have a God Potion active! 12 Hours", "", "Cookie Buff", "3d 5h", "");
        assertEquals("12 Hours", StatusText.godPotion(footer));
        assertEquals("3d 5h", StatusText.cookie(footer));
        assertEquals("", StatusText.cookie(List.of("Cookie Buff", "Not active! Obtain booster cookies from the community")));
        assertNull(StatusText.cookie(List.of()));
        assertTrue(StatusText.cake("Yum! You gain +10❤ Health for 48 hours!"));
        assertTrue(StatusText.quiver("You only have 50 Flint Arrows left in your Quiver!"));
        assertEquals("Bee", StatusText.grown("Your Bee leveled up to level 100!"));
        assertNull(StatusText.grown("Your Bee leveled up to level 99!"));
        assertNull(StatusText.grown("Your Golden Dragon leveled up to level 100!"));
        assertEquals("Golden Dragon", StatusText.grown("Your Golden Dragon leveled up to level 200!"));
        assertNull(StatusText.grown("[MVP+] Ana: Your Bee leveled up to level 100!"));
        assertTrue(StatusText.jerry("§b ☺ §eThere is a §aGreen Jerry§e!"));
        assertFalse(StatusText.jerry("[MVP+] Ana: Jerry"));
        assertEquals(new StatusText.Arrows("Flint Arrow", 2880), StatusText.arrows(List.of("x", "Active Arrow: Flint Arrow (2,880)")));
    }
}
