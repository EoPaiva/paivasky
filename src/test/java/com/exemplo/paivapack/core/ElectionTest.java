package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ElectionTest {
    /** A resposta de verdade da API, encurtada. */
    private static final String REAL = """
            {"success":true,"lastUpdated":1798099039153,"mayor":{"key":"dungeons","name":"Paul","perks":[
            {"name":"Marauder","description":"Dungeon reward chests are §e20% §7cheaper."},{"name":"EZPZ","description":"Gain §e10 §7bonus score on dungeon runs."}],
            "minister":{"key":"pets","name":"Diana","perk":{"name":"Mythological Ritual","description":"Minister Diana will sell the §fGriffin Pet§7.","minister":true}},
            "election":{"year":532,"candidates":[]}},"current":{"year":533,"candidates":[
            {"key":"fishing","name":"Marina","perks":[{"name":"Double Trouble","description":"x","minister":true}],"votes":250},
            {"key":"slayer","name":"Aatrox","perks":[{"name":"SLASHED Pricing","description":"x","minister":false}],"votes":750}]}}""";
    private static final long THEN = 1_798_099_039_153L;
    private static final long YEAR = 446_400_000;

    @Test
    void readsTheRealAnswer() {
        Election e = Election.parse(REAL);
        assertEquals("Paul", e.mayor().name());
        assertEquals("Gain 10 bonus score on dungeon runs.", e.mayor().perks().get(1).text());
        assertEquals("Mythological Ritual", e.minister().perks().getFirst().name());
        assertEquals("Aatrox", e.running().getFirst().name());
        assertEquals(0.75, e.share(e.running().getFirst()), 1e-9);
        assertTrue(e.valid(THEN));
        assertTrue(e.has("EZPZ", THEN));
        assertTrue(e.has("Mythological Ritual", THEN));
        assertFalse(e.has("Benediction", THEN));
    }

    @Test
    void theOldMayorStopsCountingAtTheChange() {
        Election e = Election.parse(REAL);
        long change = THEN + Election.changeIn(THEN);
        assertTrue(e.has("EZPZ", change - 1));
        assertFalse(e.has("EZPZ", change));
        assertEquals(YEAR, Election.changeIn(change));
    }

    @Test
    void votingOpensInSummerAndClosesInSpring() {
        assertTrue(Election.voting(THEN));
        long change = THEN + Election.changeIn(THEN);
        assertTrue(Election.voting(change - 1));
        assertFalse(Election.voting(change));
        long opens = change + Election.opensIn(change);
        assertFalse(Election.voting(opens - 1));
        assertTrue(Election.voting(opens));
    }

    @Test
    void worksWithoutMinisterOrVoting() {
        Election e = Election.parse("{\"mayor\":{\"name\":\"Jerry\",\"perks\":[],\"election\":{\"year\":532}}}");
        assertNull(e.minister());
        assertTrue(e.running().isEmpty());
        assertFalse(e.has("EZPZ", THEN));
        assertThrows(RuntimeException.class, () -> Election.parse("{\"success\":false}"));
    }
}
