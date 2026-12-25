package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FancyNameTest {
    @Test
    void typedCodesBecomeColorsAndStyles() {
        FancyName n = FancyName.typed("&6&lHype &#12ab9fazul & rosa");
        assertEquals("Hype azul & rosa", n.plain());
        assertEquals(List.of(new FancyName.Run("Hype ", 0xFFAA00, FancyName.BOLD), new FancyName.Run("azul & rosa", 0x12AB9F, 0)), n.runs());
        assertEquals("P&G", FancyName.typed("P&G").plain());
    }

    @Test
    void whatIsSavedComesBackTheSame() {
        FancyName n = FancyName.typed("&aA&l&oB&rC&#010203D");
        assertEquals(n, FancyName.read(n.saved()));
        assertEquals("A&b", FancyName.read(FancyName.read("A&b").saved()).plain(), "o que foi escrito com & não vira cor depois de salvo");
        assertEquals("", FancyName.read(null).plain());
    }

    @Test
    void onlyTheChosenLettersChange() {
        FancyName n = FancyName.typed("&6Espada").color(1, 3, 0xFF0000).mark(2, 4, FancyName.BOLD, true);
        assertEquals(List.of(new FancyName.Run("E", 0xFFAA00, 0), new FancyName.Run("s", 0xFF0000, 0), new FancyName.Run("p", 0xFF0000, FancyName.BOLD),
                new FancyName.Run("a", 0xFFAA00, FancyName.BOLD), new FancyName.Run("da", 0xFFAA00, 0)), n.runs());
        assertTrue(n.has(2, 4, FancyName.BOLD));
        assertFalse(n.has(1, 4, FancyName.BOLD));
        assertEquals(n, n.color(4, 4, 0));
    }

    @Test
    void theGradientGoesFromOneColorToTheOther() {
        FancyName n = FancyName.typed("abc").gradient(0, 3, 0xFF0000, 0x0000FF);
        assertEquals(3, n.runs().size());
        assertEquals(0xFF0000, n.runs().get(0).color());
        assertEquals(0x0000FF, n.runs().get(2).color());
        assertEquals(0xFF0000, FancyName.typed("a").gradient(0, 1, 0xFF0000, 0x0000FF).runs().getFirst().color());
    }

    @Test
    void typingKeepsTheColorsOfTheRest() {
        FancyName n = FancyName.typed("&6Boa &cEspada");
        assertEquals(List.of(new FancyName.Run("Boa ", 0xFFAA00, 0), new FancyName.Run("Espadona", 0xFF5555, 0)), n.retype("Boa Espadona").runs());
        assertEquals(List.of(new FancyName.Run("Boa", 0xFFAA00, 0), new FancyName.Run("Espada", 0xFF5555, 0)), n.retype("BoaEspada").runs());
        assertEquals(0xFFAA00, n.retype("Muito Boa Espada").runs().getFirst().color());
        assertEquals("", n.retype("").plain());
        assertEquals(0xFFFFFF, n.retype("").retype("x").runs().getFirst().color());
    }

    @Test
    void anEmojiIsNeverSplit() {
        FancyName n = FancyName.typed("😀a").gradient(0, 3, 0xFF0000, 0x0000FF);
        assertEquals("😀", n.runs().getFirst().text());
    }
}
