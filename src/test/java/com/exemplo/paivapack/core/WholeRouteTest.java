package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WholeRouteTest {
    private static final DungeonData DATA = DungeonData.load();

    private static Step step(String type, int x) { return new Step(null, null, null, null, null, null, type, new int[] {x, 70, 0}); }

    private static String types(List<Step> route) { return route.stream().map(s -> s.type() + s.at()[0]).toList().toString(); }

    @Test void whatTheRouteForgetsGoesBeforeTheExit() {
        List<Secret> all = List.of(new Secret("chest", 3, 70, 0, 2), new Secret("wither", 20, 70, 0, 4), new Secret("superboom", 18, 70, 0, 4), new Secret("item", 9, 70, 0, 8));
        List<Step> whole = WholeRoute.of(List.of(step("interact", 3), step("exit", 30)), all);
        assertEquals("[interact3, interact20, item9, exit30]", types(whole));
        assertArrayEquals(new int[][] {{18, 70, 0}}, whole.get(1).tnt(), "o superboom que abre vai junto");
        assertNull(whole.get(2).tnt());
    }

    @Test void aBatRecordedFarAwayIsStillTheSameBat() {
        List<Step> route = List.of(step("bat", 1));
        assertSame(route, WholeRoute.of(route, List.of(new Secret("bat", 25, 60, 9, 2))));
        assertEquals("[bat1, bat80]", types(WholeRoute.of(route, List.of(new Secret("bat", 80, 70, 0, 2), new Secret("bat", 5, 70, 0, 4)))));
    }

    @Test void aRoomWithoutARecordingGetsOne() {
        assertEquals("[interact5]", types(WholeRoute.of(List.of(), List.of(new Secret("lever", 1, 70, 0, 2), new Secret("chest", 5, 70, 0, 2)))));
        assertTrue(WholeRoute.of(List.of(), List.of()).isEmpty());
    }

    /** Nos dados de verdade: toda rota passa por todos os secrets que a sala tem. */
    @Test void noRealRouteLeavesASecretBehind() {
        int rooms = 0;
        for (DungeonData.Room room : DATA.rooms()) {
            List<Secret> all = DATA.secrets(room.name());
            if (room.secrets() == 0 || all.isEmpty()) continue;
            rooms++;
            List<List<Step>> routes = DATA.routes(room.name());
            for (List<Step> r : routes.isEmpty() ? List.of(List.<Step>of()) : routes) {
                List<Step> whole = WholeRoute.of(r, all);
                for (Map.Entry<String, String> k : Map.of("interact", "chest|wither", "item", "item", "bat", "bat").entrySet()) {
                    long has = whole.stream().filter(s -> s.type().equals(k.getKey())).count();
                    long wants = all.stream().filter(s -> s.kind().matches(k.getValue())).count();
                    assertTrue(has >= wants, room.name() + ": " + k.getKey() + " " + has + " de " + wants);
                }
                assertTrue(whole.stream().filter(s -> !s.type().equals("exit")).count() >= room.secrets(), room.name());
            }
        }
        assertEquals(118, rooms);
    }
}
