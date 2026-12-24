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
        assertEquals("F7", party.floor());
        assertEquals("M6", Party.read(List.of("Dungeon: Master Mode The Catacombs", "Floor: Floor VI")).floor());
        assertEquals(new Party.Person("Ana_1", "Mage", 42), party.people().getFirst());
        assertFalse(Party.read(List.of(" Ana_1: Mage (42)", "Requires Catacombs Level 24!")).open());
        assertEquals(0, Party.read(List.of("Click to go back!")).members());
    }

    @Test
    void classesFromTheTabList() {
        assertEquals(Map.of("Ana_1", "Mage", "Beto", "Healer"),
                Party.classes(List.of("[312] Ana_1 (Mage XLII)", "[45] [MVP+] Beto ♲ (Healer IX)", "[200] Caio (DEAD)", "Team Deaths: 1")));
    }

    @Test
    void readsThePartyList() {
        PartyList list = new PartyList();
        String rule = "-----------------------------------------------------";
        for (String line : List.of(rule, "Party Members (4)", "", "Party Leader: [MVP+] Ana ●", "", "Party Moderators: [VIP] Bia ● ")) assertEquals(PartyList.Step.PART, list.read(line), line);
        assertEquals(PartyList.Step.PART, list.read("Party Members: [MVP++] Caio_9 ● Duda ●"));
        assertEquals(PartyList.Step.DONE, list.read(rule));
        assertEquals("Ana", list.leader());
        assertEquals(List.of("Bia", "Caio_9", "Duda"), list.others());
        assertTrue(list.complete());
        assertEquals(PartyList.Step.NOT_MINE, new PartyList().read("You are not currently in a party."));
        assertEquals(PartyList.Step.NOT_MINE, new PartyList().read("Party > Ana: Party Members (4)"));
    }
}
