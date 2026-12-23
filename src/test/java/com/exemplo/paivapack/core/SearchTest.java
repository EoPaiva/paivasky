package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SearchTest {
    @Test void ignoresCaseAccentsAndColorCodes() {
        assertTrue(Search.matches("Poção de Força", "pocao"));
        assertTrue(Search.matches("§5Aspect of the End", "ASPECT"));
        assertTrue(Search.matches("Hyper§6ion", "hyperion"));
    }

    @Test void everyWordMustAppearInAnyOrder() {
        assertTrue(Search.matches("Enchanted Diamond Block", "block ench"));
        assertFalse(Search.matches("Enchanted Diamond", "block ench"));
    }

    @Test void emptySearchIsOff() {
        assertTrue(Search.isEmpty("   "));
        assertFalse(Search.isEmpty(" a "));
    }

    @Test void blankNamesNeverMatch() {
        assertFalse(Search.matches(" ", "a"));
    }
}
