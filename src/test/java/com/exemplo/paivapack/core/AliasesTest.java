package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class AliasesTest {
    private final List<Alias> all = List.of(new Alias("/g", "/warp garden"), new Alias("w", "warp"),
            new Alias("", "/pets"), new Alias("x", ""), new Alias("warp", "/g"));

    @Test void expandsAndKeepsTheRest() {
        assertEquals("warp garden", Aliases.expand(all, "g"));
        assertEquals("warp garden", Aliases.expand(all, "G"));
        assertEquals("warp hub now", Aliases.expand(all, "w hub now"));
    }

    @Test void leavesOtherCommandsAlone() {
        for (String c : new String[] {"gg", "pets", "x", "party g", ""}) assertEquals(c, Aliases.expand(all, c));
    }

    @Test void neverLoops() { assertEquals("g", Aliases.expand(all, "warp")); }

    @Test void duplicates() {
        Alias one = new Alias("/g", "/pets");
        assertTrue(Aliases.duplicated(List.of(one, new Alias("G", "/ec")), one));
        assertFalse(Aliases.duplicated(all, all.getFirst()));
        assertFalse(Aliases.duplicated(List.of(new Alias("", "a"), all.get(2)), all.get(2)));
    }
}
