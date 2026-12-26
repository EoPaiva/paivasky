package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.TitleList.Place.CREDIT;
import static com.exemplo.paivapack.core.TitleList.Place.LEAVE;
import static com.exemplo.paivapack.core.TitleList.Place.MAIN;
import static com.exemplo.paivapack.core.TitleList.Place.SMALL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TitleListTest {
    @Test
    void theGameButtonsGoToTheirPlaces() {
        assertEquals(MAIN, TitleList.place("menu.singleplayer", "Um jogador", 200));
        assertEquals(MAIN, TitleList.place("menu.online", "Minecraft Realms", 98)); // outro mod divide a linha do Realms
        assertEquals(SMALL, TitleList.place("menu.options", "Opções...", 98));
        assertEquals(CREDIT, TitleList.place("title.credits", "Copyright Mojang AB", 190));
    }

    @Test
    void buttonsFromOtherModsAreKept() {
        assertEquals(MAIN, TitleList.place("modmenu.title", "Mods (12)", 200));
        assertEquals(SMALL, TitleList.place("", "Replay Viewer", 20));
        assertEquals(LEAVE, TitleList.place("", " ", 20)); // só um desenho: fica onde o outro mod pôs
    }

    @Test
    void aMenuThatAnotherModRebuiltIsLeftAlone() {
        assertTrue(TitleList.plain(Set.of("menu.singleplayer", "menu.multiplayer", "menu.options", "menu.quit", "x")));
        assertFalse(TitleList.plain(Set.of("menu.multiplayer", "menu.options", "menu.quit")));
        assertFalse(TitleList.plain(Set.of()));
    }

    @Test
    void knownMenuModsTakeOver() {
        assertTrue(TitleList.taken("fancymenu"::equals));
        assertFalse(TitleList.taken("modmenu"::equals));
        assertTrue(TitleList.loadingTaken("drippyloadingscreen"::equals));
        assertFalse(TitleList.loadingTaken("fancymenu"::equals));
    }

    @Test
    void optionsComeFirstAndQuitLast() {
        assertEquals(List.of(3, 0, 1, 4, 2), TitleList.order(List.of("gui.friends.open", "options.language", "menu.quit", "menu.options", "")));
    }

    @Test
    void labelsLoseTheDots() {
        assertEquals("Opções", TitleList.label("Opções..."));
        assertEquals("Idioma", TitleList.label(" Idioma… "));
        assertEquals("...", TitleList.label("..."));
    }

    @Test
    void whatDoesNotFitGoesToTheSmallRow() {
        assertEquals(4, TitleList.fits(4, 200, 40));
        assertEquals(3, TitleList.fits(6, 139, 40));
        assertEquals(1, TitleList.fits(6, 10, 40));
        assertEquals(0, TitleList.fits(0, 100, 40));
    }
}
