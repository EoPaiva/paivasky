package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CritterNamesTest {
    @Test
    void onlyTheWholeNameChanges() {
        Map<String, String> names = Map.of("Wumpa", "Pé $1 Grande", "Gazer", "Olho");
        assertEquals("Um Pé $1 Grande e um Olho, Gazers não", CritterNames.swap(names, "Um Wumpa e um Gazer, Gazers não"));
        assertFalse(CritterNames.has(Map.of("Gazer", "Olho"), "Gazers"));
        assertEquals("Wumpa", CritterNames.swap(Map.of(), "Wumpa"));
    }
}
