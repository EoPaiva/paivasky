package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ActivityTest {
    @Test void slayerCounter() {
        SlayerLog log = new SlayerLog();
        assertFalse(log.board(List.of("Slayer Quest", "Kill mobs"), 0));
        assertTrue(log.board(List.of("Slay the boss!"), 1_000), "o boss nasceu");
        assertFalse(log.board(List.of("Slay the boss!"), 2_000));
        log.message("  NICE! SLAYER BOSS SLAIN!", 31_000);
        assertEquals(1, log.count());
        assertEquals(30_000, log.last());
        assertFalse(log.board(List.of("Boss slain!"), 32_000));
        assertTrue(log.board(List.of("Slay the boss!"), 61_000));
        log.message("  NICE! SLAYER BOSS SLAIN!", 71_000);
        assertEquals(20_000, log.average());
        assertEquals(10_000, log.best());
        log.message("Party > Ana: NICE! SLAYER BOSS SLAIN!", 80_000);
        assertEquals(2, log.count());
    }

    @Test void skillPerHour() {
        SkillLog log = new SkillLog();
        log.bar("1,000/1,000❤     +10 Farming (48.39%)     500/500✎ Mana", 0);
        log.bar("1,000/1,000❤     +10 Farming (48.39%)     500/500✎ Mana", 500); // o mesmo texto ainda na tela
        log.bar("+20.5 Farming (1,020/5,000)", 60_000);
        assertEquals("Farming", log.skill());
        assertEquals(30.5, log.total(), 0.01);
        assertEquals(1830, log.perHour(60_000), 1);
        assertEquals("2h 10m", SkyTime.clock(log.left(60_000)));
        log.bar("+5 Mining (1%)", 61_000); // trocou de skill: começa de novo
        assertEquals(5, log.total(), 0.01);
        assertEquals(-1, log.left(61_000), "sem o XP que falta não dá para calcular");
    }

    @Test void rareDrops() {
        assertEquals("Warden Heart", ChatText.drop("INSANE DROP! (Warden Heart) (+300% ✯ Magic Find)"));
        assertEquals("Judgement Core", ChatText.drop("CRAZY RARE DROP!  (Judgement Core) (+250 ✯ Magic Find)"));
        assertNull(ChatText.drop("RARE DROP! Enchanted Ender Pearl"), "comum demais para avisar");
        assertNull(ChatText.drop("Party > Ana: INSANE DROP! (Warden Heart)"));
    }

    @Test void chatNoise() {
        assertTrue(ChatText.noise("[MVP+] Ana joined the lobby!"));
        assertTrue(ChatText.noise("Warping..."));
        assertTrue(ChatText.noise("[Bazaar] Executing instant sell..."));
        assertTrue(ChatText.noise("+15 Kill Combo +10✯ Magic Find"));
        assertFalse(ChatText.noise("Party > [MVP+] Ana: Warping..."));
        assertFalse(ChatText.noise("[MVP+] Ana: joined the lobby!"));
        assertFalse(ChatText.noise("You are playing on profile: Apple"));
        assertFalse(ChatText.noise("[Bazaar] Your Buy Order for 64x Coal was filled!"));
    }

    @Test void rarityFromTheLore() {
        assertEquals(0xFFAA00, Rarity.color(List.of("Damage: +5", "", "LEGENDARY SWORD")));
        assertEquals(0xAA00AA, Rarity.color(List.of("a EPIC DUNGEON BOW a")));
        assertEquals(0x55FF55, Rarity.color(List.of("UNCOMMON", "", "Click to view!")));
        assertEquals(-1, Rarity.color(List.of("Este item é RARE demais")));
        assertEquals(-1, Rarity.color(List.of()));
    }

    @Test void panelStaysOnTheScreen() {
        Place place = new Place(0.5, 1, 1);
        assertEquals(150, place.left(400, 100));
        assertEquals(180, place.top(200, 20));
        place.move(-30, 398, 400, 100, 200, 20);
        assertEquals(0, place.left(400, 100));
        assertEquals(180, place.top(200, 20));
        place.zoom(100);
        assertEquals(2, place.scale, 0.001);
        place.zoom(-100);
        assertEquals(0.5, place.scale, 0.001);
    }
}
