package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SkillPaceTest {
    private static final long MINUTE = 60_000;

    /** 200 mil por minuto no nível 43: a barra diz quanto há e quanto o nível pede. */
    private static SkillLog fishing() {
        SkillLog log = new SkillLog();
        log.bar("+1,000 Fishing (500,000/2.75M)", 0);
        log.bar("+1,000 Fishing (600,000/2.75M)", MINUTE);
        log.bar("+1,000 Fishing (700,000/2.75M)", 2 * MINUTE);
        return log;
    }

    @Test void theLevelComesFromWhatItAsksFor() {
        SkillLog.Pace p = fishing().pace("Fishing", 0, 2 * MINUTE);
        assertEquals(44, p.level());
        assertEquals(700_000, p.now());
        assertEquals(2_750_000, p.need());
        assertEquals(700_000 / 2_750_000.0, p.part(), 1e-9);
    }

    @Test void whatTheBarDidNotShowStillCounts() {
        SkillLog.Pace p = fishing().pace("Fishing", 0, 2 * MINUTE);
        assertEquals(201_000, p.gained(), "a barra pula ganhos, mas o total dela não");
        assertEquals(6_030_000, p.hour(), 1);
        assertEquals(3, p.gains());
        assertEquals(67_000, p.each(), 1);
    }

    @Test void timeToTheNextLevelAndToTheTop() {
        SkillLog.Pace p = fishing().pace("Fishing", 0, 2 * MINUTE);
        assertEquals(50, p.goal());
        assertEquals(2_050_000 / 6_030_000.0 * 3_600_000, p.next(), 2);
        double rest = 2_050_000 + 2_900_000 + 3_100_000 + 3_400_000 + 3_700_000 + 4_000_000;
        assertEquals(rest, p.missing(), 1);
        assertEquals(rest / 6_030_000 * 3_600_000, p.goalIn(), 5);
    }

    @Test void aGoalOfYourOwn() {
        assertEquals(2_050_000, fishing().pace("Fishing", 45, 2 * MINUTE).missing(), 1);
        assertEquals(50, fishing().pace("Fishing", 30, 2 * MINUTE).goal(), "uma meta que já passou volta a ser o máximo");
    }

    @Test void theClockStopsWhenYouStop() {
        SkillLog log = fishing();
        SkillLog.Pace p = log.pace("Fishing", 0, 60 * MINUTE);
        assertTrue(p.idle());
        assertEquals(4 * MINUTE, p.time());
        log.bar("+1,000 Fishing (701,000/2.75M)", 60 * MINUTE);
        assertEquals(202_000, log.pace("Fishing", 0, 60 * MINUTE).gained());
        assertFalse(log.pace("Fishing", 0, 60 * MINUTE).idle());
    }

    @Test void anotherSkillDoesNotEraseThisOne() {
        SkillLog log = fishing();
        log.bar("+40 Combat (1,040/50,000)", 2 * MINUTE + 1000);
        log.bar("+1,000 Fishing (701,000/2.75M)", 2 * MINUTE + 2000);
        assertEquals("Fishing", log.skill());
        assertEquals(202_000, log.pace("Fishing", 0, 2 * MINUTE + 2000).gained());
        assertEquals(40, log.pace("Combat", 0, 2 * MINUTE + 2000).gained());
    }

    @Test void levelingUpDoesNotGoBackwards() {
        SkillLog log = new SkillLog();
        log.bar("+1,000 Fishing (2,749,000/2.75M)", 0);
        log.bar("+3,000 Fishing (2,000/2.9M)", MINUTE);
        SkillLog.Pace p = log.pace("Fishing", 0, MINUTE);
        assertEquals(45, p.level());
        assertEquals(4_000, p.gained());
    }

    @Test void pastTheTop() {
        SkillLog log = new SkillLog();
        log.bar("+1,000 Fishing (1,000,000/0)", 0);
        log.bar("+1,000 Fishing (1,100,000/0)", MINUTE);
        SkillLog.Pace p = log.pace("Fishing", 0, MINUTE);
        assertEquals(50, p.level());
        assertEquals(1_100_000, p.now());
        assertEquals(4_300_000, p.need());
        assertEquals(51, p.goal(), "depois do máximo a meta é o próximo");
        assertEquals(60, log.pace("Fishing", 60, MINUTE).goal());
    }

    @Test void onlyAPercentage() {
        SkillLog log = new SkillLog();
        log.bar("+1,000 Fishing (50%)", 0);
        SkillLog.Pace blind = log.pace("Fishing", 0, 0);
        assertEquals(-1, blind.level());
        assertEquals(0.5, blind.part(), 1e-9);
        assertEquals(-1, blind.next());
        log.tab(java.util.List.of("Farming 60: MAX", "Fishing 43: 50%"));
        SkillLog.Pace p = log.pace("Fishing", 0, 0);
        assertEquals(43, p.level(), "o Tab completa o que a barra não diz");
        assertEquals(1_300_000, p.now(), 1);
        assertEquals(60, log.pace("Farming", 0, 0).level());
    }

    @Test void nothingIsKnownYet() {
        assertNull(new SkillLog().pace("Fishing", 0, 0));
        SkillLog log = fishing();
        log.clear();
        assertNull(log.pace("Fishing", 0, 0));
        assertNull(log.skill());
    }

    @Test void theFirstMinuteIsNotAPace() {
        SkillLog log = new SkillLog();
        log.bar("+1,000 Fishing (500,000/2.75M)", 0);
        log.bar("+1,000 Fishing (501,000/2.75M)", 1000);
        assertEquals(-1, log.pace("Fishing", 0, 1000).next());
    }
}
