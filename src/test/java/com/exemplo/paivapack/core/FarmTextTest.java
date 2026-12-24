package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FarmTextTest {
    @Test
    void pestsTellTheirPlot() {
        assertEquals(new FarmText.Pests("12", 1), FarmText.pests("GROSS! A ൠ Pest has appeared in Plot - 12!"));
        assertEquals(new FarmText.Pests("4", 3), FarmText.pests("YUCK! 3 ൠ Pests have spawned in Plot - 4!"));
        assertEquals("barn", FarmText.pests("EWW! A ൠ Pest has appeared in The Barn!").warp());
        assertNull(FarmText.pests("[VIP] Ana: Pest has appeared in Plot - 1!"));
    }

    @Test
    void visitorsAndTheirItems() {
        assertEquals("Banker Broadjaw", FarmText.visitor("Banker Broadjaw has arrived on your Garden!"));
        assertEquals(Map.of("Enchanted Potato", 1200, "Compost", 1), FarmText.needs(List.of("", "Items Required:", " Enchanted Potato x1,200",
                " Compost", "", "Rewards:", " +5k Farming XP")));
        assertTrue(FarmText.needs(List.of("Rewards:")).isEmpty());
    }

    @Test
    void trevorAndHisAnimals() {
        assertEquals(new FarmText.Animal("ENDANGERED", "Desert Settlement"),
                FarmText.animal("[NPC] Trevor: You can find your ENDANGERED animal near the Desert Settlement."));
        assertTrue(FarmText.tracked("[Lv10] Endangered Rabbit 1,000/1,000❤"));
        assertFalse(FarmText.tracked("[Lv10] Rabbit 100/100❤"));
    }

    @Test
    void barnRiddles() {
        assertArrayEquals(new int[] {141, 77, -397}, FarmText.treasure("[NPC] Treasure Hunter: I saw some treasure by a cow skull near the village."));
        assertNull(FarmText.treasure("[NPC] Treasure Hunter: Hello!"));
        assertEquals("Apple", FarmText.food("[NPC] Hungry Hiker: The food I want is red and crunchy."));
        assertEquals("Bread", FarmText.food("[NPC] Hungry Hiker: I asked for food that is made of wheat."));
    }

    @Test
    void minesTalk() {
        assertEquals(Map.entry("Flawed Ruby Gemstone", 4), MiningText.loot("    ❤ Flawed Ruby Gemstone x4"));
        assertEquals(Map.entry("Pickonimbus 2000", 1), MiningText.loot("    Pickonimbus 2000"));
        assertNull(MiningText.loot("Outra coisa x4"));
        assertEquals(3000, MiningText.tank(List.of("x", "Fuel: 1,234/3k")));
        assertEquals("+100 Mining Speed", MiningText.mall("New buff: Gain +100 Mining Speed."));
        assertTrue(MiningText.goblins("New buff: 10x chance to find Golden and Diamond Goblins."));
        assertFalse(MiningText.goblins("New buff: Gain +100 Mining Speed."));
        assertFalse(MiningText.goblins("Ana: New buff: 10x chance to find Golden and Diamond Goblins."));
        assertEquals("Raffle começou", MiningText.alert("      RAFFLE STARTED!"));
        assertNull(MiningText.alert("[VIP] Ana: RAFFLE STARTED!"));
        assertEquals("Verme chegando!", MiningText.alert("You hear the sound of something approaching..."));
    }

    @Test
    void bestiaryCountsTheSession() {
        Bestiary b = new Bestiary();
        b.read(List.of("Ghost 15: 12,449/12,500", "Bat 5: MAX"));
        b.read(List.of("Ghost 16: 12,510/15,000", "Bat 5: MAX"));
        assertEquals(61, b.gained("Ghost 16"));
        assertEquals(new Bestiary.Family("Bat 5", 0, 0), b.families().get(1));
    }

    @Test
    void thingsOnTheGround() {
        assertEquals(new DeployText.Thing("Overflux", 24, 18), DeployText.read("Overflux 24s"));
        assertNull(DeployText.read("Zumbi 24s"));
        assertEquals(150, DeployText.totem("Remaining: 2m 30s"));
        assertEquals(5, DeployText.totem("Remaining: 5s"));
        assertEquals(-1, DeployText.totem("Owner: ana"));
        assertEquals("SOS Flare", DeployText.flare("SOS_FLARE"));
    }

    @Test
    void creaturesByTheirTag() {
        SeaCreatures all = SeaCreatures.load();
        assertEquals("Sea Walker", all.fromTag("[Lv4] Sea Walker 1,500/1,500❤"));
        assertEquals("Sea Walker", all.fromTag("[Lv4] ⚓☮ Corrupted Sea Walker 1.5k/1.5k❤"));
        assertNull(all.fromTag("[Lv4] Zombie 100/100❤"));
        assertNull(all.fromTag("Sea Walker"));
    }

    @Test
    void sacksWordsAndEggs() {
        assertEquals(28_183, Storage.stored(List.of("x", "Stored: 28,183/60.5k")));
        assertEquals("oi §6Ana§r!", ChatRules.swap(List.of(new Alias("ana", "&6Ana")), "oi ana!"));
        assertEquals("oi Bia!", ChatRules.swap(List.of(new Alias("ana", "Bia")), "oi ana!"));
        assertEquals(7 * 50_000, SkyTime.eggIn(SkyTime.EPOCH));
        assertEquals(9 * 50_000, SkyTime.eggIn(SkyTime.EPOCH + 22 * 50_000));
        assertEquals(-1, SkyTime.eggIn(SkyTime.EPOCH + 100 * 1_200_000L));
    }

    @Test
    void dungeonNotes() {
        assertEquals("Chave: abra a próxima porta", DungeonText.note("RIGHT CLICK on a WITHER door to open it. This key can only be used to open 1 door!"));
        assertEquals("Ana errou o enigma", DungeonText.note("PUZZLE FAIL! Ana killed a Blaze in the wrong order! Yikes!"));
        assertEquals("Ana errou o enigma", DungeonText.note("[STATUE] Oruo the Omniscient: Ana chose the wrong answer!"));
        assertNull(DungeonText.note("[STATUE] Oruo the Omniscient: Ana thinks the answer is x"));
        assertNull(DungeonText.note("Party > Ana: PUZZLE FAIL! Bia errou"));
    }

    @Test
    void dungeonEnds() {
        assertEquals(305, DungeonText.score("                        Team Score: 305 (S+)"));
        assertEquals(312_000, DungeonText.took("               ☠ Defeated Bonzo in 05m 12s"));
        assertEquals(-1, DungeonText.score("Ana: Team Score: 1"));
    }

    @Test
    void toolsKnowTheirCrop() {
        assertEquals("CARROT_ITEM", FarmText.crop("THEORETICAL_HOE_CARROT_3"));
        assertEquals("INK_SACK:3", FarmText.crop("COCO_CHOPPER_2"));
        assertNull(FarmText.crop("HYPERION"));
    }
}
