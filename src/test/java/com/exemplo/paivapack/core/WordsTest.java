package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WordsTest {
    @AfterEach void back() { Words.use("pt", "pt_br"); }

    @Test void followsTheGameUntilThePlayerChooses() {
        Words.use("", "en_us");
        assertEquals("Fishing", Words.t("Pesca", "Fishing"));
        Words.use("", "pt_br");
        assertEquals("Pesca", Words.t("Pesca", "Fishing"));
        Words.use("", "de_de");
        assertEquals("Fishing", Words.t("Pesca", "Fishing"));
        Words.use("pt", "en_us");
        assertEquals("Pesca", Words.t("Pesca", "Fishing"));
        Words.use("en", "pt_br");
        assertEquals("Fishing", Words.t("Pesca", "Fishing"));
    }
}
