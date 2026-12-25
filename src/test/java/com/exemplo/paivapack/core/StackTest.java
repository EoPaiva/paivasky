package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StackTest {
    private static String at(Stack s, int width, int height) {
        s.add(width, height);
        return s.left() + "," + s.top();
    }

    @Test void leftPanelsGoDown() {
        Stack s = new Stack(Stack.Side.LEFT, 480, 270, 4, 3);
        assertEquals("4,4", at(s, 100, 60));
        assertEquals("4,67", at(s, 80, 50));
    }

    @Test void fullColumnOpensAnotherBesideIt() {
        Stack s = new Stack(Stack.Side.LEFT, 480, 270, 4, 3);
        at(s, 100, 200);
        assertEquals("107,4", at(s, 80, 100));
        assertEquals("107,107", at(s, 90, 50));
    }

    @Test void cornerPanelsGoUpFromTheBottom() {
        Stack s = new Stack(Stack.Side.CORNER, 480, 270, 4, 3);
        assertEquals("376,206", at(s, 100, 60));
        assertEquals("396,153", at(s, 80, 50));
    }

    /** A direita desce e o canto sobe: quando se encontram, a direita abre outra coluna. */
    @Test void rightStopsWhereTheCornerBegins() {
        Stack corner = new Stack(Stack.Side.CORNER, 480, 270, 4, 3);
        at(corner, 100, 60);
        Stack right = new Stack(Stack.Side.RIGHT, 480, 270, 4, 3).avoid(corner.left(), corner.top(), 476, 266, true);
        assertEquals("376,4", at(right, 100, 150));
        assertEquals("293,4", at(right, 80, 60));
    }

    /** O placar fica no meio da direita: quem não cabe em cima dele vai para outra coluna, e quem está ao lado dele pode descer. */
    @Test void panelsDoNotCoverWhatTheGameDraws() {
        Stack right = new Stack(Stack.Side.RIGHT, 480, 270, 4, 3).avoid(360, 100, 480, 180, true);
        assertEquals("376,4", at(right, 100, 60));
        assertEquals("273,4", at(right, 100, 60), "embaixo do primeiro ficaria por cima do placar");
        assertEquals("170,4", at(right, 100, 200), "ao lado do placar a coluna usa a altura toda");
        Stack tall = new Stack(Stack.Side.RIGHT, 480, 270, 4, 3).avoid(360, 100, 480, 180, true);
        assertEquals("257,4", at(tall, 100, 150), "sozinho já não cabe em cima do placar");
        Stack corner = new Stack(Stack.Side.CORNER, 480, 270, 4, 3).avoid(360, 100, 480, 180, true);
        assertEquals("376,206", at(corner, 100, 60));
        assertEquals("273,206", at(corner, 100, 60));
    }

    /** Em tela pequena a segunda coluna chega ao meio: ela começa embaixo dos painéis do topo. */
    @Test void sidesGoBelowTheTopPanels() {
        Stack right = new Stack(Stack.Side.RIGHT, 480, 270, 4, 3).avoid(190, 21, 290, 90, false);
        assertEquals("376,4", at(right, 100, 200));
        assertEquals("273,93", at(right, 100, 100), "chega ao meio");
        assertEquals("273,196", at(right, 100, 60));
        assertEquals("87,4", at(right, 100, 200), "não cabe embaixo: passa para o outro lado");
    }

    @Test void saysWhenThereIsNoRoom() {
        Stack s = new Stack(Stack.Side.LEFT, 230, 100, 4, 3);
        at(s, 100, 80);
        at(s, 100, 80);
        assertFalse(s.crowded());
        at(s, 100, 80);
        assertTrue(s.crowded());
    }

    @Test void topIsCenteredAndRightTouchesTheEdge() {
        assertEquals("190,21", at(new Stack(Stack.Side.TOP, 480, 270, 4, 3), 100, 30));
        assertEquals("376,4", at(new Stack(Stack.Side.RIGHT, 480, 270, 4, 3), 100, 30));
    }

    @Test void panelBiggerThanTheScreenStaysVisible() {
        assertEquals("4,4", at(new Stack(Stack.Side.LEFT, 200, 100, 4, 3), 300, 200));
        assertEquals("0,0", at(new Stack(Stack.Side.CORNER, 200, 100, 4, 3), 300, 200));
    }
}
