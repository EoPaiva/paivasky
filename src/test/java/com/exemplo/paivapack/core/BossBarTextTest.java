package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BossBarTextTest {
    @Test
    void healthByFloor() {
        assertEquals("6/12", BossBarText.health("The Watcher", "F4", 0.5));
        assertEquals("15/15", BossBarText.health("The Watcher", "M7", 1));
        assertEquals("3/4", BossBarText.health("Thorn", "F4", 0.75));
        assertEquals("6/6", BossBarText.health("Thorn", "M4", 1));
        assertEquals("50M/100M", BossBarText.health("Maxor", "F7", 0.5));
        assertEquals("400M/800M", BossBarText.health("﴾ Maxor ﴿", "M7", 0.5));
        assertEquals("1B/1B", BossBarText.health("Storm", "M7", 1));
        assertEquals("1.2B/1.2B", BossBarText.health("Goldor", "M7", 1));
        assertEquals("250M/1B", BossBarText.health("Necron", "F7", 0.25));
    }

    @Test
    void whoDied() {
        assertEquals(List.of("strong dragon"), BossBarText.dead("                 STRONG DRAGON DOWN!"));
        assertEquals(List.of("barbarian duke x"), BossBarText.dead("BARBARIAN DUKE X DOWN!"));
        assertEquals(List.of("maxor", "storm", "goldor", "necron"), BossBarText.dead("   ☠ Defeated Maxor, Storm, Goldor, and Necron in 05m 01s (NEW RECORD!)"));
        assertEquals(List.of("professor"), BossBarText.dead("☠ Defeated The Professor in 45s"));
        for (String other : List.of("[MVP+] Bia: STRONG DRAGON DOWN!", "Bia: ARACHNE DOWN!", "☬ The Strong Dragon has spawned!", "DOWN!", "")) assertEquals(List.of(), BossBarText.dead(other), other);
    }

    @Test
    void theBarOfWhoDied() {
        assertTrue(BossBarText.of("Strong Dragon", "strong dragon"));
        assertTrue(BossBarText.of("Ender Dragon", "strong dragon"));
        assertTrue(BossBarText.of("﴾ The Professor ﴿", "professor"));
        assertFalse(BossBarText.of("Arachne", "strong dragon"));
        assertFalse(BossBarText.of("Strong Dragon", "arachne"));
        assertTrue(BossBarText.boss("﴾ Necron ﴿"));
        assertFalse(BossBarText.boss("Objetivo: Fale com o Jerry"));
        assertFalse(BossBarText.boss("EVENT RAFFLE ACTIVE IN ROYAL PALACE for 02:10"));
    }

    @Test
    void othersStayAsTheyAre() {
        assertNull(BossBarText.health("Ender Dragon", "F7", 1));
        assertNull(BossBarText.health("Maxor", "", 1));
        assertNull(BossBarText.health("Maxor", "F3", 1));
    }
}
