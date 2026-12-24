package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PartyCommandsTest {

    private static String command(String message, boolean leader) {
        PartyCommands.Ask ask = PartyCommands.read(message);
        PartyCommands.Answer answer = ask == null ? null : PartyCommands.answer(ask, "Eu", leader, f -> f);
        return answer == null ? null : answer.command();
    }

    @Test void readsWhoAsks() {
        assertEquals(new PartyCommands.Ask("Ana", "warp", ""), PartyCommands.read("Party > [MVP+] Ana: !warp"));
        assertEquals(new PartyCommands.Ask("Ana", "pt", "Bia"), PartyCommands.read("Party > Ana ♲: !PT Bia"));
        assertNull(PartyCommands.read("Party > Ana: vamos !warp"));
        assertNull(PartyCommands.read("[MVP+] Ana: !warp"), "só o grupo pede");
        assertNull(PartyCommands.read("Guild > Ana: !warp"));
    }

    @Test void theLeaderIsAsked() {
        assertEquals("p warp", command("Party > Ana: !warp", true));
        assertEquals("p transfer Ana", command("Party > Ana: !pt", true));
        assertEquals("p transfer Bia", command("Party > Ana: !pt Bia", true));
        assertEquals("p settings allinvite", command("Party > Ana: !allinv", true));
        assertEquals("p kick Bia", command("Party > Ana: !kick Bia", true));
        assertNull(command("Party > Ana: !kick", true));
        assertNull(command("Party > Ana: !kick eu", true), "não me expulso");
        assertEquals("joininstance MASTER_CATACOMBS_FLOOR_SEVEN", command("Party > Ana: !m7", true));
        assertEquals("joininstance KUUDRA_INFERNAL", command("Party > Ana: !t5", true));
        assertNull(command("Party > Ana: !m8", true));
        assertNull(command("Party > Ana: !warp", false));
        assertNull(command("Party > Eu: !warp", true), "o meu próprio pedido é para os outros");
    }

    @Test void anyoneAnswers() {
        assertEquals("pc coords", command("Party > Ana: !coords", false));
        assertEquals("pc coords", command("Party > Ana: !c Eu", false));
        assertNull(command("Party > Ana: !coords Bia", false));
        assertEquals("p invite Bia", command("Party > Ana: !inv Bia", false));
        assertNull(command("Party > Ana: !inv Bia;x", false));
        assertNull(command("Party > Ana: !nada", false));
        assertFalse(command("Party > Ana: !help", false).startsWith("pc !"), "a resposta não pode virar outro pedido");
        for (String one : new String[] {"ping", "tps", "fps", "area", "item", "time", "cf", "dice", "8ball"}) assertEquals("pc " + one, command("Party > Ana: !" + one, false));
        assertNull(command("Party > Ana: !dt", false));
        assertTrue(PartyCommands.answer(PartyCommands.read("Party > Ana: !dt"), "Eu", false, f -> f).button().length() > 3);
    }

    @Test void learnsTheLeader() {
        PartyCommands p = new PartyCommands();
        assertTrue(p.mayLead("Eu"));
        p.message("You have joined [MVP+] Ana's party!");
        assertFalse(p.mayLead("Eu"));
        p.message("The party was transferred to [VIP] Eu by [MVP+] Ana");
        assertTrue(p.mayLead("Eu"));
        p.message("The party was transferred to Bia because Eu left");
        assertFalse(p.mayLead("Eu"));
        p.message("Party > Bia: You left the party.");
        assertFalse(p.mayLead("Eu"));
        p.message("[MVP+] Bia has disbanded the party!");
        assertTrue(p.mayLead("Eu"));
        p.message("Party Leader: [MVP++] Ana ●");
        assertFalse(p.mayLead("Eu"));
    }

    @Test void knowsWhenThereIsAParty() {
        PartyCommands p = new PartyCommands();
        assertFalse(p.inParty());
        p.message("[VIP] Ana joined the party.");
        assertTrue(p.inParty());
        p.message("You left the party.");
        assertFalse(p.inParty());
        p.message("Party Finder > Bia joined the dungeon group! (Mage Level 32)");
        assertTrue(p.inParty());
        p.message("You are not currently in a party.");
        assertFalse(p.inParty());
    }
}
