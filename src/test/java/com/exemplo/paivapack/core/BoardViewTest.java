package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class BoardViewTest {
    private static final List<String> HUB = List.of("§712/23/26 §8m12AB", "  ", " §fLate Winter 4th", " §710:30pm", " §7⏣ §bVillage", "   ", "", "§fPurse: §61,234,567", "§fBits: §b3,200", " ", "§ewww.hypixel.net");

    @Test
    void sameLinesSameOrderSameColors() {
        assertEquals(List.of("§712/23/26 §8m12AB", "", "§fLate Winter 4th", "§710:30pm", "§7⏣ §bVillage", "", "§fPurse: §61,234,567", "§fBits: §b3,200"), BoardView.of(HUB, true, false));
    }

    @Test
    void theServerAndTheAddressAreChoices() {
        List<String> small = BoardView.of(HUB, false, false);
        assertEquals("§fLate Winter 4th", small.getFirst());
        assertEquals("§ewww.hypixel.net", BoardView.of(HUB, false, true).getLast());
    }

    @Test
    void nothingIsLostWhenTheLineIsUnknown() {
        assertEquals(List.of("§cNever seen §lbefore!", "9"), BoardView.of(List.of("§cNever seen §lbefore! ", "9"), false, false));
        assertEquals(List.of(), BoardView.of(List.of("", " "), true, true));
    }

    @Test
    void trimmingKeepsTheColors() {
        assertEquals("§a§lum dois", Legacy.trim("§a  §lum dois  "));
    }
}
