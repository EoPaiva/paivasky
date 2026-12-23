package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossOwnersTest {
    @Test
    void readsTheOwnerFromTheSign() {
        assertEquals("Ana_99", BossOwners.owner("Spawned by: Ana_99"));
        assertEquals("Ana", BossOwners.owner("§eSpawned by: §b[MVP§c+§b] Ana"));
        assertNull(BossOwners.owner("☠ Revenant Horror 10M❤"));
        assertNull(BossOwners.owner("Spawned by: "));
    }

    @Test
    void sameBossIsNewOnlyOnce() {
        BossOwners owners = new BossOwners();
        assertTrue(owners.seen("Ana", 0));
        assertFalse(owners.seen("Ana", 500));
        assertTrue(owners.seen("Bia", 500));
        assertFalse(owners.seen("Ana", 9_000), "sumiu da vista por pouco tempo");
        assertTrue(owners.seen("Ana", 60_000), "outro boss");
    }

    @Test
    void resetForgets() {
        BossOwners owners = new BossOwners();
        owners.seen("Ana", 0);
        owners.reset();
        assertTrue(owners.seen("Ana", 1));
    }
}
