package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.DebugText.Line;
import com.exemplo.paivapack.core.DebugText.Part;
import com.exemplo.paivapack.core.DebugText.Reading;
import java.util.List;
import org.junit.jupiter.api.Test;

class DebugTextTest {
    /** Copiadas do jogo aberto na 26.2. */
    private static final List<String> LEFT = List.of("Minecraft 26.2 (Fabric/fabric)", "119 fps T: 120 (fifo)", "", "Integrated server @ 0.6/50.0 ms, 21 tx, 1 rx", "B: 2",
            "Filtering: None", "C: 41/2616 (F) D: 5", "E: 0/1, SD: 12", "Biome: minecraft:plains", "Day #0", "Linha de outro mod", "",
            "XYZ: 0.500 / -60.00000 / 0.500", "Block: 0 -60 0", "Chunk: 0 -4 0 [0 0 in r.0.0.mca]", "Facing: south (Towards positive Z) (0.0 / 0.0)", "minecraft:overworld FC: 0",
            "Section-relative: 00 04 00", "", "Client Light: 15 (15 sky, 0 block)", "");
    private static final List<String> RIGHT = List.of("Mem: 88% 396/3932MiB", "Allocation rate: 000MiB/s", "Allocated: 14% 580MiB", "", "Java: 25.0.1",
            "CPU: 16x AMD Ryzen 7 5800H with Radeon Graphics", "Display: 1920x1080 (NVIDIA Corporation)", "NVIDIA GeForce GTX 1650/PCIe/SSE2", "OpenGL 3.3.0 NVIDIA 581.57", "",
            "§nTargeted Block: 0, -61, 0", "minecraft:grass_block", "snowy: false", "#minecraft:mineable/shovel", "", "§aSodium Renderer (0.9.4+mc26.2)", "G:3/31 I:0/16 MiB");

    private static String value(Reading r, Part part, String label) {
        return r.of(part).stream().filter(l -> l.label().equals(label)).map(Line::text).findFirst().orElse(null);
    }

    @Test void eachLineGoesToItsPart() {
        Reading r = DebugText.read(LEFT, RIGHT);
        assertEquals(119, r.fps());
        assertEquals("120 (fifo)", value(r, Part.GAME, "Limite"));
        assertEquals("0.500 -60.000 0.500", value(r, Part.PLACE, "Posição"));
        assertEquals("0 -4 0 [0 0 in r.0.0.mca]", value(r, Part.PLACE, "Chunk"));
        assertEquals("Sul +Z 0.0 / 0.0", value(r, Part.PLACE, "Olhando para"));
        assertEquals("overworld", value(r, Part.PLACE, "Dimensão"));
        assertEquals("plains", value(r, Part.WORLD, "Bioma"));
        assertEquals("15 céu 15, blocos 0", value(r, Part.WORLD, "Luz"));
        assertEquals("0.6/50.0 ms, 21 tx, 1 rx", value(r, Part.WORLD, "Servidor"));
        assertEquals("41/2616 (F) D: 5", value(r, Part.DRAWING, "Chunks à vista"));
        assertEquals("88% 396/3932MiB", value(r, Part.MACHINE, "Memória"));
        assertEquals("NVIDIA GeForce GTX 1650", value(r, Part.MACHINE, "Placa de vídeo"));
        assertEquals("OpenGL 3.3.0 NVIDIA 581.57", value(r, Part.MACHINE, "Desenha com"));
        assertEquals("0 -61 0", value(r, Part.TARGET, "Bloco"));
        assertEquals("false", value(r, Part.TARGET, "snowy"));
        assertTrue(r.of(Part.TARGET).stream().anyMatch(l -> l.text().equals("grass_block")));
    }

    /** Nada some: cada linha com texto vira uma linha, menos a dos quadros por segundo, que tem o número à parte. */
    @Test void nothingIsLost() {
        Reading r = DebugText.read(LEFT, RIGHT);
        long written = LEFT.stream().filter(l -> !l.isBlank()).count() + RIGHT.stream().filter(l -> !l.isBlank()).count();
        assertEquals(written, r.parts().values().stream().mapToInt(List::size).sum());
        assertEquals("Linha de outro mod", r.of(Part.OTHER).getFirst().text());
    }

    @Test void theChartsBecomeKeys() {
        Reading r = DebugText.read(List.of("Debug charts: [F3+1] Profiler hidden; [F3+2] FPS + TPS visible;", "[F3+3] Bandwidth + Ping hidden; [F3+4] Lightmap hidden", "To edit: press F3+F6"), List.of());
        assertEquals(5, r.of(Part.KEYS).size());
        assertEquals("F3+2 ligado", r.of(Part.KEYS).get(1).text());
        assertEquals("F3+F6", value(r, Part.KEYS, "Escolher as linhas"));
    }

    @Test void theLongestPartGivesWayFirst() {
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {3, 8, 9}, DebugText.share(new int[] {3, 50, 9}, 20));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {3, 5}, DebugText.share(new int[] {3, 5}, 20));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {1, 1}, DebugText.share(new int[] {4, 4}, -3));
        assertEquals("9% 373/3932MiB", value(DebugText.read(List.of(), List.of("Mem:  9% 373/3932MiB")), Part.MACHINE, "Memória"));
    }

    @Test void theLookSurvivesABrokenFile() {
        DebugLook look = new DebugLook();
        look.places = new java.util.ArrayList<>(java.util.Arrays.asList(null, new DebugLook.Place()));
        look.back = Double.NaN;
        look.fix();
        assertEquals(Part.values().length, look.places.size());
        assertEquals(0, look.back);
        assertFalse(look.fix().places.getLast().on);
        DebugLook.Place machine = look.places.stream().filter(p -> p.part == Part.MACHINE).findFirst().orElseThrow();
        look.move(machine, -1);
        assertTrue(look.places.indexOf(machine) < look.places.stream().map(p -> p.part).toList().indexOf(Part.TARGET));
        look.move(machine, -1);
        assertEquals(Part.values().length, look.fix().places.size());
    }
}
