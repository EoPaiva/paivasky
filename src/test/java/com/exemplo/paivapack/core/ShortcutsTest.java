package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShortcutsTest {
    private final Shortcut plain = new Shortcut("g", false, false, false, "/warp garden");
    private final Shortcut shift = new Shortcut("g", true, false, false, "/pets");
    private final Shortcut ctrl = new Shortcut("h", false, true, false, "hub");

    private String find(List<Shortcut> list, String key, boolean s, boolean c, boolean a) {
        Shortcut found = Shortcuts.find(list, key, s, c, a);
        return found == null ? null : Shortcuts.command(found.command);
    }

    @Test void exactCombinationWins() {
        assertEquals("pets", find(List.of(plain, shift), "g", true, false, false));
        assertEquals("warp garden", find(List.of(shift, plain), "g", false, false, false));
    }

    @Test void sneakingOrRunningDoesNotBlockPlainKey() {
        assertEquals("warp garden", find(List.of(plain), "g", true, true, false));
    }

    @Test void combinationNeedsItsModifiers() {
        assertNull(find(List.of(ctrl), "h", false, false, false));
        assertEquals("hub", find(List.of(ctrl), "h", true, true, false));
    }

    @Test void incompleteRowsNeverFire() {
        assertNull(find(List.of(new Shortcut("g", false, false, false, " / ")), "g", false, false, false));
        assertNull(find(List.of(new Shortcut("", false, false, false, "/pets")), "", false, false, false));
    }

    @Test void commandIsCleaned() {
        assertEquals("warp hub", Shortcuts.command("  /warp hub "));
        assertEquals("pets", Shortcuts.command("//pets"));
        assertEquals("", Shortcuts.command(null));
    }

    @Test void duplicates() {
        assertTrue(Shortcuts.duplicated(List.of(plain, new Shortcut("g", false, false, false, "/ec")), plain));
        assertFalse(Shortcuts.duplicated(List.of(plain, shift), plain));
        Shortcut empty = new Shortcut("", false, false, false, "");
        assertFalse(Shortcuts.duplicated(List.of(empty, new Shortcut("", false, false, false, "")), empty));
    }

    @Test void onlyHypixel() {
        for (String ip : new String[] {"mc.hypixel.net", "HYPIXEL.net:25565", "play.hypixel.net."}) {
            assertTrue(Hypixel.isAddress(ip), ip);
        }
        for (String ip : new String[] {null, "", "hypixel.net.fake.com", "fakehypixel.net", "localhost"}) {
            assertFalse(Hypixel.isAddress(ip), ip);
        }
    }
}
