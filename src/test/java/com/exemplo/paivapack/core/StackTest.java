package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        Stack right = new Stack(Stack.Side.RIGHT, 480, 270, 4, 3).until(corner.highest());
        assertEquals("376,4", at(right, 100, 150));
        assertEquals("293,4", at(right, 80, 60));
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
