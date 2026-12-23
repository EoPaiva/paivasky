package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FishingTest {
    private static final SeaCreatures ALL = SeaCreatures.load();

    @Test void creaturesFromChat() {
        assertEquals("Sea Walker", ALL.fromChat("You caught a Sea Walker.").name());
        assertTrue(ALL.fromChat("You hear a massive rumble as Thunder emerges.").rare());
        assertFalse(ALL.fromChat("A Squid appeared.").rare());
        assertNull(ALL.fromChat("Party > Ana: You caught a Sea Walker."));
    }

    @Test void counter() {
        FishingLog log = new FishingLog();
        log.message("Double Hook!", 0, ALL);
        assertEquals("Sea Walker", log.message("You caught a Sea Walker.", 10, ALL).name());
        assertEquals(2, log.total());
        log.message("A Squid appeared.", 20, ALL);
        assertEquals(3, log.sinceRare());
        log.message("What is this creature!?", 30, ALL);
        assertEquals(0, log.sinceRare());
        assertEquals("Yeti", log.lastRare());
        assertEquals(Map.of("Sea Walker", 2, "Squid", 1, "Yeti", 1), log.counts());
        assertEquals("Sea Walker", log.top(3).getFirst().getKey());
    }

    @Test void hookTimer() {
        assertTrue(FishingText.bite("!!!"));
        assertFalse(FishingText.bite("1.2"));
        assertTrue(FishingText.countdown("1.2"));
        assertFalse(FishingText.countdown("Ana"));
    }

    @Test void trophyFish() {
        assertEquals(new FishingText.Trophy("Lava Horse", "GOLD", 1, false), FishingText.trophy("\uE02A TROPHY FISH! You caught Lava Horse GOLD!"));
        assertEquals(new FishingText.Trophy("Obfuscated 1", "BRONZE", 1, false), FishingText.trophy("TROPHY FISH! You caught an Obfuscated 1 BRONZE."));
        assertEquals(new FishingText.Trophy("Leap Frog", "SILVER", 2, true), FishingText.trophy("♔ TROPHY FROG! You caught a Leap Frog SILVER x2!"));
        assertNull(FishingText.trophy("Ana: TROPHY FISH"));
    }

    @Test void pity() {
        Notebook book = new Notebook();
        for (String tier : new String[] {"BRONZE", "SILVER", "GOLD", "BRONZE", "DIAMOND"}) FishingText.pity(book, new FishingText.Trophy("Vanille", tier, 1, false));
        assertEquals(2, book.get("pity.GOLD.Vanille"), "depois do ouro vieram um bronze e um diamante");
        assertEquals(0, book.get("pity.DIAMOND.Vanille"));
        FishingText.sync(book, "Vanille", java.util.List.of("Progress to GOLD: 37/100", "Progress to DIAMOND: 1,037/600"));
        assertEquals(37, book.get("pity.GOLD.Vanille"));
        assertEquals(1037, book.get("pity.DIAMOND.Vanille"));
        assertEquals(160, FishingText.fillets("Vanille GOLD"));
        assertEquals(0, FishingText.fillets("Vanille"));
    }

    @Test void jawbus() {
        SeaBoss boss = new SeaBoss("Lord Jawbus", 0, true);
        boss.read(100, 100, 0, 0);
        assertEquals(4000, boss.shielded(1000), "cinco segundos ao nascer");
        assertEquals(0, boss.shielded(6000));
        boss.read(79, 100, 0, 10_000);
        assertEquals(4000, boss.shielded(10_000), "sobe e desce");
        boss.read(79, 100, 2, 11_000);
        assertEquals(-1, boss.shielded(15_000), "espera os ajudantes");
        boss.read(79, 100, 0, 16_000);
        assertEquals(2000, boss.shielded(16_000));
        assertEquals(0, boss.shielded(18_000));
        boss.read(75, 100, 0, 20_000);
        assertEquals(0, boss.shielded(20_000), "a mesma etapa não conta duas vezes");
    }

    @Test void messages() {
        assertEquals(new FishingText.Effect("Moby-Duck", 3_600_000), FishingText.effect("You consumed a Moby-Duck: Collector's Edition and gained +10☯ Fishing Wisdom for 60m!"));
        assertEquals("Fishing Speed", FishingText.effect("WISE! You've been granted Fishing Speed for 30m while on the Lotus Atoll!").name());
        assertEquals("Hot Salt", FishingText.expired("SALT: Your Hot Salt has expired!"));
        assertEquals("GOOD JUNK", FishingText.treasure("⛃ GOOD JUNK CATCH! You caught 3x Clay Ball!"));
        assertEquals("GREAT", FishingText.treasure("⛃ GREAT CATCH! You caught 12,345 Coins!"));
        assertEquals("Radioactive Vial", FishingText.rare("INSANE DROP! (Radioactive Vial) (+412% ✯ Magic Find)").name());
        assertEquals("Flash I", FishingText.rare("RARE DROP! (Enchanted Book (Flash I)) (+300% ✯ Magic Find)").name());
        assertNull(FishingText.rare("RARE DROP! (Judgement Core) (+120% ✯ Magic Find)"));
        assertEquals("Ana: Aquamarine Dye", FishingText.dye("WOW! [MVP+] Ana found an Aquamarine Dye #1,204!"));
        assertEquals(new FishingText.Life("Lord Jawbus", 80e6, 100e6), FishingText.boss("[Lv600] ♆ Lord Jawbus 80M/100M❤"));
        assertNull(FishingText.boss("[Lv300] Jawbus Follower 10M/10M❤"));
        assertEquals(20_000, FishingText.slugfish(0));
        assertEquals(10_000, FishingText.slugfish(100));
    }

    @Test void goldenFish() {
        GoldenFish fish = new GoldenFish();
        assertNull(fish.text(0), "sem pescar não há o que mostrar");
        fish.cast(0);
        assertEquals("pode vir em 8:00", fish.text(0));
        for (long t = 0; t <= 600_000; t += 100_000) fish.cast(t);
        assertEquals("chance 50%", fish.text(600_000));
        assertNull(fish.text(900_000), "parou de pescar");
    }

    @Test void goldenFishOnScreen() {
        GoldenFish fish = new GoldenFish();
        fish.cast(0);
        fish.message("You spot a Golden Fish surface from beneath the lava!", 500_000);
        assertEquals("apareceu! 1:00", fish.text(500_000));
        fish.message("The Golden Fish escapes your hook but looks weakened.", 510_000);
        assertEquals("fraco 1/3, some em 1:00", fish.text(510_000));
        fish.message("The Golden Fish is weak!", 520_000);
        assertEquals("PUXE AGORA!", fish.text(521_000));
        fish.message("The Golden Fish swims back beneath the lava...", 530_000);
        assertEquals("pode vir em 8:00", fish.text(530_000));
    }
}
