package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TranslationTest {
    @Test
    void onlyTheMessageOfACommandIsTranslated() {
        assertEquals(0, Translation.start("vou entrar agora"));
        assertEquals("/pc ".length(), Translation.start("/pc vou entrar"));
        assertEquals("/p chat ".length(), Translation.start("/p chat vou entrar"));
        assertEquals("/msg Marina ".length(), Translation.start("/msg Marina oi, tudo bem?"));
        assertEquals("/r ".length(), Translation.start("/r já vou"));
        // Comandos de verdade e pedidos do grupo não são conversa
        for (String no : new String[] {"/warp hub", "/p warp", "/pc !warp", "/msg Marina", "!f7", "", "  ", "123", "/pc "}) assertEquals(-1, Translation.start(no), no);
    }

    @Test
    void theAddressCarriesTheTextSafely() {
        assertEquals("https://api.mymemory.translated.net/get?q=a%26b+%C3%A7%3F&langpair=pt-br%7Cen", Translation.url("a&b ç?", "pt-br", "en"));
        assertTrue(Translation.fits("a".repeat(500)));
        assertFalse(Translation.fits("ç".repeat(251))); // o limite do serviço é em bytes
    }

    @Test
    void readsTheAnswer() throws Exception {
        assertEquals("Anyone want to do F7? I need a healer.", Translation.read("{\"responseData\":{\"translatedText\":\"Anyone want to do F7? I need a healer.\",\"match\":0.85},\"quotaFinished\":false,\"responseStatus\":200}"));
        assertEquals("I'm \"in\" & ok", Translation.read("{\"responseData\":{\"translatedText\":\"I&#39;m &quot;in&quot; &amp; ok\"},\"responseStatus\":\"200\"}"));
        assertEquals("Alguém precisa de um curandeiro para o F7?", Translation.read("{\"responseData\":{\"translatedText\":\"Alguém precisa de um curandeiro para o F7?\"},\"responseStatus\":200}"));
        assertNull(Translation.read("{\"responseData\":{\"translatedText\":null},\"responseStatus\":200}"));
    }

    @Test
    void anAnswerNeverBecomesACommandOrAColor() throws Exception {
        assertEquals("warp hub", Translation.read("{\"responseData\":{\"translatedText\":\" //warp §chub\\n\"},\"responseStatus\":200}"));
        for (String space : new String[] {"\\u2003", "\\u3000", "\\u00a0", "\\u200b", "\\ufeff", "\\u0085", "\\u2028", "/\\u2003/"}) {
            assertEquals("warp hub", Translation.read("{\"responseData\":{\"translatedText\":\"" + space + "/warp hub" + space.replace("/", "") + "\"},\"responseStatus\":200}"), space);
        }
    }

    @Test
    void theDailyLimitIsNotATranslation() {
        assertThrows(Translation.Finished.class, () -> Translation.read("{\"responseData\":{\"translatedText\":\"MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS FOR TODAY.\"},\"responseStatus\":429}"));
        assertThrows(Translation.Finished.class, () -> Translation.read("{\"responseData\":{\"translatedText\":\"x\"},\"quotaFinished\":true,\"responseStatus\":200}"));
        assertThrows(java.io.IOException.class, () -> Translation.read("{\"responseData\":{\"translatedText\":\"INVALID LANGUAGE PAIR\"},\"responseStatus\":\"403\"}"));
        assertThrows(java.io.IOException.class, () -> Translation.read("<html>"));
    }

    @Test
    void whatYouAlreadyReadIsNotSent() {
        assertTrue(Translation.foreign("anyone need a healer for f7?", false));
        assertTrue(Translation.foreign("alguien vende hyperion?", false));
        for (String mine : new String[] {"vou entrar agora", "não tenho", "vc tem mago", "gg", "f7 700 -120", "https://example.com/a b"}) assertFalse(Translation.foreign(mine, false), mine);
        assertTrue(Translation.foreign("alguém quer entrar", true));
        assertFalse(Translation.foreign("do you need a tank", true));
    }

    @Test
    void knowsWhichLanguageItIs() {
        for (String en : new String[] {"lf healer m7 pb 5:30", "no tank", "so laggy", "need 1 more pt", "blaze done", "inv", "do puzzle", "more dps", "insane dps", "dms open"}) assertEquals("en", Translation.language(en, false), en);
        for (String pt : new String[] {"vou entrar agora", "não tenho", "vc tem mago", "alguém vende"}) assertEquals("pt-br", Translation.language(pt, false), pt);
        for (String es : new String[] {"alguien vende hyperion?", "necesito el tank y la party", "¿quién es healer?"}) assertEquals(Translation.ANY, Translation.language(es, false), es);
        assertEquals("pt-br", Translation.language("alguém quer entrar", true));
    }
}
