package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
