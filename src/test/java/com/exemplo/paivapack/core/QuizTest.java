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
        q.message("How many total Bats are there?", 400);
        q.message("     ⓐ 200 Bats", 400);
        assertEquals(0, q.choice());
    }

    @Test
    void knowsTheFairySoulsAndTheTwoSpellings() {
        Quiz q = new Quiz();
        q.message("   How many Fairy Souls are there in Spiders Den?", 400);
        q.message("     ⓐ 12 Fairy Souls", 400);
        q.message("     ⓒ 19 Fairy Souls", 400);
        assertEquals('ⓒ', q.choice());
        assertEquals("19 Fairy Souls", q.answer());
        q.message("  What is the name of the vendor in the Hub who sells stained", 400);
        q.message("  glass?", 400);
        q.message("     ⓑ Wool Weaver", 400);
        assertEquals('ⓑ', q.choice());
    }

    @Test
    void threeChests() {
        assertEquals("Baxter", Quiz.rewardOwner("[NPC] Baxter: My chest has the reward and I'm telling the truth!"));
        assertEquals("Luverne", Quiz.rewardOwner("[NPC] Luverne: The reward isn't in any of our chests."));
        assertEquals("Hugo", Quiz.emptyOwner("[NPC] Hugo: They are both lying, the reward is in my chest!"));
        assertEquals("Ardis", Quiz.emptyOwner("[NPC] Ardis: One of us is telling the truth!"));
        assertNull(Quiz.emptyOwner("[NPC] Baxter: My chest has the reward and I'm telling the truth!"));
        assertNull(Quiz.rewardOwner("[NPC] Hugo: They are both telling the truth. The reward isn't in either of their chests."));
    }

    /** O ano muda a cada cinco dias, e o relógio do computador pode estar adiantado: vale o ano mais perto. */
    @Test
    void theYearForgivesAWrongClock() {
        Quiz q = new Quiz();
        q.message("What SkyBlock year is it?", 533);
        q.message("     ⓐ Year 530", 533);
        q.message("     ⓑ Year 532", 533);
        q.message("     ⓒ Year 536", 533);
        assertEquals('ⓑ', q.choice());
        assertEquals("Year 532", q.answer());
    }

    /** Um símbolo ou espaço a mais em volta da resposta não pode escondê-la. */
    @Test
    void readsTheAnswerWithNoiseAround() {
        Quiz q = new Quiz();
        q.message("Which brother is on the Spiders Den?", 400);
        q.message("     ⓐ  rick ", 400);
        assertEquals('ⓐ', q.choice());
    }

    @Test
    void saysWhenItDoesNotKnow() {
        Quiz q = new Quiz();
        q.message("How many total Fairy Souls are there?", 400);
        q.message("     ⓐ 301 Fairy Souls", 400);
        q.message("     ⓑ 302 Fairy Souls", 400);
        assertEquals(false, q.lost());
        q.message("     ⓒ 303 Fairy Souls", 400);
        assertEquals(true, q.lost());
        q.message("[STATUE] Oruo the Omniscient: Ana answered the final question correctly!", 400);
        assertEquals(false, q.lost());
    }
}
