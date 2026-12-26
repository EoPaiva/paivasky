package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TeamPlanTest {
    private static final byte BROWN = 63;

    private static Cell cell(int col) { return new Cell(col, 0); }

    /** Salas de um quadrado em fila; a porta {@code locked} está trancada. */
    private static DungeonGrid row(int locked, Mark... marks) {
        List<Room> rooms = new ArrayList<>();
        List<Door> doors = new ArrayList<>();
        for (int i = 0; i < marks.length; i++) {
            rooms.add(new Room(BROWN, List.of(cell(i)), marks[i]));
            if (i > 0) doors.add(new Door(cell(i - 1), false, i == locked ? DungeonGrid.WITHER : BROWN));
        }
        return new DungeonGrid(0, 0, 16, rooms, doors);
    }

    private static Map<String, List<Integer>> cols(Map<String, List<Room>> plan) {
        Map<String, List<Integer>> all = new LinkedHashMap<>();
        plan.forEach((name, rooms) -> all.put(name, rooms.stream().map(r -> r.cells().getFirst().col()).toList()));
        return all;
    }

    private static Mark[] marks(String text) { return text.chars().mapToObj(c -> c == 'x' ? Mark.DONE : c == '?' ? Mark.CLOSED : Mark.NONE).toArray(Mark[]::new); }

    @Test
    void eachOneTakesTheirSide() {
        DungeonGrid grid = row(-1, marks("ooxxoo"));
        assertEquals(Map.of("Ana", List.of(1, 0), "Bia", List.of(4, 5)), cols(TeamPlan.of(grid, Map.of("Ana", cell(2), "Bia", cell(3)))));
    }

    @Test
    void theRoomYouAreInIsYours() {
        assertEquals(List.of(3), cols(TeamPlan.of(row(-1, marks("xxxo")), Map.of("Ana", cell(3), "Bia", cell(2)))).get("Ana"));
        assertEquals(List.of(), cols(TeamPlan.of(row(-1, marks("xxxo")), Map.of("Ana", cell(3), "Bia", cell(2)))).get("Bia"));
    }

    @Test
    void twoInTheSameRoomDoNotGetItTwice() {
        Map<String, List<Integer>> plan = cols(TeamPlan.of(row(-1, marks("oxo")), Map.of("Bia", cell(0), "Ana", cell(0))));
        assertEquals(Map.of("Ana", List.of(0), "Bia", List.of(2)), plan);
    }

    @Test
    void everyClientGetsTheSamePlan() {
        DungeonGrid grid = row(-1, marks("oooxxoo?"));
        Map<String, Cell> one = new LinkedHashMap<>();
        one.put("Zed", cell(3));
        one.put("Ana", cell(4));
        one.put("Bia", cell(3));
        Map<String, Cell> other = new LinkedHashMap<>();
        other.put("Bia", cell(3));
        other.put("Zed", cell(3));
        other.put("Ana", cell(4));
        assertEquals(cols(TeamPlan.of(grid, one)), cols(TeamPlan.of(grid, other)));
    }

    @Test
    void everyReachableRoomHasOneOwner() {
        Map<String, List<Integer>> plan = cols(TeamPlan.of(row(6, marks("ooxooooo")), Map.of("Ana", cell(2), "Bia", cell(2))));
        Set<Integer> seen = new HashSet<>();
        plan.values().forEach(l -> l.forEach(c -> assertTrue(seen.add(c), "duas vezes: " + c)));
        assertEquals(Set.of(0, 1, 3, 4, 5), seen, "a 6 e a 7 estão atrás da porta trancada");
    }

    @Test
    void walkingDoesNotShuffleThePlan() {
        DungeonGrid grid = row(-1, marks("ooxxoo"));
        TeamPlan plan = new TeamPlan();
        plan.update(grid, Map.of("Ana", cell(2), "Bia", cell(3)));
        plan.update(grid, Map.of("Ana", cell(3), "Bia", cell(2)));
        assertEquals(List.of(1, 0), cols(plan.all()).get("Ana"));
        plan.update(row(-1, marks("oxxxoo")), Map.of("Ana", cell(3), "Bia", cell(2)));
        assertEquals(List.of(4, 5), cols(plan.all()).get("Ana"), "uma sala ficou pronta: divide de novo");
    }

    @Test
    void theTextFitsInTheChat() {
        assertEquals("Altar, 2x sala aberta", TeamPlan.list(List.of("Altar", "sala aberta", "sala aberta")));
        Map<String, String> all = new LinkedHashMap<>();
        all.put("Ana", "Altar");
        all.put("Bia", "x".repeat(40));
        all.put("Caio", "Cages");
        assertEquals("Ana: Altar | Caio: Cages", TeamPlan.line(all, 30));
        assertEquals("", TeamPlan.line(Map.of("Ana", "x".repeat(40)), 30));
    }

    @Test
    void aRoomSomeoneAlreadyEnteredIsSkipped() {
        DungeonGrid grid = row(-1, marks("ooxxoo"));
        TeamPlan plan = new TeamPlan();
        plan.update(grid, Map.of("Ana", cell(2), "Bia", cell(3)));
        assertEquals(List.of(0), plan.next(grid, "Ana", Map.of("Ana", cell(2), "Bia", cell(1))).stream().map(r -> r.cells().getFirst().col()).toList());
        assertEquals(List.of(0), plan.next(grid, "Ana", Map.of("Ana", cell(1), "Bia", cell(3))).stream().map(r -> r.cells().getFirst().col()).toList());
        assertEquals(List.of(), plan.next(grid, "Caio", Map.of()));
    }
}
