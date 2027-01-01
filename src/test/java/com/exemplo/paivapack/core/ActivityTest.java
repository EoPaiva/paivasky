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
        SkillLog.Pace farming = log.pace("Farming", 0, 60_000);
        assertEquals(30.5, farming.gained(), 0.01);
        assertEquals(1830, farming.hour(), 1);
        assertEquals("2h 10m", SkyTime.clock(farming.next()));
        log.bar("+5 Mining (1%)", 61_000);
        assertEquals("Mining", log.skill());
        assertEquals(5, log.pace("Mining", 0, 61_000).gained(), 0.01);
        assertEquals(-1, log.pace("Mining", 0, 61_000).next(), "sem o XP que falta não dá para calcular");
    }

    @Test void dropsAreValued() {
        assertEquals(new ChatText.Loot("Warden Heart", 1, true), ChatText.loot("INSANE DROP! (Warden Heart) (+300% ✯ Magic Find)"));
        assertEquals(new ChatText.Loot("Volta", 1, false), ChatText.loot("RARE DROP! Volta (+212% ✯ Magic Find)"));
        assertEquals(new ChatText.Loot("Foul Flesh", 14, false), ChatText.loot("RARE DROP! (14x Foul Flesh) (+120% ✯ Magic Find)"));
        assertEquals("Enchanted Book (Flash I)", ChatText.loot("INSANE DROP! (Enchanted Book (Flash I)) (+300% ✯ Magic Find)").name());
        assertEquals("Enchanted Book (Flash I)", ChatText.loot("RARE DROP! Enchanted Book (Flash I) (+300% ✯ Magic Find)").name());
        assertEquals("Enchanted Ender Pearl", ChatText.loot("RARE DROP! Enchanted Ender Pearl").name());
        assertNull(ChatText.loot("Party > Ana: INSANE DROP! (Warden Heart)"));
        Prices prices = Prices.parse("{\"products\":{\"ENCHANTMENT_SMITE_7\":{\"quick_status\":{\"sellPrice\":3000000}}}}", "{\"WARDEN_HEART\":54000000,\"FOUL_FLESH\":20000}");
        assertEquals(54_000_000, ChatText.loot("INSANE DROP! (Warden Heart)").worth(prices));
        assertEquals(280_000, ChatText.loot("RARE DROP! (14x Foul Flesh)").worth(prices));
        assertEquals(3_000_000, ChatText.loot("VERY RARE DROP!  (Smite VII) (+99% ✯ Magic Find)").worth(prices));
        assertEquals(0, ChatText.loot("RARE DROP! Nada Conhecido").worth(prices));
    }

    @Test void rareDrops() {
        assertEquals(new ChatText.Loot("Warden Heart", 1, true), ChatText.loot("INSANE DROP! (Warden Heart) (+300% ✯ Magic Find)"));
        assertEquals(new ChatText.Loot("Judgement Core", 1, true), ChatText.loot("CRAZY RARE DROP!  (Judgement Core) (+250 ✯ Magic Find)"));
        assertFalse(ChatText.loot("RARE DROP! Enchanted Ender Pearl").rarest());
        assertEquals(new ChatText.Loot("Necron's Handle", 1, false), ChatText.loot("   RARE REWARD! Necron's Handle"), "baú de dungeon");
        assertNull(ChatText.loot("RARE REWARD! Ana found a Necron's Handle in their Bedrock Chest!"), "é de outra pessoa");
        assertNull(ChatText.loot("Party > Ana: INSANE DROP! (Warden Heart)"));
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
        assertEquals(150, place.left(400, 100, 1));
        assertEquals(180, place.top(200, 20, 1));
        place.move(-30, 398, 400, 100, 200, 20, 1);
        assertEquals(0, place.left(400, 100, 1));
        assertEquals(180, place.top(200, 20, 1));
        PanelLook look = new PanelLook();
        look.zoom(100);
        assertEquals(PanelLook.MOST, look.size, 0.001);
        look.zoom(-100);
        assertEquals(0.5, look.size, 0.001);
    }
}
