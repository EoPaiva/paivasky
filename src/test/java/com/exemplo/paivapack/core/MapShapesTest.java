package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class MapShapesTest {
    @Test
    void joinsEqualPointsAndSkipsEmpty() {
        byte[] map = {0, 9, 9, 9, 0, 9, 9, 9, 0, 9, 9, 50, 2, 0, 0, 50};
        assertEquals(List.of(new MapShapes.Shape(1, 0, 3, 2, (byte) 9), new MapShapes.Shape(1, 2, 2, 1, (byte) 9), new MapShapes.Shape(3, 2, 1, 2, (byte) 50)),
                MapShapes.of(map, 4));
    }
}
