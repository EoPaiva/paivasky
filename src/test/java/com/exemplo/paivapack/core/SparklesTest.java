package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Sparkles.Sight;
import com.exemplo.paivapack.core.Sparkles.Thing;
import java.util.List;
import org.junit.jupiter.api.Test;

class SparklesTest {
    private static final double Y = 80;

    private static Thing label(int id, double x, double z, String text) { return new Thing(id, x, Y + 1, z, null, text, false); }

    private static Thing body(int id, double x, double z) { return new Thing(id, x, Y, z, null, "", true); }

    private static Thing head(int id, double x, double z, String species) { return new Thing(id, x, Y, z, species, "", false); }

    @Test
    void theNameAndTheBodyAreOne() {
        assertEquals(List.of(new Sight(2, "Foxtrot", true)), Sparkles.find(List.of(label(1, 10, 10, "SPARKLING Foxtrot"), body(2, 10.5, 10), body(3, 12, 10))));
        assertEquals(List.of(new Sight(1, "Foxtrot", true)), Sparkles.find(List.of(label(1, 10, 10, "Sparkling Foxtrot"), body(2, 14, 10))), "sem corpo por perto, vale o nome");
        assertEquals(List.of(new Sight(3, "Foxtrot", true)), Sparkles.find(List.of(label(1, 10, 10, "Sparkling Foxtrot"), body(2, 10.1, 10), head(3, 11, 10, "Foxtrot"))),
                "a skin dela ganha de um bicho mais perto");
        assertEquals("Wumpa", Sparkles.named("Sparkling Sleeping Wumpa"));
        assertNull(Sparkles.named("Foxtrot"));
        assertNull(Sparkles.named("Sparkling Water"));
    }

    @Test
    void theSkinIsEnoughInItsBiome() {
        assertEquals(36, Sparkles.skins());
        assertEquals("Flitter", Sparkles.skin("9fc70cceb1e084e6e89c49a6076721158bfbba29cf7fd94da6986d46771f1d11"));
        assertNull(Sparkles.skin("a89a76deedd42b410344100df2fa79b6eeac7e6f287745d656179368340ffade"), "a comum não brilha");
        assertEquals(List.of(new Sight(1, "Foxtrot", false)), Sparkles.find(List.of(head(1, 10, 10, "Foxtrot"), head(2, 10, 11, "Foxtrot"))), "dois desenhos da mesma");
        assertEquals(2, Sparkles.find(List.of(head(1, 10, 10, "Foxtrot"), head(2, 10, 20, "Foxtrot"))).size());
        assertTrue(Sparkles.find(List.of(head(1, -80, -80, "Foxtrot"))).isEmpty(), "fora do bioma é enfeite");
    }

    @Test
    void theOneBeingCaughtIsNotNews() {
        assertTrue(Sparkles.find(List.of(head(1, 10, 10, "Foxtrot"), label(2, 10.2, 10, "CAPTURING 45%"))).isEmpty());
        assertEquals(1, Sparkles.find(List.of(head(1, 10, 10, "Foxtrot"), label(2, 12, 10, "CAPTURING 45%"))).size());
    }

    @Test
    void theHiddenOnesNeedToBeSeen() {
        assertTrue(new Sight(1, "Foxtrot", true).fair(false), "o jogo já mostra o nome");
        assertFalse(new Sight(1, "Foxtrot", false).fair(false));
        assertFalse(new Sight(1, "Hideyho", true).fair(false));
        assertTrue(new Sight(1, "Hideyho", false).fair(true));
    }
}
