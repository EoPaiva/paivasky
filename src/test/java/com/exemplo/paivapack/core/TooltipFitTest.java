package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipFitTest {
    @Test void whatFitsStaysWhereTheGamePutIt() {
        assertFalse(TooltipFit.over(200, 270));
        assertEquals(40, TooltipFit.start(40, 200, 270, 90));
        assertEquals(0, TooltipFit.limit(200, 270));
    }

    @Test void theLongOneOpensAtTheTopAndReachesTheEnd() {
        assertTrue(TooltipFit.over(900, 270));
        assertEquals(TooltipFit.EDGE, TooltipFit.start(-633, 900, 270, 0), "abre pelo começo");
        float end = TooltipFit.start(-633, 900, 270, TooltipFit.limit(900, 270));
        assertEquals(270 - TooltipFit.EDGE, end + 900, "o fim encosta na margem de baixo");
    }

    @Test void theSizeIsAlwaysAWholeNumberOfPixels() {
        for (int gui = 1; gui <= 6; gui++) {
            assertEquals(1, TooltipFit.scale(gui, 0));
            for (int step = -9; step <= 9; step++) {
                float pixels = TooltipFit.scale(gui, step) * gui;
                assertEquals(Math.round(pixels), pixels, 0.001F);
                assertTrue(pixels >= 1 && TooltipFit.scale(gui, step) >= 0.5F && TooltipFit.scale(gui, step) <= 2, gui + " " + step);
            }
        }
    }

    @Test void theWheelStopsAtTheLastSize() {
        assertEquals(-2, TooltipFit.step(4, -9), "voltar um passo já tem de mudar o tamanho");
        assertEquals(4, TooltipFit.step(4, 9));
        assertEquals(0, TooltipFit.step(1, -1));
    }
}
