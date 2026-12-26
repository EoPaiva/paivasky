package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SlangTest {
    private static List<String> words(String text) { return Slang.find(text).stream().map(s -> text.substring(s.from(), s.to())).toList(); }

    @Test
    void explainsTheWordInTheChosenLanguage() {
        Words.use("pt", "");
        assertTrue(Slang.meaning("LBIN").contains("menor preço"), Slang.meaning("LBIN"));
        Words.use("en", "");
        assertTrue(Slang.meaning("lbin").contains("lowest"), Slang.meaning("lbin"));
        Words.use("pt", "");
        assertNull(Slang.meaning("banana"));
    }

    @Test
    void findsTheWordsInsideAMessage() {
        assertEquals(List.of("lf", "s+"), words("lf mage for m7 s+ only"));
        assertEquals(List.of("hype", "LBIN"), words("selling hype at LBIN!"));
        assertEquals(List.of(), words("halfway there")); // "lf" no meio de outra palavra não conta
    }

    @Test
    void ordinaryWordsAreLeftAlone() {
        for (String text : List.of("can i be tank", "he was in the hub", "no more", "ola tudo bem", "so do it as is")) assertEquals(List.of(), words(text), text);
    }

    @Test
    void cutsAMessageWithoutLosingItsColors() {
        assertEquals("[[§b[MVP+] Bia§f: ], [§fwts*, §f , §flbin*, §f at x], [y , lf*]]", said(Slang.cut(List.of("§b[MVP+] Bia§f: ", "§fwts lbin at x", "y lf"), "Leo")));
    }

    @Test
    void namesAndTheFirstAhAreNotSlang() {
        assertEquals(List.of(), Slang.cut(List.of("[12] gg: ah ok"), "x"));
        assertEquals("[[[12] gg: check , ah*]]", said(Slang.cut(List.of("[12] gg: check ah"), "x")));
        assertEquals(List.of(), Slang.cut(List.of("[12] eu: check ah"), "eu")); // o que a própria pessoa escreveu
        assertEquals(List.of(), Slang.cut(List.of("Warping to lf"), "x"));
    }

    private static String said(List<List<Slang.Piece>> all) { return all.stream().map(l -> l.stream().map(p -> p.text() + (p.word() == null ? "" : "*")).toList()).toList().toString(); }

    @Test
    void everyEntryHasBothLanguagesAndFits() {
        assertTrue(Slang.size() >= 60, "" + Slang.size());
        for (String word : Slang.words()) {
            Words.use("pt", "");
            String pt = Slang.meaning(word);
            Words.use("en", "");
            String en = Slang.meaning(word);
            assertTrue(!pt.isBlank() && !en.isBlank() && pt.length() <= 110 && en.length() <= 110 && !pt.equals(en), word);
        }
        Words.use("pt", "");
    }
}
