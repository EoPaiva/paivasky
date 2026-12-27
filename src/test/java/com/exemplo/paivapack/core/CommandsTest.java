package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Commands.Command;
import com.exemplo.paivapack.core.Commands.How;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommandsTest {
    private final Commands commands = new Commands(new Notebook());

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    @AfterEach
    void back() { Words.use("pt", ""); }

    @Test
    void everyCommandIsWellFormed() {
        Set<String> seen = new HashSet<>();
        for (Command c : Commands.all()) {
            assertTrue(seen.add(c.group() + c.line()), "repetido: " + c.line());
            assertFalse(c.line().startsWith("/"), c.line());
            assertFalse(c.pt().isBlank() || c.en().isBlank(), c.line());
            assertEquals(c.need().isEmpty(), c.needEn().isEmpty(), c.line());
            // Só o que falta completar termina aberto, e só ele diz o que falta
            assertEquals(c.how() == How.ASK, c.line().endsWith(" ") || c.line().endsWith("_"), c.line());
            assertEquals(c.how() == How.ASK, !Commands.hint(c).isEmpty(), c.line());
        }
        for (Commands.Group g : Commands.Group.values()) assertTrue(Commands.all().stream().anyMatch(c -> c.group() == g), g.name());
    }

    @Test
    void whatCannotBeUndoneNeverRunsOnAClick() {
        for (String line : List.of("clearstash", "p disband", "p leave", "lobby", "sbkickall", "setspawn")) {
            assertEquals(How.CONFIRM, Commands.all().stream().filter(c -> c.line().equals(line)).findFirst().orElseThrow().how(), line);
        }
    }

    @Test
    void searchKnowsEveryNameOfACommand() {
        assertEquals("av", commands.search("/anvil").getFirst().line());
        assertEquals("av", commands.search("av").getFirst().line());
        assertEquals("av", commands.search("bigorna").getFirst().line());
        assertEquals("st", commands.search("storage").getFirst().line());
        assertEquals("joininstance MASTER_CATACOMBS_FLOOR_", commands.search("m7").getFirst().line());
        assertEquals(List.of("av", "et", "hex", "reforges", "eg"), commands.search("reforjar").stream().map(Command::line).limit(5).sorted(java.util.Comparator.comparingInt(List.of("av", "et", "hex", "reforges", "eg")::indexOf)).toList());
        assertTrue(commands.search(" / ").isEmpty());
        assertTrue(commands.search("xyzxyz").isEmpty());
    }

    @Test
    void theMostUsedComeFirst() {
        Command bz = commands.search("bz").getFirst();
        Command hex = commands.search("hex").getFirst();
        commands.used(hex);
        commands.used(hex);
        commands.used(bz);
        assertEquals(List.of(hex, bz), commands.favorites(5));
        assertEquals(List.of(hex), commands.favorites(1));
    }

    @Test
    void findsByAnyOfItsNamesWithTheModFirst() {
        assertEquals("mes", Commands.named("month").line());
        assertEquals("mes", Commands.named(" MES ").line());
        assertEquals("bz", Commands.named("bz").line(), "o que abre direto vem antes do que pede um nome");
        assertEquals(Commands.Group.MOD, Commands.named("ps").group());
        org.junit.jupiter.api.Assertions.assertNull(Commands.named("naoexiste"));
        org.junit.jupiter.api.Assertions.assertNull(Commands.named(""));
    }
}
