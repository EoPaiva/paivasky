package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.CursorMemory.Kind;
import org.junit.jupiter.api.Test;

class CursorMemoryTest {
    private final CursorMemory memory = new CursorMemory();

    private double[] after(Kind from, Kind to, int mode, long wait) {
        memory.leave(from, 960, 270, 1920, 1080, 1000);
        return memory.open(to, mode, true, 1920, 1080, 1000 + wait);
    }

    @Test
    void fromOneMenuToTheNext() {
        assertArrayEquals(new double[] {960, 270}, after(Kind.MENU, Kind.MENU, CursorMemory.CHAINED, 400));
        assertArrayEquals(new double[] {960, 270}, after(Kind.BAG, Kind.MENU, CursorMemory.CHAINED, 400), "a estrela do inventário abre o menu do SkyBlock");
        assertArrayEquals(new double[] {960, 270}, after(Kind.MENU, Kind.MENU, CursorMemory.CHAINED, CursorMemory.WAIT));
        assertNull(after(Kind.MENU, Kind.MENU, CursorMemory.CHAINED, CursorMemory.WAIT + 1));
    }

    @Test
    void theInventoryOnlyInItsMode() {
        assertNull(after(Kind.MENU, Kind.BAG, CursorMemory.CHAINED, 400));
        assertArrayEquals(new double[] {960, 270}, after(Kind.BAG, Kind.BAG, CursorMemory.BAG_TOO, 400));
    }

    @Test
    void chatAndPauseForgetIt() {
        assertNull(after(Kind.OTHER, Kind.MENU, CursorMemory.BAG_TOO, 100));
        assertNull(after(Kind.MENU, Kind.OTHER, CursorMemory.BAG_TOO, 100));
        assertNull(memory.open(Kind.MENU, CursorMemory.BAG_TOO, true, 1920, 1080, 1200), "o chat no meio do caminho já gastou a posição");
    }

    /** Cinquenta menus seguidos, com a janela mudando de tamanho no meio: nunca salta para outro lugar nem sai da tela. */
    @Test
    void fiftyMenusInARow() {
        long now = 1000;
        int w = 1920, h = 1080;
        for (int i = 0; i < 50; i++) {
            double x = 37 + i * 31 % (w - 80), y = 41 + i * 17 % (h - 90);
            memory.leave(Kind.MENU, x, y, w, h, now);
            int nw = i % 10 == 9 ? 1280 : 1920, nh = i % 10 == 9 ? 720 : 1080;
            double[] at = memory.open(Kind.MENU, CursorMemory.CHAINED, true, nw, nh, now += 150);
            assertNotNull(at, "perdeu na troca " + i);
            assertEquals(x / w, at[0] / nw, 0.002, "troca " + i);
            assertEquals(y / h, at[1] / nh, 0.002, "troca " + i);
            assertNull(memory.open(Kind.MENU, CursorMemory.CHAINED, true, nw, nh, now), "usou duas vezes");
            w = nw;
            h = nh;
            now += 700;
        }
    }

    @Test
    void worksOnce() {
        assertNotNull(after(Kind.MENU, Kind.MENU, CursorMemory.CHAINED, 100));
        assertNull(memory.open(Kind.MENU, CursorMemory.CHAINED, true, 1920, 1080, 1200));
    }

    @Test
    void anotherWindowOrServerForgetsIt() {
        memory.leave(Kind.MENU, 960, 270, 1920, 1080, 1000);
        memory.forget();
        assertNull(memory.open(Kind.MENU, CursorMemory.CHAINED, true, 1920, 1080, 1100));
        memory.leave(Kind.MENU, 960, 270, 1920, 1080, 1000);
        assertNull(memory.open(Kind.MENU, CursorMemory.CHAINED, false, 1920, 1080, 1100), "sem o foco da janela o mouse é do sistema");
    }

    @Test
    void followsTheWindowSizeAndStaysInside() {
        memory.leave(Kind.MENU, 960, 270, 1920, 1080, 1000);
        assertArrayEquals(new double[] {427, 120}, memory.open(Kind.MENU, CursorMemory.CHAINED, true, 854, 480, 1100));
        memory.leave(Kind.MENU, 2500, -40, 1920, 1080, 1000);
        assertArrayEquals(new double[] {1919, 0}, memory.open(Kind.MENU, CursorMemory.CHAINED, true, 1920, 1080, 1100));
        memory.leave(Kind.MENU, 5, 5, 0, 0, 1000);
        assertNull(memory.open(Kind.MENU, CursorMemory.CHAINED, true, 1920, 1080, 1100), "minimizada, a janela não tem tamanho");
    }
}
