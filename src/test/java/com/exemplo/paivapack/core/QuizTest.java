package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class QuizTest {
    @Test
    void findsTheLetter() {
        Quiz q = new Quiz();
        q.message("                 What is the status of Livid?", 400);
        q.message("     ⓐ Professor", 400);
        q.message("     ⓑ Master Necromancer", 400);
        q.message("     ⓒ Stalker", 400);
        assertEquals('ⓑ', q.choice());
        q.message("[STATUE] Oruo the Omniscient: Ana answered Question #1 correctly!", 400);
        assertEquals(0, q.choice());
        q.message("    What SkyBlock year is it?", 412);
        q.message("     ⓒ Year 412", 412);
        assertEquals('ⓒ', q.choice());
    }

    @Test
    void staysQuietWhenItDoesNotKnow() {
        Quiz q = new Quiz();
        q.message("How many total Fairy Souls are there?", 400);
        q.message("     ⓐ 200 Fairy Souls", 400);
        assertEquals(0, q.choice());
    }

    @Test
    void threeChests() {
        assertEquals("Baxter", Quiz.rewardOwner("[NPC] Baxter: My chest has the reward and I'm telling the truth!"));
        assertEquals("Luverne", Quiz.rewardOwner("[NPC] Luverne: The reward isn't in any of our chests."));
        assertNull(Quiz.rewardOwner("[NPC] Hugo: They are both telling the truth. The reward isn't in either of their chests."));
    }
}
