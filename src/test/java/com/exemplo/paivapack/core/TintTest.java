package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class TintTest {
    @Test
    void onlyTheChosenColorChangesAndItsStrengthStays() {
        Map<Tint, Integer> mine = Map.of(Tint.TEXT, 0x112233);
        assertEquals(0x80112233, Tint.apply(mine, 0x80FFFFFF));
        assertEquals(0xFF9BE8BF, Tint.apply(mine, 0xFF9BE8BF));
        assertEquals(0xFF000000, Tint.apply(mine, 0xFF000000));
    }

    /** Trocar branco por verde e verde por branco não pode passar duas vezes. */
    @Test
    void swappingTwoColorsDoesNotLoop() {
        Map<Tint, Integer> mine = Map.of(Tint.TEXT, Tint.GOOD.normal, Tint.GOOD, Tint.TEXT.normal);
        assertEquals(0xFF000000 | Tint.GOOD.normal, Tint.apply(mine, 0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, Tint.apply(mine, 0xFF000000 | Tint.GOOD.normal));
    }

    @Test
    void aHandEditedFileIsPutRight() {
        Config c = new Config();
        c.tints.put(Tint.BAD, -5);
        c.tints.put(Tint.GOOD, 0x7F123456);
        c.fades.put(Size.TAB, 9.0);
        c.menuDark = Double.NaN;
        c.alertTime = 90;
        c.look("a").letters = 0;
        c.look("a").corners = -3;
        c.fill();
        assertTrue(!c.tints.containsKey(Tint.BAD));
        assertEquals(0x123456, c.tints.get(Tint.GOOD));
        assertEquals(1, c.fade(Size.TAB));
        assertEquals(1, c.fade(Size.LABELS));
        assertEquals(0.87, c.menuDark);
        assertEquals(3, c.alertTime);
        assertEquals(0.6, c.look("a").letters);
        assertEquals(0, c.look("a").corners);
    }
}
