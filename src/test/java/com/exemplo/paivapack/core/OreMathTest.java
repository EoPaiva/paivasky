package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OreMathTest {
    private final Map<List<Integer>, Integer> ores = new HashMap<>();
    private final Map<List<Integer>, Boolean> closed = new HashMap<>();
    private final OreMath.Rock rock = new OreMath.Rock() {
        @Override public int ore(int x, int y, int z) { return ores.getOrDefault(List.of(x, y, z), 0); }
        @Override public boolean open(int x, int y, int z) { return !closed.containsKey(List.of(x, y, z)); }
    };

    private void ore(int x, int y, int z, int id) { ores.put(List.of(x, y, z), id); }

    private int free(double feet) { return OreMath.rings(rock, 0, 10, 0, feet).stream().mapToInt(List::size).sum(); }

    @Test
    void onlyTheSameOreThatTouchesAir() {
        ore(0, 10, 0, 1);
        ore(1, 10, 0, 1);
        ore(0, 10, 1, 2);
        ore(-1, 10, 0, 1);
        closed.put(List.of(-1, 10, 0), true);
        assertEquals(1, free(0));
    }

    @Test
    void oneBlockUpOrDownAndNeverUnderTheFeet() {
        for (int y = 7; y <= 13; y++) ore(1, y, 0, 1);
        ore(0, 10, 0, 1);
        assertEquals(3, free(0), "um acima, um abaixo e o do lado");
        assertEquals(2, free(10), "o bloco está na altura dos pés: o de baixo não quebra");
        assertEquals(3, free(11), "minerando abaixo dos pés, o de baixo volta a valer");
        assertEquals(2, free(9.5), "nem com os pés em meio bloco");
    }

    @Test
    void theNearestRingGoesFirst() {
        ore(0, 10, 0, 1);
        ore(1, 10, 1, 1);
        ore(2, 10, 0, 1);
        ore(3, 10, 0, 1);
        ore(4, 10, 0, 1);
        var rings = OreMath.rings(rock, 0, 10, 0, 0);
        assertEquals(List.of(1, 1, 1), rings.stream().map(List::size).toList(), "o quarto anel nunca quebra");
        assertEquals(1, OreMath.likely(rings, 100).size());
        assertEquals(2, OreMath.likely(rings, 101).size());
        assertEquals(0, OreMath.likely(rings, 0).size());
        assertEquals(1, OreMath.likely(rings, 100).getFirst()[0]);
    }

    @Test
    void howManyMore() {
        assertEquals(2.59, OreMath.extra(259, 20), 1e-9);
        assertEquals(2, OreMath.extra(259, 2), 1e-9, "só há dois para levar");
        assertEquals(0, OreMath.extra(259, 0), 1e-9);
        assertEquals(0.4, OreMath.extra(40, 5), 1e-9);
        assertEquals(3, OreMath.extra(300, 3), 1e-9);
    }

    @Test
    void timeToBreak() {
        assertEquals(15, OreMath.ticks(1500, 3000));
        assertEquals(4, OreMath.ticks(500, 5000), "não passa de quatro tiques");
        assertEquals(4, OreMath.ticks(500, 30_000));
        assertEquals(1, OreMath.ticks(500, 30_001), "quebra na hora");
        assertEquals(24, OreMath.ticks(800, 1000));
    }

    @Test
    void moreBlocksBeatASofterOneWhenItPays() {
        double alone = OreMath.perHour(1, OreMath.ticks(500, 2000), 0), rich = OreMath.perHour(3.5, OreMath.ticks(1500, 2000), 0);
        assertTrue(rich > alone);
        assertTrue(OreMath.perHour(1.2, OreMath.ticks(500, 2000), 0) > OreMath.perHour(1.4, OreMath.ticks(1500, 2000), 0), "poucos a mais não pagam o bloco duro");
        assertEquals(OreMath.perHour(2, 8, 0), OreMath.perHour(2, 8, Math.toRadians(30)), 1e-9);
        assertTrue(OreMath.perHour(2, 8, Math.toRadians(90)) < OreMath.perHour(2, 8, 0) * 0.6, "virar a câmera custa tempo");
        assertEquals(72_000 * 3 / 13.0, OreMath.perHour(3, 10, 0), 1e-6);
    }

    @Test
    void readingTheStats() {
        assertEquals(259, OreMath.stat("Mining Spread: ▚259", "Mining Spread"));
        assertEquals(1234.5, OreMath.stat(" ▚ Mining Spread 1,234.5", "Mining Spread"));
        assertEquals(1500, OreMath.stat("Mining Speed: ⸕1,500", "Mining Speed"));
        assertEquals(17.6, OreMath.stat("Gemstone Spread: ▚17.6", "Gemstone Spread"));
        assertEquals(-1, OreMath.stat("Gemstone Spread: ▚17.6", "Mining Spread"));
        assertEquals(-1, OreMath.stat("Mining Speed: +850", "Mining Speed"), "o bônus de um item não é o total");
        assertEquals(-1, OreMath.stat("▚ Mining Spread for 5 seconds", "Mining Spread"));
    }
}
