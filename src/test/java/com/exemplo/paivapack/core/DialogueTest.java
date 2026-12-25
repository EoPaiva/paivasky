package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DialogueTest {
    private static int pick(String... options) { return Dialogue.pick(List.of(options)); }

    @Test void goesOnWithTheFirst() {
        assertEquals(0, pick("[Sure thing, partner!]", "[Could ya tell me the rules again?]", "[I'd like to do somthin' else fer now.]"));
        assertEquals(0, pick(" [Tell me more!] "));
    }

    @Test void leavesWhatSpendsOrMoves() {
        for (String o : new String[] {"[Buy tip]", "[Trade]", "[Deal.]", "[Give Materials]", "[Enter Time Chamber]", "[Start Contest]", "[Leave]", "[Pay up]", "[Teleport me]", "[Reset my perks]"}) {
            assertEquals(-1, pick(o, "[Not now]"), o);
        }
    }

    @Test void leavesRealQuestions() {
        assertEquals(-1, pick("[Yes]", "[No]"));
        assertEquals(-1, pick("[NO]", "[YES]"));
        assertEquals(-1, pick("[Barbarians]", "[Mages]"));
        assertEquals(-1, pick("[5,000]", "[26,000]"));
        assertEquals(-1, pick("[They go from 0 to 100]", "[Outro]"));
        assertEquals(-1, pick("[❈]", "[☘]"));
        assertEquals(-1, pick("[The high level]", "[Outro]"));
        assertEquals(-1, pick("[Never mind]", "[Ok]"));
        assertEquals(-1, pick());
    }

    @Test void knowsSomeAnswers() {
        assertEquals(1, pick("[Chocolate?]", "[Caramel?]"));
        assertEquals(1, pick("[30]", "[40]"));
        assertEquals(1, pick("[I'm here to cause trouble!]", "[I have a letter of recommendation]"));
        assertEquals(-1, pick("[I'm here to cause trouble!]", "[Bye]"));
    }

    @Test void wordsInsideOthersDoNotCount() { assertEquals(0, pick("[I forgive you, dealer]", "[Hm]")); }

    @Test void doesNotGoInCircles() {
        Dialogue talk = new Dialogue();
        List<String> first = List.of("[Who are you?]", "[Bye]");
        assertEquals(0, talk.answer(first, 1_000));
        assertEquals(0, talk.answer(List.of("[And then?]"), 2_000));
        assertEquals(-1, talk.answer(first, 3_000), "o NPC voltou ao começo: quem decide é o jogador");
        assertEquals(0, talk.answer(first, 40_000));
    }
}
