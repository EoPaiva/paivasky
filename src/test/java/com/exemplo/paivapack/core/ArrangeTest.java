package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Arrange.Box;
import com.exemplo.paivapack.core.Arrange.Pull;
import com.exemplo.paivapack.core.Arrange.Side;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ArrangeTest {
    /** O exemplo do editor tem outro tamanho, e o painel de verdade ganha linhas: a borda mais próxima fica parada. */
    @Test
    void aLoosePanelKeepsItsNearestEdge() {
        Place p = new Place();
        p.move(100, 640, 1920, 264, 1080, 185, 1);
        assertEquals("100 640", p.left(1920, 264, 1) + " " + p.top(1080, 185, 1));
        assertEquals("100 734", p.left(1920, 192, 1) + " " + p.top(1080, 91, 1), "embaixo, o fim continua em 825");
        assertEquals(0, p.top(1080, 1080, 1));
        assertEquals(0, p.top(1080, 2000, 1), "maior que a tela, começa do topo");
        p.move(1500, 60, 1920, 300, 1080, 200, 1);
        assertEquals("1400 60", p.left(1920, 400, 1) + " " + p.top(1080, 500, 1), "à direita, cresce para a esquerda; em cima, para baixo");
        assertEquals("1000 40", p.left(1280, 200, 1280 / 1920.0) + " " + p.top(720, 133, 720 / 1080.0), "em outra tela, no mesmo canto");
        p.move(810, 0, 1920, 300, 1080, 200, 1);
        assertEquals("760 0", p.left(1920, 400, 1) + " " + p.top(1080, 300, 1), "no meio, continua no meio");
        assertEquals(1000, new Place(0.5, 1, 1).top(1100, 100, 1), "um arquivo antigo não sai do lugar");
        p.wide = Double.NaN;
        p.high = -5;
        p.fix();
        assertEquals("0.0 0.0", p.wide + " " + p.high);
    }

    @Test
    void anAnchorKeepsThePlaceAndTheDistance() {
        Place p = new Place();
        p.move(1500, 100, 1920, 300, 1080, 200, 1);
        assertEquals(1500, p.left(1920, 300, 1));
        p.across = Place.END;
        p.down = Place.MIDDLE;
        p.move(1500, 100, 1920, 300, 1080, 200, 1);
        assertEquals(1500, p.left(1920, 300, 1), "mudar a âncora não tira o painel do lugar");
        assertEquals(100, p.top(1080, 200, 1));
        assertEquals(1400, p.left(1920, 400, 1), "preso à direita, cresce para a esquerda");
        assertEquals(120, Place.far(Place.END, 1500, 1920, 300));
        assertEquals(1500, Place.near(Place.END, 120, 1920, 300));
        // Ida e volta por uma tela pequena não acumula nada
        for (int[] screen : new int[][] {{854, 480}, {1280, 720}, {3440, 1440}, {854, 480}}) {
            double unit = screen[1] / 1080.0;
            int left = p.left(screen[0], (int) (300 * unit), unit);
            assertTrue(left >= 0 && left + (int) (300 * unit) <= screen[0]);
        }
        assertEquals(1500, p.left(1920, 300, 1));
        p.farX = 40;
        assertEquals(3440 - 300 - 60, p.left(3440, 300, 1.5), "a distância cresce com a tela");
        p.move(1500, 100, 3440, 300, 1440, 200, 2);
        assertEquals(1500, p.left(3440, 300, 2));
        assertEquals(100, p.top(1440, 200, 2));
        p.farX = 99_999;
        assertEquals(0, p.left(1920, 300, 1), "fora dos limites encosta na borda");
        p.farX = Double.NaN;
        p.across = 9;
        p.x = 7;
        p.fix();
        assertEquals(1620, p.left(1920, 300, 1));
        for (int side = Place.FREE; side <= Place.END; side++) {
            p.across = p.down = side;
            p.farX = 12;
            p.farY = 34;
            p.fix();
            assertTrue(p.across == side && p.down == side && p.farX == 12 && p.farY == 34, "um lugar bom não muda");
        }
        p.down = -1;
        p.farY = Double.POSITIVE_INFINITY;
        p.fix();
        assertTrue(p.down == Place.FREE && p.farY == 0);
        p.down = 4;
        assertEquals(Place.FREE, p.fix().down);
    }

    @Test
    void snapsToTheNearestLine() {
        List<int[]> others = List.of(new int[] {400, 700});
        assertEquals(new Pull(8, 8), Arrange.pull(14, 100, 1920, 8, 9, List.of()));
        assertEquals(new Pull(910, 960), Arrange.pull(905, 100, 1920, 8, 9, List.of()));
        assertEquals(new Pull(1812, 1912), Arrange.pull(1815, 100, 1920, 8, 9, List.of()));
        assertEquals(new Pull(400, 400), Arrange.pull(396, 100, 1920, 8, 9, others));
        assertEquals(new Pull(600, 700), Arrange.pull(605, 100, 1920, 8, 9, others));
        assertEquals(new Pull(500, 550), Arrange.pull(500, 100, 1920, 8, 9, others));
        assertEquals(new Pull(18, -1), Arrange.pull(18, 100, 1920, 8, 9, List.of()));
        assertEquals(new Pull(8, 8), Arrange.pull(17, 100, 1920, 8, 9, List.of()), "no limite ainda encaixa");
        assertEquals(new Pull(8, 8), Arrange.pull(10, 100, 1920, 8, 9, List.of(new int[] {12, 700})), "empate: vale a margem");
        assertEquals(new Pull(430, -1), Arrange.pull(430, 100, 1920, 8, 9, others));
        for (int at : IntStream.range(0, 1820).toArray()) assertEquals(new Pull(at, -1), Arrange.pull(at, 100, 1920, 8, -1, others), "com o encaixe desligado, o lugar é o que o jogador escolheu");
    }

    @Test
    void theGroupStopsAtTheEdgeTogether() {
        List<Box> two = List.of(new Box(100, 100, 50, 50), new Box(300, 200, 50, 50));
        assertArrayEquals(new int[] {-100, 10}, Arrange.together(two, -500, 10, 1000, 600));
        assertArrayEquals(new int[] {10, -100}, Arrange.together(two, 10, -500, 1000, 600));
        assertArrayEquals(new int[] {650, 350}, Arrange.together(two, 900, 900, 1000, 600));
        assertArrayEquals(new int[] {0, 0}, Arrange.together(List.of(new Box(0, 0, 2000, 900)), 5, 5, 1000, 600), "maior que a tela");
    }

    @Test
    void lineUpChangesOneAxis() {
        Box a = new Box(100, 100, 50, 40), b = new Box(300, 200, 100, 20);
        List<Box> all = List.of(a, b);
        assertEquals(new Box(100, 200, 100, 20), Arrange.line(b, all, Side.LEFT));
        assertEquals(new Box(350, 100, 50, 40), Arrange.line(a, all, Side.RIGHT));
        assertEquals(new Box(225, 100, 50, 40), Arrange.line(a, all, Side.CENTER));
        assertEquals(new Box(300, 100, 100, 20), Arrange.line(b, all, Side.TOP));
        assertEquals(new Box(100, 180, 50, 40), Arrange.line(a, all, Side.BOTTOM));
        assertEquals(new Box(100, 140, 50, 40), Arrange.line(a, all, Side.MIDDLE));
    }

    @Test
    void oneGestureIsOneStep() {
        Steps<String> steps = new Steps<>("a");
        assertFalse(steps.canUndo("a"));
        for (String at : new String[] {"b", "c", "d"}) steps.see(at, true);
        for (int i = 0; i < 9; i++) steps.see("d", true);
        for (int i = 0; i < 9; i++) steps.see("d", false);
        steps.see("e", false); // a roda ainda girando
        assertEquals("d", steps.undo("e"));
        assertEquals("a", steps.undo("d"), "o arraste inteiro volta de uma vez");
        assertNull(steps.undo("a"));
        assertEquals("d", steps.redo("a"));
        assertEquals("e", steps.redo("d"));
        assertNull(steps.redo("e"));
        steps.undo("e");
        steps.close("x");
        assertFalse(steps.canRedo(), "depois de mudar outra coisa não há o que refazer");
        assertTrue(steps.canUndo("x"));
        assertTrue(steps.canUndo("outro"));
        assertEquals("d", steps.undo("x"));
        Steps<String> wheel = new Steps<>("a");
        for (int i = 0; i < 4; i++) wheel.see("a", false);
        wheel.see("b", false);
        wheel.see("b", false);
        wheel.see("c", false);
        assertEquals("a", wheel.undo("c"), "a roda ainda não tinha parado");
        Steps<String> slow = new Steps<>("a");
        for (int i = 0; i < 20; i++) slow.see(i < 3 ? "b" : "c", true); // parado no meio do arraste, com o botão apertado
        assertEquals("a", slow.undo("c"));
        assertFalse(slow.canUndo("a"));
        assertTrue(slow.canUndo("z"), "uma mudança que ainda não virou passo também se desfaz");
    }

    @Test
    void theStateGoesBackWhole() {
        Config c = new Config();
        c.look("a");
        String before = HudState.of(c);
        c.look("b");
        assertEquals(before, HudState.of(c), "olhar um painel não é uma mudança");
        c.look("a").size = 2;
        c.lockedPanels.add("a");
        c.hiddenPanels.add("b");
        c.panels.put("a", new Place(0.5, 0.25, 1));
        String after = HudState.of(c);
        assertNotEquals(before, after);
        HudState.back(c, before);
        assertEquals(before, HudState.of(c));
        assertTrue(c.panels.isEmpty() && c.lockedPanels.isEmpty() && c.hiddenPanels.isEmpty() && c.look("a").size == 1);
        HudState.back(c, after);
        assertEquals(after, HudState.of(c));
        assertEquals(0.25, c.panels.get("a").y);
    }
}
