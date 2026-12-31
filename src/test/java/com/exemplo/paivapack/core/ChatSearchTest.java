package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.ChatSearch.Folded;
import com.exemplo.paivapack.core.ChatSearch.Hits;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ChatSearchTest {
    private static List<String> cut(String text, String typed) {
        return ChatSearch.find(ChatSearch.fold(text), ChatSearch.query(typed).what()).stream().map(r -> text.substring(r[0], r[1])).toList();
    }

    @Test
    void marksTheOriginalLetters() {
        assertEquals(List.of("Poção", "POCAO"), cut("Poção ou POCAO?", "pocao"));
        assertEquals(List.of("cafe\u0301"), cut("um cafe\u0301 forte", "café"), "o acento solto vem junto com a letra");
        assertEquals(List.of("a§6b"), cut("xa§6bx", "ab"), "código de cor no meio");
        assertEquals(List.of("🐟 gg"), cut("oi 🐟 gg", "🐟 gg"));
        assertEquals(List.of("ab", "ab"), cut("ababa", "ab"));
        assertEquals(List.of("/warp"), cut("use /warp hub", "/warp"));
        assertEquals(List.of(), cut("nada", "x"));
        assertEquals(List.of(), cut("nada", ""));
        assertEquals("i\u0307x".replace("\u0307", ""), ChatSearch.fold("İx").text(), "uma letra que vira duas em minúsculas");
    }

    @Test
    void tenThousandLines() {
        List<Folded> lines = IntStream.range(0, 10_000).mapToObj(i -> ChatSearch.fold("Ana" + i % 7 + ": " + (i % 100 == 0 ? "Poção número " + i : "mensagem comum com ação e não " + i))).toList();
        long before = System.nanoTime();
        Hits<Integer> hits = new Hits<>();
        for (String typed : new String[] {"p", "po", "poc", "poca", "pocao"}) {
            ChatSearch.Query q = ChatSearch.query(typed);
            hits.update(IntStream.range(0, lines.size()).filter(i -> ChatSearch.matches(lines.get(i), "Ana", q)).boxed().toList());
        }
        assertEquals(100, hits.size());
        hits.step(1);
        assertTrue(hits.number() >= 1 && hits.number() <= 100);
        hits.reset();
        assertEquals(0, hits.size());
        assertTrue(System.nanoTime() - before < 2_000_000_000L, "digitar uma palavra demorou " + (System.nanoTime() - before) / 1_000_000 + " ms");
    }

    @Test
    void whoSaidIt() {
        ChatSearch.Query q = ChatSearch.query("de:Ana muito  Obrigado");
        assertEquals("muito obrigado", q.what());
        Folded said = ChatSearch.fold("Ana: Muito obrigado!");
        assertTrue(ChatSearch.matches(said, "Ana", q));
        assertFalse(ChatSearch.matches(said, "Bia", q));
        assertTrue(ChatSearch.matches(said, "Ana", ChatSearch.query("from:an")));
        assertEquals("de:", ChatSearch.query("de:").what(), "ainda digitando");
        assertTrue(ChatSearch.query("  ").empty());
    }

    /** Do jeito que o jogo quebra: o espaço some no fim da linha e a seguinte ganha um recuo. */
    @Test
    void findsAcrossBrokenLines() {
        String whole = "one two  three";
        int[] first = ChatSearch.align(whole, "one two", 0);
        assertArrayEquals(IntStream.range(0, 8).toArray(), first);
        int[] second = ChatSearch.align(whole, " three", first[7]);
        assertArrayEquals(new int[] {-1, 9, 10, 11, 12, 13, 14}, second);
        int[] mid = ChatSearch.align("abcdef", "ef", 4);
        assertArrayEquals(new int[] {4, 5, 6}, mid, "palavra maior que a linha");
        assertArrayEquals(new int[] {2, 3, 6, 7}, ChatSearch.align("§aoi§bx", "oix", 0));
    }

    @Test
    void aNewMessageDoesNotMoveTheFocus() {
        String a = "a", b = "b", c = "c", d = "d";
        Hits<String> hits = new Hits<>();
        hits.update(List.of(c, b, a));
        assertSame(c, hits.now());
        assertEquals(1, hits.number());
        hits.step(1);
        assertSame(b, hits.now());
        hits.update(List.of(d, c, b, a));
        assertSame(b, hits.now());
        assertEquals(3, hits.number());
        assertEquals(4, hits.size());
        hits.update(List.of(d, c, a)); // o servidor apagou a mensagem
        assertSame(a, hits.now());
        hits.step(1);
        assertSame(d, hits.now(), "dá a volta");
        hits.step(-1);
        assertSame(a, hits.now());
        hits.update(List.of());
        assertNull(hits.now());
        assertEquals(0, hits.number());
        hits.step(1);
        assertNull(hits.now());
    }
}
