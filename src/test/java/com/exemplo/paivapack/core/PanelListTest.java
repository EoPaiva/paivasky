package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A lista inteira de painéis, lida do código: um painel novo entra aqui sozinho. */
class PanelListTest {
    private static List<String> ids() throws IOException {
        Pattern made = Pattern.compile("new (?:Panel|Finds|Live)\\(\\s*\"([^\"]+)\"");
        Pattern own = Pattern.compile("class \\w+ extends (?:Map)?Panel \\{.*?super\\(\"([^\"]+)\"", Pattern.DOTALL);
        List<String> all = new ArrayList<>();
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String code = Files.readString(file);
                made.matcher(code).results().forEach(m -> all.add(m.group(1)));
                own.matcher(code).results().forEach(m -> all.add(m.group(1)));
            }
        }
        assertTrue(all.size() >= 118, "a busca achou só " + all.size() + " painéis");
        return all;
    }

    @Test
    void eachPanelExistsOnce() throws IOException {
        List<String> all = ids();
        Set<String> seen = new HashSet<>();
        assertEquals(List.of(), all.stream().filter(id -> !seen.add(id)).toList(), "painel com o nome repetido");
        String groups = Files.readString(Path.of("src/main/java/com/exemplo/paivapack/hud/PanelGroup.java"));
        String listed = groups.substring(groups.indexOf("GENERAL,"), groups.indexOf("private final"));
        List<String> unknown = Pattern.compile("\"([^\"]+)\"").matcher(listed).results().map(m -> m.group(1)).filter(id -> !seen.contains(id)).toList();
        assertEquals(List.of(), unknown, "um grupo do editor cita um painel que não existe");
    }

    /** Um arquivo com os campos que a 0.3.12 gravava: o lugar, o tamanho e o estilo de cada painel seguem iguais, também depois de salvar e de trocar de layout. */
    @Test
    void anOldFileKeepsEveryPanel(@TempDir Path dir) throws IOException {
        List<String> all = ids();
        StringBuilder places = new StringBuilder(), looks = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            String comma = i == 0 ? "" : ",", id = '"' + all.get(i) + '"';
            places.append(comma).append(id).append(":{\"x\":").append(x(i)).append(",\"y\":").append(y(i)).append(",\"scale\":1}");
            looks.append(comma).append(id).append(":{\"size\":").append(size(i)).append(",\"opacity\":0.5,\"title\":false,\"rimColor\":").append(i).append(",\"hidden\":[\"linha ").append(i).append("\"]}");
        }
        Path file = dir.resolve("paivapack.json");
        Files.writeString(file, "{\"panels\":{" + places + "},\"looks\":{" + looks + "}}");
        Config c = Config.load(file, dir.resolve("nada"));
        same(all, c, "ao abrir");
        assertEquals(Layouts.GENERAL, c.layoutNow);
        assertTrue(c.hiddenPanels.isEmpty() && c.lockedPanels.isEmpty(), "ninguém some nem trava sozinho");
        c.save();
        c = Config.load(file, dir.resolve("nada"));
        same(all, c, "depois de salvar");
        String other = Layouts.add(c, "Outro", Layouts.state(c, Layouts.GENERAL));
        assertTrue(Layouts.go(c, other));
        c.panels.clear();
        c.looks.clear();
        assertTrue(Layouts.go(c, Layouts.GENERAL));
        same(all, c, "na volta de outro layout");
    }

    private static double x(int i) { return (i + 1) / 200.0; }

    private static double y(int i) { return 1 - (i + 1) / 200.0; }

    private static double size(int i) { return i % 2 == 0 ? 1.3 : 0.8; }

    private static void same(List<String> all, Config c, String when) {
        assertEquals(all.size(), c.panels.size(), when);
        for (int i = 0; i < all.size(); i++) {
            String id = all.get(i), what = id + " " + when;
            Place p = c.panels.get(id);
            PanelLook look = c.seen(id);
            assertEquals(x(i), p.x, 1e-9, what);
            assertEquals(y(i), p.y, 1e-9, what);
            assertEquals(size(i), look.size, 1e-9, what);
            assertEquals(0.5, look.opacity, 1e-9, what);
            assertFalse(look.title, what);
            assertEquals(i, look.rimColor, what);
            assertEquals(List.of("linha " + i), look.hidden, what);
        }
    }
}
