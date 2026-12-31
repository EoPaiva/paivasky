package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModNewsTest {
    private static String version(String project, String hash) {
        return "{\"id\":\"Ab12\",\"project_id\":\"" + project + "\",\"version_number\":\"2.0\",\"files\":[{\"hashes\":{\"sha512\":\"" + hash + "\",\"sha1\":\"x\"}}]}";
    }

    @Test
    void asksOnlyWithFingerprints() {
        assertEquals("{\"hashes\":[\"aa\",\"bb\"],\"algorithm\":\"sha512\",\"loaders\":[\"fabric\"],\"game_versions\":[\"26.2\"]}", ModNews.question(List.of("aa", "bb"), "26.2"));
    }

    @Test
    void tellsNewFromCurrentAndUnknown() {
        Map<String, ModNews.News> found = ModNews.read("{\"aa\":" + version("P1", "zz") + ",\"bb\":" + version("P2", "BB") + "}");
        assertEquals(new ModNews.News("2.0", "https://modrinth.com/project/P1/version/Ab12"), found.get("aa"));
        assertTrue(found.containsKey("bb"));
        assertNull(found.get("bb"), "o arquivo instalado já é o mais novo");
        assertFalse(found.containsKey("cc"));
    }

    @Test
    void theAnswerCannotSendThePlayerElsewhere() { assertNull(ModNews.read("{\"aa\":" + version("../../x?y=", "zz") + "}").get("aa")); }
}
