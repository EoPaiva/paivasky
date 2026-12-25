package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class PartyRosterTest {
    private final PartyRoster roster = new PartyRoster();

    private void hear(String... lines) { for (String l : lines) roster.message(l, "Eu", 1000); }

    private String seen(long now) {
        return roster.list(now).stream().map(m -> m.name() + ":" + m.role() + (m.online() || m.role() == PartyRoster.Role.INVITED ? "" : ":off")).collect(Collectors.joining(" "));
    }

    @Test void theListOfTheServerReplacesWhatWasKnown() {
        hear("Velho joined the party.", "Party Members (4)", "Party Leader: [MVP++] Ana ●", "Party Moderators: [VIP] Beto ● ", "Party Members: Eu ● [MVP+] Caio ● ");
        assertEquals("Ana:LEADER Beto:MODERATOR Eu:MEMBER Caio:MEMBER", seen(1000));
    }

    @Test void whoJoinsMyPartyMakesMeTheLeader() {
        hear("[VIP] Ana joined the party.", "Party Finder > Beto joined the dungeon group! (Mage Level 30)");
        assertEquals("Eu:LEADER Ana:MEMBER Beto:MEMBER", seen(1000));
    }

    @Test void joiningAnotherPartyBringsEveryone() {
        hear("You have joined [MVP+] Ana's party!", "You'll be partying with: Beto, [VIP] Caio");
        assertEquals("Ana:LEADER Eu:MEMBER Beto:MEMBER Caio:MEMBER", seen(1000));
    }

    @Test void theLeaderWhoLeavesIsGoneAndAnotherLeads() {
        hear("You have joined Ana's party!", "You'll be partying with: Beto", "The party was transferred to [VIP] Beto because Ana left");
        assertEquals("Beto:LEADER Eu:MEMBER", seen(1000));
    }

    @Test void transferKeepsTheOldLeader() {
        hear("Ana joined the party.", "The party was transferred to Ana by Eu");
        assertEquals("Ana:LEADER Eu:MODERATOR", seen(1000));
    }

    @Test void disconnectAndReturn() {
        hear("Ana joined the party.", "[VIP] Ana has disconnected, they have 5 minutes to rejoin before they are removed from the party.");
        assertEquals("Eu:LEADER Ana:MEMBER:off", seen(1000));
        hear("Ana has rejoined.");
        assertEquals("Eu:LEADER Ana:MEMBER", seen(1000));
        hear("Ana was removed from your party because they disconnected.");
        assertEquals("Eu:LEADER", seen(1000));
    }

    @Test void anInviteLastsAMinuteOrUntilTheyJoin() {
        hear("Ana joined the party.", "[VIP] Eu invited Beto to the party! They have 60 seconds to accept.", "Eu invited [VIP] Caio to the party! They have 60 seconds to accept.");
        assertEquals("Eu:LEADER Ana:MEMBER Beto:INVITED Caio:INVITED", seen(2000));
        hear("Beto joined the party.");
        assertEquals("Eu:LEADER Ana:MEMBER Beto:MEMBER Caio:INVITED", seen(60_999));
        assertEquals("Eu:LEADER Ana:MEMBER Beto:MEMBER", seen(61_000));
    }

    @Test void theEndOfThePartyEmptiesTheList() {
        for (String end : List.of("You left the party.", "Ana has disbanded the party!", "You are not currently in a party.")) {
            hear("Ana joined the party.", end);
            assertEquals("", seen(1000), end);
        }
    }

    @Test void someoneWhoSpeaksWasAlreadyThereAndKeepsTheRole() {
        hear("Party > [MVP+] Ana: oi");
        assertEquals("Ana:MEMBER", seen(1000));
        hear("The party was transferred to Ana by Beto", "Party > Ana: agora sou eu");
        assertEquals("Ana:LEADER", seen(1000));
    }

    @Test void commonChatChangesNothing() {
        hear("[MVP+] Ana: Beto joined the party.", "Guild > Ana: You left the party.", "From Ana: Party Leader: Beto");
        assertEquals("", seen(1000));
    }
}
