package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FloorDropsTest {
    private final List<FloorDrops.Piece> pieces = new ArrayList<>();
    private int id = 100;

    private void drops(int many, double x, double z) {
        for (int i = 0; i < many; i++) {
            for (int k = 0; k < 3; k++) pieces.add(new FloorDrops.Piece(id++, x + i * 4, 60, z));
        }
    }

    private static List<String> names(List<FloorDrops.Drop> all) { return all.stream().map(FloorDrops.Drop::name).toList(); }

    @Test
    void theOrderOfCreationTellsWhatEachOneIs() {
        drops(6, -140, 40);
        drops(9, -40, 40);
        drops(8, -40, -40);
        drops(4, -140, -40);
        drops(2, 0, 40);
        List<String> names = names(new FloorDrops().scan(pieces));
        assertEquals(List.of("Lime Gem", "Purple Gem", "Orange Gem", "Lime Gem", "Purple Gem", "Orange Gem"), names.subList(0, 6));
        assertEquals(List.of("Wriggleworm", "Wriggleworm", "Wriggleworm", "Yogi Berry", "Yogi Berry", "Yogi Berry", "Bag of Seeds", "Bag of Seeds", "Bag of Seeds"), names.subList(6, 15));
        assertEquals(List.of("Soothing Incense", "Soothing Incense", "Soothing Incense", "Soothing Incense", "Soothing Incense", "Shining Coin", "Shining Coin", "Shining Coin"), names.subList(15, 23));
        assertEquals("Icebreaker", names.get(26));
        assertEquals(List.of("", ""), names.subList(27, 29));
    }

    @Test
    void aPickedOneKeepsTheOthersInPlace() {
        drops(6, -140, 40);
        FloorDrops floor = new FloorDrops();
        floor.scan(pieces);
        assertEquals(List.of("Purple Gem", "Orange Gem", "Lime Gem", "Purple Gem", "Orange Gem"), names(floor.scan(pieces.subList(3, 18))));
    }

    @Test
    void piecesFarFromEachOtherAreNotOne() {
        pieces.add(new FloorDrops.Piece(1, 0, 60, 0));
        pieces.add(new FloorDrops.Piece(2, 5, 60, 0));
        pieces.add(new FloorDrops.Piece(3, 0, 60, 0));
        assertEquals(List.of(), new FloorDrops().scan(pieces));
    }

    @Test
    void itIsDrawnInTheMiddleOfTheThree() {
        pieces.add(new FloorDrops.Piece(7, -140, 60, 40));
        pieces.add(new FloorDrops.Piece(8, -139, 60.9, 40.3));
        pieces.add(new FloorDrops.Piece(9, -139.7, 60.3, 41.1));
        FloorDrops.Drop d = new FloorDrops().scan(pieces).getFirst();
        assertEquals(-139.5667, d.x(), 1e-3);
        assertEquals(60.4, d.y(), 1e-9);
        assertEquals(40.4667, d.z(), 1e-3);
        for (double[] far : new double[][] {{1.6, 0, 0}, {0, 1.6, 0}, {0, 0, 1.6}, {-1.6, 0, 0}}) {
            pieces.set(2, new FloorDrops.Piece(9, -140 + far[0], 60 + far[1], 40 + far[2]));
            pieces.set(1, new FloorDrops.Piece(8, -140 + far[0] / 2, 60 + far[1] / 2, 40 + far[2] / 2));
            assertEquals(List.of(), new FloorDrops().scan(pieces), "o primeiro e o terceiro estão longe");
        }
    }

    @Test
    void anExtraOneInAPlaceHasNoName() {
        drops(7, -140, 40);
        assertEquals("", names(new FloorDrops().scan(pieces)).get(6));
        pieces.clear();
        drops(6, -140, -40);
        List<String> ice = names(new FloorDrops().scan(pieces));
        assertEquals("Icebreaker", ice.get(4));
        assertEquals("", ice.get(5));
    }
}
