package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PartyTest {
    @Test
    void readsMembersAndMissingClasses() {
        List<String> lore = List.of("Dungeon: The Catacombs", "Floor: Floor VII", "", "Members: ", " Ana_1: Mage (42)", " Beto: Archer (38)", " Empty",
                " Empty", " Empty", "", "Click to join!");
        Party party = Party.read(lore);
        assertEquals(2, party.members());
        assertTrue(party.open());
        assertEquals(List.of("Berserk", "Healer", "Tank"), party.missing());
        assertFalse(Party.read(List.of(" Ana_1: Mage (42)", "Requires Catacombs Level 24!")).open());
        assertEquals(0, Party.read(List.of("Click to go back!")).members());
    }

    @Test
    void classesFromTheTabList() {
        assertEquals(Map.of("Ana_1", "Mage", "Beto", "Healer"),
                Party.classes(List.of("[312] Ana_1 (Mage XLII)", "[45] [MVP+] Beto ♲ (Healer IX)", "[200] Caio (DEAD)", "Team Deaths: 1")));
    }
}
