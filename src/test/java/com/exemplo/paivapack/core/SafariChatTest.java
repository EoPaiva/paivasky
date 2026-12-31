package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import java.util.List;
import org.junit.jupiter.api.Test;

class SafariChatTest {
    @Test
    void eachLineFindsItsKind() {
        assertEquals(SafariChat.ATTEMPTS, SafariChat.of("You threw a Critter Capsule at the Foxtrot!"));
        assertEquals(SafariChat.ATTEMPTS, SafariChat.of("The Mantis Shrimp escaped the capsule!"));
        assertEquals(SafariChat.TROODON, SafariChat.of("You used your Icebreaker to shatter the ice and free the Troodon trapped within!"));
        assertEquals(SafariChat.BIRDS, SafariChat.of("Two Bluebirds were attracted to the Birdfeeder!"));
        assertEquals(SafariChat.NPCS, SafariChat.of("[NPC] Hunter Billy: hi"));
        assertEquals(SafariChat.HIDEYHO, SafariChat.of("[MOB] Hideyho: hehe"));
        assertEquals(SafariChat.RUN_START, SafariChat.of("HOTSPOT! The Icy Biome"));
        assertEquals(SafariChat.BLOODBAT, SafariChat.of("You startled the Bloodbat!"));
    }

    @Test
    void whatAPlayerWroteIsNeverHidden() {
        assertNull(SafariChat.of("Party > [MVP+] Fulano: You startled the Bloodbat!"));
        assertNull(SafariChat.of("The Zombie escaped!"));
        assertNull(SafariChat.of("Your profile was saved"));
    }

    @Test
    void aMessageWithSomethingElseStays() {
        Set<SafariChat> quiet = EnumSet.of(SafariChat.BLOODBAT);
        assertTrue(SafariChat.hides("\nYou startled the Bloodbat!\n", quiet));
        assertFalse(SafariChat.hides("You startled the Bloodbat!\nYou got 5 coins", quiet));
        assertFalse(SafariChat.hides("[MOB] Hideyho: hehe", quiet));
        assertFalse(SafariChat.hides("\n \n", quiet));
    }

    private static final java.util.Map<SafariChat, List<String>> LINES = new java.util.EnumMap<>(SafariChat.class);

    static {
        LINES.put(SafariChat.RUN_START, List.of("HEAD START! +1", "HOTSPOT! x"));
        LINES.put(SafariChat.ATTEMPTS, List.of("You threw a Masterful Critter Capsule at the Tepid!", "The Tepid dodged your critter capsule!"));
        LINES.put(SafariChat.CATCHES, List.of("CAPTURE! You caught a Tepid and gained 1x Tepid Shard!"));
        LINES.put(SafariChat.SHARES, List.of("LOOT SHARE! You received 1x Fluffling Shard from Ana catching a Fluffling!"));
        LINES.put(SafariChat.FLOOR, List.of("FLOOR DROP! You found a Yogi Berry"));
        LINES.put(SafariChat.MANAGER, List.of("[NPC] Safari Manager: Welcome!"));
        LINES.put(SafariChat.NPCS, List.of("[NPC] Huntress Alissa: Us hunters like to call them Floor Drops.", "[NPC] Hunter Harry: x"));
        LINES.put(SafariChat.DROPPING, List.of("You cannot drop items yet!"));
        LINES.put(SafariChat.GEMZIE, List.of("You placed the Lime Gem on its podium!", "A rumbling sound can be heard nearby"));
        LINES.put(SafariChat.CHUCKWALLA, List.of("The Chuckwalla is cornered! Catch it!"));
        LINES.put(SafariChat.ROCKMITE, List.of("Small cracks begin to form in the mound..."));
        LINES.put(SafariChat.SCRAPPY, List.of("The Scrappy happily eats the Lush Lily Pad."));
        LINES.put(SafariChat.SHYWORM, List.of("The Shyworm hid back into the ground."));
        LINES.put(SafariChat.SNOOZLE, List.of("Keep running into the wall! More cracks are forming!"));
        LINES.put(SafariChat.WUMPA, List.of("You hear the sound of massive footsteps nearby", "The Wumpa has awoken.", "The Wumpa is enraged and can't be caught right now!", "The cave is collapsing!",
                "The cave opens up again", "Ana was fainted by a Wumpa and lost some of your items!"));
        LINES.put(SafariChat.TROODON, List.of("You used your Icebreaker to shatter the ice and free the Troodon trapped within!"));
        LINES.put(SafariChat.COLD, List.of("BRRR! It's getting really cold! But you've got to keep moving..."));
        LINES.put(SafariChat.DOOMSPIRAL, List.of("This candle is already lit...", "You used the Soothing Incense to light the candle!", "Your ritual summoned a Doomspiral!", "The Doomspiral is enraged and can't be caught right now!",
                "Something stirs in the Haunted Biome", "The darkness in the Haunted Biome fades away", "The Doomspiral retreats back underground"));
        LINES.put(SafariChat.BLOODBAT, List.of("You startled the Bloodbat!"));
        LINES.put(SafariChat.DUPLICO, List.of("You found a Duplico that was disguised as a block!"));
        LINES.put(SafariChat.GAZER, List.of("You wake up suddenly..."));
        LINES.put(SafariChat.GIMMIEGOLD, List.of("A Gimmiegold appeared out of nowhere and gobbled up your Shining Coin!"));
        LINES.put(SafariChat.HIDEYHO, List.of("[MOB] Hideyho: hehe", "Your Critter Capsule doesn't seem to work on this creature..."));
        LINES.put(SafariChat.BIRDS, List.of("A Macaw was attracted to the Birdfeeder!"));
        LINES.put(SafariChat.EMPTY_NEST, List.of("Looks like the hive is empty now..."));
    }

    @Test
    void everyKindHidesItsOwnLinesAndNoOthers() {
        for (SafariChat one : SafariChat.values()) {
            assertTrue(LINES.containsKey(one), one + " sem exemplo");
            for (String line : LINES.get(one)) {
                assertEquals(one, SafariChat.of(line), line);
                assertTrue(SafariChat.hides(line, EnumSet.of(one)));
                assertFalse(SafariChat.hides(line, EnumSet.complementOf(EnumSet.of(one))), line);
            }
        }
        assertNull(SafariChat.of("You placed the chest"));
        assertNull(SafariChat.of("Ana was fainted by a Wumpa"));
        assertNull(SafariChat.of("LOOT SHARE! You received 2x Fel Pearl for assisting Ana"));
    }

    /** O que avisa de perigo ou de chance rara nunca some sem o jogador pedir. */
    @Test
    void whatMattersStaysUntilThePlayerAsks() {
        assertEquals(EnumSet.of(SafariChat.ATTEMPTS, SafariChat.CATCHES, SafariChat.SHARES, SafariChat.CHUCKWALLA, SafariChat.ROCKMITE, SafariChat.SCRAPPY, SafariChat.SHYWORM, SafariChat.SNOOZLE,
                SafariChat.TROODON, SafariChat.DUPLICO, SafariChat.EMPTY_NEST), SafariChat.usual());
    }
}
