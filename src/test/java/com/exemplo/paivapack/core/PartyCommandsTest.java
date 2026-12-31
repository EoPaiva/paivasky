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
        assertEquals("joininstance CATACOMBS_ENTRANCE", command("Party > Ana: !f0", true));
    }

    @Test void theLeaderCanAskToo() {
        assertEquals("joininstance CATACOMBS_FLOOR_ONE", command("Party > Eu: !f1", true));
        assertEquals("p warp", command("Party > Eu: !warp", true));
        assertEquals("p transfer Bia", command("Party > Eu: !pt Bia", true));
        assertNull(command("Party > Eu: !pt", true), "passar para mim mesmo não faz nada");
        assertNull(command("Party > Eu: !f1", false));
        assertNull(command("Party > Eu: !coords", true), "a minha pergunta é para os outros");
        assertNull(command("Party > Eu: !inv Bia", true));
    }

    @Test void anyoneAnswers() {
        assertEquals("pc [PaivaSky] coords", command("Party > Ana: !coords", false));
        assertEquals("pc [PaivaSky] coords", command("Party > Ana: !c Eu", false));
        assertNull(command("Party > Ana: !coords Bia", false));
        assertEquals("p invite Bia", command("Party > Ana: !inv Bia", false));
        assertNull(command("Party > Ana: !inv Bia;x", false));
        assertNull(command("Party > Ana: !nada", false));
        assertFalse(command("Party > Ana: !help", false).startsWith("pc !"), "a resposta não pode virar outro pedido");
        for (String one : new String[] {"ping", "tps", "fps", "area", "item", "time", "cf", "dice", "8ball"}) assertEquals("pc [PaivaSky] " + one, command("Party > Ana: !" + one, false));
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

    @Test void whoeverOpensThePartyLeadsIt() {
        PartyCommands p = new PartyCommands();
        assertFalse(p.leads("Eu"), "sem saber quem é, não é certo");
        p.message("[VIP] Ana joined the party.");
        assertTrue(p.leads("Eu"), "o primeiro a entrar no meu grupo");
        p.message("Caio joined the party.");
        assertTrue(p.leads("Eu"));
        p.message("The party was transferred to Ana by Eu");
        assertFalse(p.leads("Eu"));
        p.message("You left the party.");
        p.message("Party Finder > Your party has been queued in the dungeon finder!");
        assertTrue(p.leads("Eu"));
        p.message("You are not this party's leader!");
        assertFalse(p.leads("Eu") || p.mayLead("Eu"), "o Hypixel disse que não sou");
        p.message("You left the party.");
        p.message("You have joined [VIP] Ana's party!");
        p.message("Caio joined the party.");
        assertFalse(p.leads("Eu"));
    }

    @Test void theLeadersCommandsRunByThemselves() {
        assertTrue(PartyCommands.alone("p warp", true));
        assertTrue(PartyCommands.alone("p kick Bia", true));
        assertFalse(PartyCommands.alone("p warp", false), "sem certeza de quem é o líder, só o botão");
        assertFalse(PartyCommands.alone("joininstance KUUDRA_HOT", false));
        assertTrue(PartyCommands.alone("pc Ping: 40 ms", false), "responder não depende de ser o líder");
        assertTrue(PartyCommands.alone("p invite Bia", false));
    }

    @Test void whoWasNotSeenComingInIsAStranger() {
        PartyCommands p = new PartyCommands();
        p.message("Party Leader: [MVP+] Eu ●");
        p.message("Party Members: [VIP] Zeca ●");
        assertTrue(p.stranger("Zeca", "Eu"), "o jogo reabriu: ninguém sabe de onde ele veio");
        p.message("Party Finder > Bia joined the dungeon group! (Mage Level 32)");
        p.message("Bia joined the party.");
        assertTrue(p.stranger("Bia", "Eu"), "veio do Party Finder, mesmo com as duas mensagens");
        p.message("You have joined [VIP] Ana's party!");
        assertFalse(p.stranger("Ana", "Eu"), "eu aceitei o convite dela");
    }

    @Test void strangersDoNotRunTheParty() {
        PartyCommands p = new PartyCommands();
        p.message("[VIP] Ana joined the party.");
        p.message("Party Finder > Zeca joined the dungeon group! (Mage Level 32)");
        assertFalse(p.stranger("Ana", "Eu"));
        assertTrue(p.stranger("zeca", "Eu"));
        p.message("You left the party.");
        assertTrue(p.stranger("Ana", "Eu"), "o grupo acabou");
        p.message("Zeca joined the party.");
        assertFalse(p.stranger("Zeca", "Eu"), "em outro grupo ele pode ser convidado");
        p.message("Party Finder > Eu joined the dungeon group! (Mage Level 32)");
        assertTrue(p.stranger("Ana", "Eu"), "fui eu que entrei no grupo de alguém");
        for (String c : new String[] {"p invite Bia", "p transfer Zeca", "p kick Ana", "p promote Zeca", "p demote Ana", "p settings allinvite"}) assertTrue(PartyCommands.careful(c), c);
        for (String c : new String[] {"p warp", "joininstance KUUDRA_HOT", "pc oi"}) assertFalse(PartyCommands.careful(c), c);
    }

    @Test void aFloodOfRequestsStops() {
        PartyCommands.Pace pace = new PartyCommands.Pace();
        assertTrue(pace.take(10_000));
        assertFalse(pace.take(10_500), "um de cada vez");
        int ran = 0;
        for (long t = 12_000; t < 40_000; t += 1500) if (pace.take(t)) ran++;
        assertEquals(7, ran, "no máximo oito em trinta segundos");
        assertTrue(pace.take(60_000));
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
