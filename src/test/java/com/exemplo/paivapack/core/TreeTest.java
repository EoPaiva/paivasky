package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TreeTest {
    private final Tree tree = Tree.parse("{\"a\":{\"b\":3.5,\"c\":\"x\",\"d\":[{\"n\":1},{\"n\":2}],\"e\":null,\"f\":true}}");

    @Test void readsWhatIsThere() {
        assertEquals(3.5, tree.number("a.b"));
        assertEquals(3, tree.whole("a.b"));
        assertEquals("x", tree.text("a.c"));
        assertTrue(tree.yes("a.f"));
        assertEquals(2, tree.list("a.d").get(1).number("n"));
        assertEquals(5, tree.children("a").size());
    }

    @Test void whatIsMissingIsEmpty() {
        assertEquals(0, tree.number("a.x.y"));
        assertEquals(0, tree.number("a.c")); // texto onde devia haver número
        assertEquals("", tree.text("a.e"));
        assertFalse(tree.yes("nada"));
        assertTrue(tree.list("a.b").isEmpty());
        assertTrue(tree.children("a.b").isEmpty());
        assertFalse(tree.at("a.e").exists());
    }
}
