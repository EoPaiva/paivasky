package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class BriefNumbersTest {
    @Test
    void onlyBigWholeNumbersGetShort() {
        String[][] all = {{"1.234.567", "1.2M"}, {"1,234,567 coins", "1.2M coins"}, {"+84250", "+84.2k"}, {"10.000", "10k"}, {"9.999", "9.999"}, {"12.500 por 3.400.000", "12.5k por 3.4M"},
                {"12:34567", "12:34567"}, {"14.2M", "14.2M"}, {"1.240/12.000", "1.240/12.000"}, {"123 71 -45678", "123 71 -45678"}, {"F712345", "F712345"}, {"1.5", "1.5"}, {"", ""}, {"1.234.567,89", "1.234.567,89"},
                {"99999999999999999999", "99999999999999999999"}};
        for (String[] k : all) assertEquals(k[1], BriefNumbers.of(k[0]));
    }

    @Test
    void rowsFollowTheOrderAndNewOnesGoToTheEnd() {
        PanelLook look = new PanelLook();
        List<String> rows = List.of("Total", "Tempo", "Por hora", "Tempo");
        assertEquals(rows, look.sorted(rows, r -> r));
        look.move(List.of("Total", "Tempo", "Por hora"), "Por hora", -1);
        assertEquals(List.of("Total", "Por hora", "Tempo"), look.order);
        assertEquals(List.of("Total", "Por hora", "Tempo", "Tempo"), look.sorted(rows, r -> r));
        assertEquals(List.of("Por hora", "Tempo", "Nova"), look.sorted(List.of("Nova", "Tempo", "Por hora"), r -> r));
        look.move(look.order, "Total", -1);
        assertEquals(List.of("Total", "Por hora", "Tempo"), look.order, "o primeiro não sobe mais");
        look.move(look.order, "Total", 1);
        assertEquals("Por hora", look.order.getFirst());
        look.move(look.order, "Tempo", 1);
        assertEquals("Tempo", look.order.getLast());
        assertFalse(look.plain());
        assertTrue(look.copy().order.isEmpty(), "a ordem é de cada painel");
    }

    @Test
    void theNewLooksAreKeptCleanedAndCopied() {
        PanelLook look = new PanelLook();
        look.pad = 9;
        look.thick = -3;
        look.shade = 7;
        look.order = null;
        look.fix();
        assertEquals(PanelLook.PAD, look.pad);
        assertEquals(1, look.thick);
        assertEquals(1, look.shade);
        assertTrue(look.order.isEmpty());
        look.shade = Double.NaN;
        assertEquals(PanelLook.NORMAL, look.fix().shade);
        look.icons = false;
        look.brief = true;
        PanelLook copy = look.copy();
        assertTrue(copy.pad == look.pad && copy.thick == look.thick && copy.shade == look.shade && !copy.icons && copy.brief);
        for (java.util.function.Consumer<PanelLook> one : List.<java.util.function.Consumer<PanelLook>>of(l -> l.pad = 0.5, l -> l.thick = 2, l -> l.shade = 0, l -> l.icons = false, l -> l.brief = true, l -> l.order.add("a"))) {
            PanelLook p = new PanelLook();
            assertTrue(p.plain());
            one.accept(p);
            assertFalse(p.plain());
        }
    }
}
