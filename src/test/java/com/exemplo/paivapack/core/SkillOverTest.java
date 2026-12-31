package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SkillOverTest {
    /** O total que o SkyBlock pede para o 60 e para o 50. */
    private static final long SIXTY = 111_672_425L, FIFTY = 55_172_425L;

    @Test
    void theGameLevelsMatch() {
        assertEquals(60, SkillOver.of(SIXTY, 60).level());
        assertEquals(59, SkillOver.of(SIXTY - 1, 60).level());
        assertEquals(50, SkillOver.of(FIFTY, 50).level());
    }

    @Test
    void afterSixtyEachLevelAsksForMore() {
        assertEquals(61, SkillOver.of(SIXTY + 7_600_000, 60).level());
        assertEquals(60, SkillOver.of(SIXTY + 7_599_999, 60).level());
        assertEquals(62, SkillOver.of(SIXTY + 7_600_000 + 8_200_000, 60).level());
        assertEquals(5, SkillOver.of(SIXTY + 5, 60).over());
    }

    @Test
    void aHugeNumberDoesNotHang() { assertTrue(SkillOver.of(Long.MAX_VALUE, 60).level() <= 1000); }

    @Test
    void theMenuItemIsRead() {
        SkillOver.Sheet s = SkillOver.read("Combat LX", List.of("Fight mobs", "", "Max Skill level reached!", "§x", "119,272,425 XP"));
        assertEquals(61, s.level().level());
        assertEquals("LXI", s.write(61));
        assertEquals("61", SkillOver.read("Combat 60", List.of("Max Skill level reached!", "119,272,425 XP")).write(61));
    }

    @Test
    void anotherModOrAnotherItemIsLeftAlone() {
        assertNull(SkillOver.read("Combat LX", List.of("Max Skill level reached!", "119,272,425 XP", "Overflow XP: 7M")));
        assertNull(SkillOver.read("Combat LIX", List.of("Progress to Level LX: 5%")));
        assertNull(SkillOver.read("Diamond Sword", List.of("Max Skill level reached!", "119,272,425 XP")));
    }

    @Test
    void theActionBarTellsTheNewLevelOnce() {
        SkillOver over = new SkillOver();
        assertTrue(over.bar("+10 Combat (7,599,990/0)").isEmpty());
        assertEquals(List.of(new SkillOver.Up("Combat", 60, 61)), over.bar("❤ 100   +10 Combat (7,600,000/0)   ✎ 100"));
        assertTrue(over.bar("+10 Combat (7,600,010/0)").isEmpty());
        assertTrue(over.bar("+10 Mining (5,000/10,000)").isEmpty());
    }

    @Test
    void exactlyAtTheTopStillCounts() { assertEquals(60, SkillOver.read("Combat LX", List.of("Max Skill level reached!", "111,672,425 XP")).level().level()); }

    @Test
    void theStepDoublesEveryTenLevels() {
        long xp = SIXTY, need = 7_600_000;
        for (int i = 0; i < 10; i++, need += 600_000) xp += need;
        assertEquals(70, SkillOver.of(xp, 60).level());
        assertEquals(need, SkillOver.of(xp, 60).need());
        assertEquals(71, SkillOver.of(xp + need, 60).level());
        assertEquals(need + 1_200_000, SkillOver.of(xp + need, 60).need());
    }

    @Test
    void shortNumbersAndTheWayBackToTheTop() {
        SkillOver over = new SkillOver();
        assertTrue(over.bar("+10 Combat (7,599,000/0)").isEmpty());
        assertEquals(1, over.bar("+10 Combat (7,600,000/0)").size());
        over.bar("+10 Combat (5,000/10,000)"); // outro perfil, ainda abaixo do máximo
        assertTrue(over.bar("+10 Combat (90,000,000/0)").isEmpty(), "a primeira leitura depois disso só guarda");
    }
}
