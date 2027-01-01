package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Hives.Book;
import com.exemplo.paivapack.core.Hives.Hive;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class HivesTest {
    private static final long NOW = 10_000_000;
    private final Hives hives = new Hives();
    private final Book b = new Book();
    private final Hive one = Hives.ALL.get(0), two = Hives.ALL.get(1);

    @Test
    void nineteenPlaces() {
        assertEquals(19, Hives.ALL.size());
        assertEquals(19, new HashSet<>(Hives.ALL).size());
        assertEquals(new Hive(-705, 92, 225), Hives.at(-705, 92, 225));
        assertNull(Hives.at(0, 92, 0));
    }

    @Test
    void eachHasItsOwnHour() {
        assertFalse(hives.hear(b, "HIVE! You found honey", NOW), "sem clique, não se sabe de qual é");
        hives.click(one, NOW);
        assertTrue(hives.hear(b, "HIVE! You found honey", NOW + 200));
        assertEquals(18, Hives.full(b, NOW + 200));
        assertEquals(Hives.REFILL, Hives.left(b, one, NOW + 200));
        assertTrue(Hives.full(b, two, NOW + 200));
        hives.click(two, NOW + 60_000);
        assertFalse(hives.hear(b, "HIVE! You found honey", NOW + 65_001), "o clique já passou");
        assertTrue(Hives.full(b, one, NOW + 200 + Hives.REFILL));
        assertFalse(Hives.full(b, one, NOW + 199 + Hives.REFILL));
    }

    @Test
    void theQueenFillsItBack() {
        hives.click(one, NOW);
        hives.hear(b, "HIVE! honey", NOW);
        assertTrue(hives.hear(b, "QUEEN BEE! The hive refilled", NOW + 1000));
        assertTrue(Hives.full(b, one, NOW + 1000));
        // A rainha chegando antes do saque
        hives.click(two, NOW + 10_000);
        assertTrue(hives.hear(b, "QUEEN BEE! The hive refilled", NOW + 10_100));
        assertFalse(hives.hear(b, "HIVE! honey", NOW + 10_150));
        assertTrue(Hives.full(b, two, NOW + 10_200));
        assertFalse(hives.hear(b, "QUEEN BEE! The hive refilled", NOW + 60_000), "a rainha de outra pessoa");
    }

    @Test
    void theSignAboveItWins() {
        assertTrue(hives.see(b, one, "Refill in: 12m 30s", NOW));
        assertEquals(750_000, Hives.left(b, one, NOW));
        assertFalse(hives.see(b, one, "Refill in: 12m 29s", NOW + 1000), "o mesmo relógio não muda nada");
        assertTrue(hives.see(b, one, "Refill in: 45s", NOW + 2000));
        assertEquals(45_000, Hives.left(b, one, NOW + 2000));
        assertTrue(hives.see(b, one, "Click to loot!", NOW + 3000));
        assertTrue(Hives.full(b, one, NOW + 3000));
        assertFalse(hives.see(b, one, "Refill in: ", NOW));
        assertFalse(hives.see(b, one, "Refill in: 90m", NOW), "passa de uma hora");
        hives.click(two, NOW);
        hives.hear(b, "HIVE! honey", NOW);
        assertFalse(hives.see(b, two, "Click to loot!", NOW + 1500), "o texto velho ainda está lá");
        assertFalse(Hives.full(b, two, NOW + 1500));
    }

    @Test
    void tellsOnceWhenAllAreFull() {
        assertFalse(Hives.allFull(b, NOW), "nada foi saqueado");
        hives.click(one, NOW);
        hives.hear(b, "HIVE! honey", NOW);
        assertEquals(NOW + Hives.REFILL, Hives.next(b, NOW));
        assertFalse(Hives.allFull(b, NOW + 1000));
        assertTrue(Hives.allFull(b, NOW + Hives.REFILL));
        assertFalse(Hives.allFull(b, NOW + Hives.REFILL + 1000));
        assertEquals(0, Hives.next(b, NOW + Hives.REFILL + 1000));
    }

    @Test
    void theClickCountsForAWhole() {
        hives.click(one, NOW);
        assertFalse(hives.hear(b, "Ana: QUEEN BEE! oi", NOW + 100), "outra frase não é a rainha");
        assertTrue(hives.hear(b, "HIVE! honey", NOW + 5000), "cinco segundos exatos ainda valem");
        assertTrue(hives.hear(b, "QUEEN BEE! The hive refilled", NOW + 10_000));
        hives.click(two, NOW + 20_000);
        assertTrue(hives.hear(b, "QUEEN BEE! The hive refilled", NOW + 25_000));
        assertFalse(hives.hear(b, "HIVE! honey", NOW + 30_000), "o saque desta já foi desfeito");
    }

    @Test
    void aFullRoundCleansTheClocks() {
        hives.click(one, NOW);
        hives.hear(b, "HIVE! honey", NOW);
        assertTrue(Hives.allFull(b, NOW + Hives.REFILL));
        assertTrue(b.until.isEmpty());
    }

    @Test void theOnesSideBySideAreOnePlace() {
        var all = Hives.spots(Hives.ALL, -721, 91, 207.5);
        assertEquals(19, all.stream().mapToInt(Hives.Spot::amount).sum(), "nenhuma fica de fora nem conta duas vezes");
        assertEquals(new Hives.Spot(new Hive(-721, 92, 207), 3), all.get(0), "o nome fica na mais perto");
        assertEquals(List.of(3, 2, 2, 3, 2, 2, 2, 3), all.stream().map(Hives.Spot::amount).toList());
        assertEquals(List.of(new Hives.Spot(two, 1)), Hives.spots(List.of(two), 0, 0, 0));
        assertTrue(Hives.spots(List.of(), 0, 0, 0).isEmpty());
    }
}
