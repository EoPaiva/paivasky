package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class PlayStyleTest {
    @Test
    void aNewPlayerGoesForSecrets() { assertEquals(PlayStyle.SECRETS, PlayStyle.of(new Config())); }

    @Test
    void choosingOneLeavesTheOthers() {
        Config c = new Config();
        for (PlayStyle from : PlayStyle.values()) {
            for (PlayStyle to : PlayStyle.values()) {
                from.use(c);
                to.use(c);
                assertEquals(to, PlayStyle.of(c), from + " > " + to);
                assertEquals(to == PlayStyle.BLOOD, c.bloodRusher);
                assertEquals(to == PlayStyle.CLEAR, c.clearMode || c.clearFirst);
            }
        }
    }

    @Test
    void clearBringsTheSecretsBackUnlessToldOtherwise() {
        Config c = new Config();
        PlayStyle.CLEAR.use(c);
        assertTrue(c.clearFirst);
        assertFalse(c.clearMode);
        c.clearFirst = false;
        c.clearMode = true;
        PlayStyle.CLEAR.use(c);
        assertFalse(c.clearFirst, "quem escolheu só limpar continua só limpando");
    }

    @Test
    void afterTheBloodTheRusherCanClear() {
        Config c = new Config();
        PlayStyle.BLOOD.use(c);
        c.clearFirst = true;
        assertEquals(PlayStyle.BLOOD, PlayStyle.of(c));
        PlayStyle.BLOOD.leave(c);
        assertEquals(PlayStyle.CLEAR, PlayStyle.of(c));
        PlayStyle.CLEAR.leave(c);
        assertEquals(PlayStyle.SECRETS, PlayStyle.of(c));
        PlayStyle.SECRETS.leave(c);
        assertNull(PlayStyle.of(c));
    }

    @Test
    void everyLineIsARealOption() throws Exception {
        for (PlayStyle p : PlayStyle.values()) {
            assertEquals(p.options.size(), new HashSet<>(p.options).size(), p + " repete uma linha");
            for (String o : p.options) assertEquals(boolean.class, Config.class.getField(o).getType(), o);
        }
    }
}
