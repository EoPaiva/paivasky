package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * No Minecraft do jogador, {@code level.hasChunk} e {@code level.hasChunkAt} respondem sempre que sim, e o que não chegou do servidor é lido
 * como ar: uma porta fechada parece aberta. Quem sabe a verdade é {@code level.getChunkSource().hasChunk} ou {@code level.isLoaded}.
 */
class LoadedChunksTest {
    private static final String RIGHT = "getChunkSource().hasChunk(";

    @Test
    void nobodyAsksTheLevelThatAlwaysSaysYes() throws IOException {
        List<String> wrong = new ArrayList<>();
        int right = 0;
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                if (text.contains(RIGHT)) right++;
                String rest = text.replace(RIGHT, "");
                if (rest.contains(".hasChunk(") || rest.contains(".hasChunkAt(")) wrong.add(file.getFileName().toString());
            }
        }
        assertEquals(List.of(), wrong);
        assertTrue(right > 5, "o teste não está lendo o código");
    }
}
