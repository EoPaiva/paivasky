package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SalvageTest {
    @Test
    void essenceGrowsWithQualityAndStars() {
        assertEquals(new Salvage.Essence("DRAGON", 40), Salvage.of("Strong Dragon Chestplate", 0, 0));
        assertEquals(new Salvage.Essence("DRAGON", 60), Salvage.of("Strong Dragon Chestplate", 50, 5));
        assertEquals(new Salvage.Essence("DRAGON", 80), Salvage.of("Superior Dragon Chestplate", 0, 0));
        assertEquals(new Salvage.Essence("DRAGON", 50), Salvage.of("Holy Dragon Chestplate", 0, 0));
        assertEquals(new Salvage.Essence("SAFARI", 16), Salvage.of("Macaw Shard", 0, 0));
        assertEquals("ESSENCE_DRAGON", Salvage.of("Ender Monocle", 0, 0).id());
        assertEquals("Dragon", Salvage.of("Ender Monocle", 0, 0).name());
        assertNull(Salvage.of("Dirt", 50, 5));
    }
}
