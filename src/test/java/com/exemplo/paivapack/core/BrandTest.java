package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class BrandTest {
    @Test
    void oneMarkAtTheStart() {
        assertEquals("pc [PaivaSky] 300 score", Brand.party("300 score"));
        assertEquals("[PaivaSky] oi", Brand.marked("[PaivaSky] [PaivaSky] oi"), "a marca não se repete");
        assertEquals("[PaivaSky] falei com [PaivaSky]", Brand.marked("falei com [PaivaSky]"), "só a do começo é tirada");
    }

    @Test
    void theMarkCountsInTheLimit() {
        String long_ = Brand.party("a".repeat(400));
        assertEquals(256, long_.length());
        assertTrue(long_.startsWith("pc [PaivaSky] aaa") && long_.endsWith("a…"));
        assertEquals("pc [PaivaSky] " + "a".repeat(242), Brand.party("a".repeat(242)), "o que cabe sai inteiro");
        assertTrue(Brand.party(PartyCommands.ALL).endsWith(PartyCommands.ALL), "a lista de comandos cabe com a marca");
    }

    /** Coordenadas com a marca seguem marcando no mapa de quem recebe. */
    @Test
    void coordinatesAreStillRead() {
        Coords at = Coords.find(Brand.marked("x: 1, y: 70, z: -3 | Boss")).getFirst();
        assertEquals(List.of(1, 70, -3), List.of(at.x(), at.y(), at.z()));
    }

    /** Ninguém monta uma fala na party por fora: ela sairia sem a marca. */
    @Test
    void nothingTalksWithoutIt() throws IOException {
        Pattern bare = Pattern.compile("\"/?pc [^\"]*\"");
        // O que o jogador escreve (a lista de comandos, a aba do chat) e o código do Kuudra que outros mods leem
        List<String> allowed = List.of("Brand.java", "Commands.java", "ChatLine.java", "PartyCommands.java", "Kuudra.java");
        int seen = 0;
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                boolean talks = bare.matcher(Files.readString(file)).find();
                if (talks) seen++;
                assertFalse(talks && !allowed.contains(file.getFileName().toString()), file + " fala na party sem Brand.party");
            }
        }
        assertTrue(seen >= 4, "a busca não achou nem os que existem");
    }
}
