package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class PartyTurnTest {
    private static final List<String> PARTY = List.of("Caio", "ana", "Beto");

    @Test
    void onlyOneOfTwoComputersAnswers() {
        PartyTurn ana = new PartyTurn();
        PartyTurn beto = new PartyTurn();
        assertEquals("0 1 2", PartyTurn.place("Ana", PARTY) + " " + PartyTurn.place("Beto", PARTY) + " " + PartyTurn.place("Caio", PARTY));
        ana.ask("sparkling dora", "Dora", 0, 0);
        beto.ask("sparkling dora", "Dora", 1, 0);
        ana.ready("sparkling dora", "Dora: 3/37", 2000);
        beto.ready("sparkling dora", "Dora: 3/37", 2000);
        assertEquals("Dora: 3/37", ana.next(2000));
        assertNull(beto.next(2000), "ainda não é a vez");
        beto.heard("Ana", "[PaivaSky] Dora: 3/37", "Beto");
        assertNull(beto.next(9000));
        assertNull(ana.next(9000), "uma vez só");
    }

    @Test
    void whoIsNextAnswersWhenTheFirstCannot() {
        PartyTurn beto = new PartyTurn();
        beto.ask("k", "Dora", 1, 0);
        beto.ready("k", "Dora: 3/37", 100);
        beto.heard("Caio", "Dora é boa", "Beto");
        beto.heard("Caio", "[SM] Doralice: 3", "Beto");
        assertNull(beto.next(599));
        assertEquals("Dora: 3/37", beto.next(600), "uma conversa não é uma resposta");
        assertFalse(beto.ask("k", "Dora", 1, 9999), "a mesma pergunta logo em seguida");
        assertTrue(beto.ask("k", "Dora", 1, 10_000));
        beto.ready("k", null, 10_100);
        assertNull(beto.next(20_000));
        beto.ask("j", "Dora", 0, 30_000);
        assertNull(beto.next(61_000));
        beto.ready("j", "Dora: 1", 61_000);
        assertNull(beto.next(70_000), "tarde demais");
    }

    @Test
    void aLongListIsSplitBetweenNames() {
        List<String> names = java.util.stream.IntStream.range(0, 37).mapToObj(i -> "Criatura " + i).toList();
        List<String> parts = PartyTurn.split("Dora: " + String.join(", ", names), Brand.ROOM);
        assertEquals(3, parts.size());
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            String head = "Dora " + (i + 1) + "/3: ";
            assertTrue(parts.get(i).startsWith(head), parts.get(i));
            assertFalse(Brand.party(parts.get(i)).endsWith("…"), "coube inteira");
            all.append(i == 0 ? "" : ", ").append(parts.get(i).substring(head.length()));
        }
        assertEquals(String.join(", ", names), all.toString());
        PartyTurn t = new PartyTurn();
        t.ask("k", "Dora", 0, 0);
        t.ready("k", "Dora: " + String.join(", ", names), 0);
        assertNotNull(t.next(2000));
        t.heard("Beto", "[PaivaSky] Dora: 1", "Ana");
        assertNull(t.next(3000), "uma de cada vez");
        assertNotNull(t.next(3500), "quem começou termina");
    }

    @Test
    void anAnswerIsNeverReadAsAQuestion() { for (String a : List.of("Dora: 3/37", "!sparkling Dora")) assertNull(PartyCommands.read("Party > Ana: " + Brand.marked(a))); }
}
