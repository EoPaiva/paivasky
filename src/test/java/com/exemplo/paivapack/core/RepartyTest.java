package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RepartyTest {
    private final Reparty party = new Reparty();

    private void list(String leader) {
        party.ask(0);
        party.hear("-----------------------------", 100, who -> true);
        party.hear("Party Members (4)", 100, who -> true);
        party.hear("Party Leader: [MVP+] " + leader + " ●", 110, who -> true);
        party.hear("Party Moderators: [VIP] Bia ● ", 120, who -> true);
        party.hear("Party Members: Caio ● [MVP++] Duda ● ", 130, who -> true);
    }

    @Test
    void disbandsAndInvitesEveryoneOneByOne() {
        list("Ana");
        assertNull(party.next("Ana", 200), "a lista ainda pode estar chegando");
        assertEquals("p disband", party.next("Ana", 600));
        assertNull(party.next("Ana", 700));
        assertEquals("p invite Bia", party.next("Ana", 1300));
        assertEquals("p invite Caio", party.next("Ana", 2000));
        assertTrue(party.busy());
        assertEquals("p invite Duda", party.next("Ana", 2700));
        assertFalse(party.busy());
        assertEquals(3, party.people());
        assertEquals(Reparty.End.NONE, party.end());
    }

    @Test
    void onlyTheLeaderCan() {
        list("Bia");
        assertNull(party.next("Ana", 900));
        assertEquals(Reparty.End.NOT_LEADER, party.end());
        assertEquals(Reparty.End.NONE, party.end(), "só avisa uma vez");
        assertFalse(party.busy());
    }

    @Test
    void withoutAPartyThereIsNothingToDo() {
        party.ask(0);
        party.hear("You are not currently in a party.", 100, who -> true);
        assertNull(party.next("Ana", 900));
        assertEquals(Reparty.End.ALONE, party.end());
        party.ask(1000);
        assertNull(party.next("Ana", 7000));
        assertEquals(Reparty.End.SILENCE, party.end());
    }

    @Test
    void goesBackOnlyToTheSameLeaderAndSoon() {
        String invite = "-----\n[MVP+] Bia has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----";
        assertNull(party.back(invite, 0), "ninguém desfez nada");
        party.hear("[MVP+] Bia has disbanded the party!", 1000, who -> true);
        assertNull(party.back(invite.replace("Bia", "Caio"), 2000));
        assertEquals("Bia", party.back(invite, 3000));
        assertNull(party.back(invite, 4000), "só uma vez");
        party.hear("Bia has disbanded the party!", 10_000, who -> true);
        assertNull(party.back(invite, 80_000));
    }

    @Test
    void aStrangerIsNeverFollowed() {
        party.hear("Bia has disbanded the party!", 1000, who -> true);
        party.hear("Caio has disbanded the party!", 1500, who -> false);
        assertNull(party.back("Caio has invited you to join their party!", 2000));
        assertNull(party.back("Bia has invited you to join their party!", 2000), "o último grupo foi o do Caio");
    }

    @Test
    void whatAPlayerWritesIsNotTheServer() {
        party.hear("Party > [MVP+] Bia: Caio has disbanded the party!", 1000, who -> true);
        assertNull(party.back("Caio has invited you to join their party!", 2000));
    }
}
