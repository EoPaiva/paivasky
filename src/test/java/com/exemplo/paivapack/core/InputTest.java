package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class InputTest {
    private final Input input = new Input("/warp hub", 12);

    @Test void typesAtTheCursorAndRespectsTheLimit() {
        input.type("!");
        assertEquals("/warp hub!", input.text());
        input.home(false);
        input.type("abcdef");
        assertEquals("ab/warp hub!", input.text());
        assertEquals(2, input.cursor());
    }

    @Test void selectionIsReplacedAndErased() {
        input.selectAll();
        assertEquals("/warp hub", input.selected());
        input.type("/ah");
        assertEquals("/ah", input.text());
        input.move(-2, true);
        input.erase(-1);
        assertEquals("/", input.text());
    }

    @Test void eraseWorksBothWaysAndStopsAtTheEnds() {
        input.erase(1);
        assertEquals("/warp hub", input.text());
        input.erase(-1);
        input.home(false);
        input.erase(-1);
        input.erase(1);
        assertEquals("warp hu", input.text());
    }

    @Test void lineBreaksAndColorCodesDoNotEnter() {
        input.selectAll();
        input.type("a\nb§c");
        assertEquals("abc", input.text());
    }
}
