package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NeedsTest {
    private static final Tree ME = Tree.parse("""
            {"stats":{"slayer":{"bosses":{"zombie":{"level":6}}},"mining":{"hotmLevel":5},"fishing":{"trophyRank":"silver"}}}""");

    @Test void readable() { assertEquals("Zombie Slayer 7, HOTM 5, Trophy Fishing Gold", Needs.label("slayer zombie 7;hotm 5;trophy LAVA GOLD")); }

    @Test void redOnlyWhenTheProfileShowsIt() {
        assertTrue(Needs.missing("slayer zombie 7", ME));
        assertFalse(Needs.missing("slayer zombie 6", ME));
        assertTrue(Needs.missing("slayer wolf 1", ME), "um slayer que nunca foi feito não aparece no perfil");
        assertFalse(Needs.missing("hotm 5", ME));
        assertTrue(Needs.missing("hotm 6;slayer zombie 1", ME));
        assertTrue(Needs.missing("trophy LAVA GOLD", ME));
        assertFalse(Needs.missing("trophy LAVA SILVER", ME));
        assertFalse(Needs.missing("trophy FROG GOLD", ME), "o perfil não conta este");
        assertFalse(Needs.missing("slayer zombie 9", Tree.NOTHING), "sem o perfil não se sabe");
        assertFalse(Needs.missing("", ME));
    }
}
