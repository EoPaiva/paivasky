package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class DeathLossTest {
    private final DeathLoss death = new DeathLoss();

    @Test
    void whatIsGoneAfterComingBack() {
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 3, "Shining Coin", 1), 0));
        assertEquals(Map.of(), death.read(false, Map.of(), 100));
        assertEquals(Map.of(), death.read(false, Map.of(), 200));
        assertEquals(Map.of(), death.read(true, Map.of(), 300), "o inventário ainda está chegando");
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 1, "Shining Coin", 1), 900));
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 1, "Shining Coin", 1), 1_800));
        assertEquals(Map.of("Yogi Berry", 2), death.read(true, Map.of("Yogi Berry", 1, "Shining Coin", 1), 1_900));
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 1, "Shining Coin", 1), 9_000), "uma vez por morte");
    }

    @Test
    void usingIsNotLosing() {
        death.read(true, Map.of("Yogi Berry", 3), 0);
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 2), 5_000));
        assertEquals(Map.of(), death.read(true, Map.of(), 10_000));
    }

    @Test
    void whoKeepsEverythingLosesNothing() {
        death.read(true, Map.of("Yogi Berry", 3), 0);
        death.read(false, Map.of(), 100);
        death.read(true, Map.of("Yogi Berry", 3), 200);
        assertEquals(Map.of(), death.read(true, Map.of("Yogi Berry", 3), 5_000));
        // A próxima conta parte do que ele tem agora
        death.read(false, Map.of(), 6_000);
        death.read(true, Map.of(), 7_000);
        death.read(true, Map.of(), 7_100);
        assertEquals(Map.of("Yogi Berry", 3), death.read(true, Map.of(), 9_000));
    }
}
