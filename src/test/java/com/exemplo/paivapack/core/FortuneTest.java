package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FortuneTest {
    private final Notebook book = new Notebook();

    @Test
    void theLastLookOfEachDay() {
        Fortune.note(book, 10, 5e6, 20e6);
        Fortune.note(book, 10, 6e6, 25e6);
        Fortune.note(book, 12, 9e6, 30e6);
        assertEquals(List.of(new Fortune.Day(10, 6e6, 25e6), new Fortune.Day(12, 9e6, 30e6)), Fortune.days(book, 12, 30));
        assertEquals(39e6, Fortune.days(book, 12, 30).getLast().total());
        assertEquals(1, Fortune.days(book, 12, 2).size(), "só o período pedido");
    }

    @Test
    void howMuchItChanged() {
        Fortune.note(book, 10, 10e6, 40e6);
        assertEquals(0, Fortune.change(Fortune.days(book, 10, 30)));
        Fortune.note(book, 20, 20e6, 20e6);
        assertEquals(-10e6, Fortune.change(Fortune.days(book, 20, 30)));
    }

    @Test
    void keepsAYear() {
        Fortune.note(book, 10, 1, 1);
        Fortune.note(book, 10 + Fortune.KEPT, 1, 1);
        assertTrue(book.has("patrimonio.10.moedas"));
        Fortune.note(book, 11 + Fortune.KEPT, 1, 1);
        assertFalse(book.has("patrimonio.10.moedas"));
        assertFalse(book.has("patrimonio.10.itens"));
    }

    @Test
    void nothingIsNotANote() {
        Fortune.note(book, 10, 0, 0);
        assertEquals(List.of(), Fortune.days(book, 10, 30));
    }
}
