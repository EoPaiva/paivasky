package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Um {@code ItemStack} guardado em um campo fixo é criado quando o mod abre, antes de o jogo ter os itens prontos: o jogo fecha com "Components not bound yet". */
class EarlyItemsTest {
    private static final Pattern EARLY = Pattern.compile("static final [^;=]*=(?!=)(?![^;]*->)[^;]*(?:new ItemStack\\(|getDefaultInstance\\()");

    @Test
    void theCheckWorks() {
        assertTrue(EARLY.matcher("private static final ItemStack STAR = new ItemStack(Items.STONE);").find());
        assertTrue(EARLY.matcher("static final List<ItemStack> ALL = List.of(\n new ItemStack(Items.STONE));").find());
        assertTrue(!EARLY.matcher("private static final Item STAR = Items.STONE;\n void a() { new ItemStack(STAR); }").find());
    }

    @Test
    void noItemIsMadeBeforeTheGameIsReady() throws IOException {
        List<String> early = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) if (EARLY.matcher(Files.readString(file)).find()) early.add(file.getFileName().toString());
        }
        assertEquals(List.of(), early);
    }
}
