package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class HideyhoNameTest {
    private final HideyhoName name = new HideyhoName();

    @Test void startsAtTheDoorAndEndsWhereItHides() {
        assertEquals(" (START)", name.suffix(7));
        name.heard("[MOB] Hideyho: Hehe, ok!", 7L);
        assertNull(name.suffix(7));
        name.heard("[MOB] Hideyho: No peeking!", null);
        assertNull(name.suffix(7));
        assertEquals(" (END)", name.suffix(8));
        name.heard("[MOB] Hideyho: Aah! You found me!", 8L);
        assertNull(name.suffix(8));
        name.clear();
        assertEquals(" (START)", name.suffix(7));
    }

    @Test void aPlayerCannotSayIt() {
        name.heard("[VIP] Ana: [MOB] Hideyho: Hehe, ok!", 7L);
        assertEquals(" (START)", name.suffix(7));
    }
}
