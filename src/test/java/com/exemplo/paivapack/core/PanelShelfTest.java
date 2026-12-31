package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.PanelShelf.Filter;
import com.exemplo.paivapack.core.PanelShelf.Panel;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PanelShelfTest {
    private static String filters(boolean on, boolean away, boolean full) {
        return String.join(" ", Arrays.stream(Filter.values()).filter(f -> f.has(new Panel(on, away, full, false))).map(Enum::name).toList());
    }

    @Test
    void eachPanelIsWhereThePlayerLooksForIt() {
        assertEquals("ALL SEEN", filters(true, false, true));
        assertEquals("ALL EMPTY", filters(true, false, false));
        assertEquals("ALL AWAY", filters(true, true, true));
        assertEquals("ALL AWAY", filters(true, true, false));
        assertEquals("ALL OFF", filters(false, false, true));
        // Oculto e com a função desligada: precisa aparecer nos dois, ou não há como achar os dois motivos
        assertEquals("ALL AWAY OFF", filters(false, true, false));
        assertTrue(Filter.LOCKED.has(new Panel(false, true, false, true)), "travado e oculto: daqui ele se destrava");
    }

    @Test
    void hidingIsKeptAndSharedAndSurvivesABrokenFile() {
        Config c = new Config();
        c.fill();
        assertTrue(c.hiddenPanels.isEmpty());
        c.hiddenPanels.add("mapa");
        c.look("mapa").size = 1.4;
        Config back = ConfigFile.read(ConfigFile.write(c, "1")).from();
        assertTrue(back.hiddenPanels.contains("mapa"));
        assertEquals(1.4, back.look("mapa").size); // ocultar não mexe no visual
        assertFalse(back.look("mapa").plain());
        c.hiddenPanels = null;
        c.fill();
        assertTrue(c.hiddenPanels.isEmpty());
        c.hiddenPanels.add(null);
        c.fill();
        assertTrue(c.hiddenPanels.isEmpty());
    }
}
