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

    /** Um comando do mod com o nome de um do Hypixel tomaria o lugar dele. O /shards já foi assim. */
    @Test
    void theModNeverTakesAGameCommand() throws java.io.IOException {
        Set<String> game = new HashSet<>(Set.of("shards"));
        Commands.all().stream().filter(c -> c.group() != Commands.Group.MOD).forEach(c -> {
            game.add(c.line().strip().split(" ")[0]);
            game.addAll(List.of(c.also().split(" ")));
        });
        game.removeIf(n -> n.isEmpty() || n.matches("f[1-7]")); // f1 a f7 são só palavras para achar o /joininstance na busca
        assertTrue(game.contains("hotm") && game.contains("wd"), "a lista do jogo não foi lida");
        String code = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/com/exemplo/paivapack/PaivaPack.java"));
        Set<String> ours = new HashSet<>();
        var names = java.util.regex.Pattern.compile("literal\\(\"([a-z0-9]+)\"\\)|new String\\[\\] \\{([^}]*)}").matcher(code);
        while (names.find()) for (String one : (names.group(1) != null ? names.group(1) : names.group(2)).split("[^a-z0-9]+")) ours.add(one);
        assertTrue(ours.contains("orcamento") && ours.contains("pv"), "os comandos do mod não foram lidos");
        ours.retainAll(game);
        assertEquals(Set.of(), ours);
    }

    /** O segundo com o mesmo nome tomaria o lugar do primeiro, sem erro nenhum: a busca do Bazar já tomou o do /find. */
    @Test
    void noTwoCommandsOfTheModShareAName() throws java.io.IOException {
        String code = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/com/exemplo/paivapack/PaivaPack.java"));
        var lists = java.util.regex.Pattern.compile("dispatcher\\.register\\(ClientCommands\\.literal\\(\"([a-z0-9]+)\"\\)|for \\(String name : new String\\[] \\{([^}]*)}").matcher(code);
        java.util.List<String> all = new java.util.ArrayList<>();
        while (lists.find()) for (String one : (lists.group(1) != null ? lists.group(1) : lists.group(2)).replaceAll("[\" ]", "").split(",")) all.add(one);
        assertTrue(all.contains("pv") && all.contains("achar") && all.size() > 60, "os comandos do mod não foram lidos: " + all.size());
        Set<String> seen = new HashSet<>();
        assertEquals(List.of(), all.stream().filter(n -> !seen.add(n)).toList());
    }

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
