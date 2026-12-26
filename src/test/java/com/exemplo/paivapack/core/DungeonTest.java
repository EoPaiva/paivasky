package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DungeonTest {
    private static final DungeonData DATA = DungeonData.load();

    @Test void cornerOfTheRoomGrid() {
        assertEquals(-185, RoomPrint.center(-185));
        assertEquals(-185, RoomPrint.center(-201));
        assertEquals(-185, RoomPrint.center(-170));
        assertEquals(-153, RoomPrint.center(-169));
        assertEquals(7, RoomPrint.center(0));
    }

    @Test void rotationGoesAndComesBack() {
        for (Rotation r : Rotation.values()) {
            int[] world = r.toWorld(100, 200, 3, 5);
            assertArrayEquals(new int[] {3, 5}, r.toRoom(100, 200, world[0], world[1]), r.name());
        }
        assertArrayEquals(new int[] {103, 205}, Rotation.SOUTH.toWorld(100, 200, 3, 5));
        assertArrayEquals(new int[] {95, 203}, Rotation.WEST.toWorld(100, 200, 3, 5));
        assertArrayEquals(new int[] {97, 195}, Rotation.NORTH.toWorld(100, 200, 3, 5));
        assertArrayEquals(new int[] {105, 197}, Rotation.EAST.toWorld(100, 200, 3, 5));
    }

    @Test void printSkipsWhatThePlayerCanChange() {
        java.util.function.IntFunction<String> stone = y -> y == 12 ? "minecraft:stone" : "minecraft:chest";
        assertEquals(("0".repeat(127) + "Block{minecraft:stone}").hashCode(), RoomPrint.hash(13, stone));
    }

    @Test void printStopsAtTheVoidUnderBedrock() {
        java.util.function.IntFunction<String> column = y -> y >= 60 ? "minecraft:bedrock" : "minecraft:air";
        String bedrock = "Block{minecraft:bedrock}";
        assertEquals(("0".repeat(79) + bedrock + bedrock + "0".repeat(48)).hashCode(), RoomPrint.hash(61, column));
    }

    @Test void everyRoomPrintIsUnique() {
        assertTrue(DATA.rooms().size() >= 140);
        for (DungeonData.Room r : DATA.rooms()) for (int core : r.cores()) assertTrue(DATA.byCore(core).contains(r), r.name());
        assertTrue(DATA.byCore(12345).isEmpty());
    }

    @Test void routesOrSecretsCoverAlmostEveryRoom() {
        long without = DATA.rooms().stream().filter(r -> r.secrets() > 0)
                .filter(r -> DATA.routes(r.name()).isEmpty() && DATA.secrets(r.name()).isEmpty()).count();
        assertTrue(without <= 4, "salas sem ajuda: " + without);
    }

    @Test void picksTheVariantThatStartsNearest() {
        List<List<DungeonData.Step>> two = List.of(List.of(step("item", 50, 60, 50)), List.of(step("item", 1, 60, 1)));
        assertSame(two.get(1), DungeonData.nearest(two, 0, 60, 0));
    }

    @Test void routeFollowsWhatThePlayerDoes() {
        RouteRun run = new RouteRun(List.of(step("interact", 1, 60, 1), step("item", 5, 60, 5), step("bat", 20, 60, 20)));
        assertFalse(run.clicked(9, 9, 9));
        assertTrue(run.clicked(1, 60, 1));
        assertEquals(1, run.index());
        assertFalse(run.near(5, 64, 5), "item em outro andar");
        assertTrue(run.near(18.5, 61, 20)); // fez o terceiro antes do segundo
        assertEquals(2, run.index(), "dois já foram");
        assertEquals("item", run.current().type());
        assertTrue(run.near(5.5, 60, 5.5));
        assertNull(run.current());
        run.move(-1);
        assertEquals(2, run.index());
    }

    @Test void skippingAndGoingBack() {
        RouteRun run = new RouteRun(List.of(step("item", 1, 60, 1), step("item", 5, 60, 5)));
        run.move(-1);
        assertEquals(0, run.index());
        run.move(1);
        assertEquals(1, run.index());
        run.move(1);
        run.move(1);
        assertNull(run.current());
    }

    @Test void actionBarSecrets() {
        assertEquals("3/7", DungeonText.secrets("2,000/2,000❤     3/7 Secrets     500/500✎ Mana"));
        assertNull(DungeonText.secrets("2,000/2,000❤     500/500✎ Mana"));
    }

    @Test void starredNames() {
        assertTrue(DungeonText.starred("✯ Skeleton Master 1.2M❤"));
        assertFalse(DungeonText.starred("Skeleton Master 1.2M❤"));
        assertFalse(DungeonText.starred("✯ Skeleton Master 0❤"), "já morreu");
    }

    private static DungeonData.Step step(String type, int x, int y, int z) {
        return new DungeonData.Step(null, null, null, null, null, null, type, new int[] {x, y, z});
    }

    /** Conferido com as assinaturas do Odin: trocar as duas salas de gelo põe um enigma no lugar do outro. */
    @Test
    void theTwoIceRoomsAreNotSwapped() {
        assertEquals("[Ice-Silverfish-Room]", names(-145184586), "a do silverfish, que o jogo chama de Ice Path");
        for (int core : new int[] {-1871216735, 72131612, -1936614296, 1408903757, 1631109472}) assertEquals("[Ice-Path]", names(core), "a de preencher, Ice Fill");
        assertEquals("[Ice-Path, Withermancers-4]", names(1140917779), "esta coluna aparece nas duas");
        for (int core : new int[] {-738945309, 29612250}) assertEquals("[Tic-Tac-Toe-1]", names(core));
        assertEquals("[Layers-8]", names(-91111782));
        assertEquals("[Redstone-Skull-3]", names(47559182));
    }

    private static String names(int core) { return DATA.byCore(core).stream().map(DungeonData.Room::name).sorted().toList().toString(); }
}
