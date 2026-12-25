package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LineupTest {
    private static Map<String, String> team(String... pairs) {
        Map<String, String> all = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) all.put(pairs[i], pairs[i + 1]);
        return all;
    }

    @Test
    void fullTeamWithTwoMages() {
        Map<String, String> team = team("Ana", "Mage", "Bia", "Mage", "Caio", "Tank", "Davi", "Archer", "Edu", "Berserk");
        assertEquals("2 Mage: Ana e Bia. Falta Healer", Lineup.problem(team));
        assertEquals(List.of(), Lineup.of(team).get("Healer"));
    }

    @Test
    void smallTeamDoesNotMissAnyone() {
        assertNull(Lineup.problem(team("Ana", "Mage", "Bia", "Tank")));
        assertEquals(2, Lineup.of(team("Ana", "Mage", "Bia", "Tank")).size());
        assertEquals("2 Tank: Ana e Bia", Lineup.problem(team("Ana", "Tank", "Bia", "Tank")));
        assertNull(Lineup.problem(Map.of()));
    }

    @Test
    void readsWhoIsReady() {
        assertEquals("Bia", Lineup.ready("[MVP+] Bia is now ready!"));
        assertEquals("Ana_1", Lineup.ready("Ana_1 is now ready!"));
        assertNull(Lineup.ready("Party > Bia: Ana is now ready!"));
    }
}
