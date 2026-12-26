package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WikiTest {
    @Test
    void searchesByNameBecauseTheCodeHasNoPage() {
        assertEquals("https://hypixelskyblock.minecraft.wiki/index.php?search=Necron%27s+Handle", Wiki.page("Necron's Handle"));
        assertEquals("https://hypixelskyblock.minecraft.wiki/index.php?search=Hyperion", Wiki.page("§6Hyperion ✪✪✪"));
    }
}
