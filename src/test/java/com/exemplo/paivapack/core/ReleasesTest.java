package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReleasesTest {
    private static String release(String tag, boolean draft, String state, String body) {
        String v = tag.substring(1);
        return "{\"tag_name\":\"" + tag + "\",\"draft\":" + draft + ",\"html_url\":\"https://exemplo.invalid/\",\"body\":" + body + ",\"assets\":[{\"name\":\"PaivaSky-Basica-" + v
                + ".jar\",\"state\":\"uploaded\"},{\"name\":\"PaivaSky-Completa-" + v + ".jar\",\"state\":\"" + state + "\"}]}";
    }

    private static String list(String... tags) { return "[" + String.join(",", java.util.Arrays.stream(tags).map(t -> release(t, false, "uploaded", "null")).toList()) + "]"; }

    @Test void theOrderIsByNumberAndNotByText() {
        assertTrue(Releases.compare("0.3.12-alpha", "0.3.9-alpha") > 0);
        assertTrue(Releases.compare("0.10.0-alpha", "0.9.9-alpha") > 0);
        assertTrue(Releases.compare("0.3.12-beta", "0.3.12-alpha") > 0);
        assertTrue(Releases.compare("0.3.12", "0.3.12-beta") > 0);
        assertEquals(0, Releases.compare("0.3.12-alpha", "0.3.12-alpha"));
    }

    @Test void theNewestWinsWhateverTheOrder() {
        var n = Releases.newer(list("v0.3.10-alpha", "v0.3.13-alpha", "v0.3.12-alpha", "v0.2.0-alpha"), "0.3.10-alpha", true);
        assertEquals("0.3.13-alpha", n.version());
        assertEquals(2, n.behind());
        assertEquals("PaivaSky-Completa-0.3.13-alpha.jar", n.file());
        assertEquals("0.3.13-alpha", Releases.newer(list("v0.3.11-alpha", "v0.3.12-alpha", "v0.3.13-alpha"), "0.3.10-alpha", true).version());
        assertEquals("https://github.com/EoPaiva/paivasky/releases/tag/v0.3.13-alpha", n.page());
        assertEquals("PaivaSky-Basica-0.3.13-alpha.jar", Releases.newer(list("v0.3.13-alpha"), "0.3.10-alpha", false).file());
    }

    @Test void theLatestOrAnUnknownVersionIsLeftAlone() {
        assertNull(Releases.newer(list("v0.3.12-alpha", "v0.3.11-alpha"), "0.3.12-alpha", true));
        assertNull(Releases.newer(list("v0.3.12-alpha"), "0.3.13-alpha", true));
        assertNull(Releases.newer(list("v0.3.12-alpha"), "", true));
        assertNull(Releases.newer(list("servidor-2", "v9"), "0.3.12-alpha", true));
        assertNull(Releases.newer("[]", "0.3.12-alpha", true));
    }

    @Test void draftsAndHalfUploadedReleasesWait() {
        assertNull(Releases.newer("[" + release("v0.3.13-alpha", true, "uploaded", "null") + "]", "0.3.12-alpha", true));
        String half = "[" + release("v0.3.13-alpha", false, "starter", "null") + "]";
        assertNull(Releases.newer(half, "0.3.12-alpha", true));
        assertNotNull(Releases.newer(half, "0.3.12-alpha", false), "o arquivo da Básica já subiu");
    }

    @Test void aFinalVersionIsNotCalledToTest() {
        assertNull(Releases.newer(list("v1.1.0-beta"), "1.0.0", true));
        assertEquals("1.0.0", Releases.newer(list("v1.0.0"), "0.9.0-alpha", true).version());
    }

    @Test void theNotesAreTheFirstNames() {
        String body = "\"Texto.\\r\\n\\r\\n## Novo\\r\\n\\r\\n### Slayer\\r\\n- Adaga do Blaze: diz.\\r\\n- Sven 5: marca.\\r\\n- a: curto\\r\\n- sem nome\\r\\n- C1: x\\r\\n- C2: x\\r\\n- C3: x\\r\\n- C4: x\"";
        assertEquals(List.of("Adaga do Blaze", "Sven 5", "C1", "C2", "C3"), Releases.newer("[" + release("v0.3.13-alpha", false, "uploaded", body) + "]", "0.3.12-alpha", true).notes());
    }

    @Test void somethingElseIsAnError() {
        assertThrows(RuntimeException.class, () -> Releases.newer("{\"message\":\"API rate limit exceeded\"}", "0.3.12-alpha", true));
        assertThrows(RuntimeException.class, () -> Releases.newer("<html>", "0.3.12-alpha", true));
    }
}
