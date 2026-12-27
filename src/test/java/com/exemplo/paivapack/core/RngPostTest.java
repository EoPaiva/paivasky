package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class RngPostTest {
    private static RngPost post(String name, String place) { return new RngPost(name, "MYTHIC", false, 1, 54_000_000, 312, place, 3, 1000, 0, 2000, "0.3.10-alpha Completa"); }

    @Test void goesAndComesBack() {
        RngPost p = post("Warden Heart", "Crimson Isle").withTries(311);
        assertEquals(p, RngPost.parse(p.json()));
    }

    @Test void realNamesPass() {
        for (String s : List.of("Necron's Handle", "Enchanted Book (Flash I)", "◆ Magic Rune I", "Pocket Espresso Machine", "First Master Star")) assertTrue(post(s, "The Catacombs (M7)").good(), s);
    }

    /** O canal é público: um texto inventado não vira link, menção nem formatação. */
    @Test void nothingButANameGetsThrough() {
        for (String s : List.of("@everyone", "<@123>", "https://x.com", "**oi**", "[a](b)", "a\nb", "`x`", "", " ", "x".repeat(61), "discord.gg/abc")) {
            assertNull(RngPost.parse(post(s, "Hub").json()), s);
            if (!s.isBlank()) assertNull(RngPost.parse(post("Warden Heart", s).json()), s);
        }
        assertNull(RngPost.parse("{}"));
        assertNull(RngPost.parse("[]"));
        assertNull(RngPost.parse("{\"count\":\"x\"}"));
        assertNull(RngPost.parse(post("Warden Heart", "Hub").json().replace("54000000", "-1")));
        assertNull(RngPost.parse(post("Warden Heart", "Hub").json().replace("Completa", "Outra")));
    }

    @Test void theSealIsOnlyForThatDrop() {
        String json = post("Warden Heart", "Hub").json(), seal = RngPost.seal("0".repeat(32), json);
        assertEquals(40, seal.length());
        assertNotEquals(seal, RngPost.seal("1".repeat(32), json));
        assertNotEquals(seal, RngPost.seal("0".repeat(32), json.replace("54", "55")));
    }
}
