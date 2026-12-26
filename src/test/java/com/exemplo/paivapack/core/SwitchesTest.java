package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SwitchesTest {
    private static final DungeonData DATA = DungeonData.load();

    private static Step step(String type, int x, int z) { return new Step(null, null, null, null, null, null, type, new int[] {x, 70, z}); }

    private final List<Secret> secrets = new ArrayList<>(List.of(new Secret("chest", 2, 70, 0, 1), new Secret("lever", 30, 70, 0, 2), new Secret("chest", 6, 70, 0, 2)));
    private final RouteRun run = new RouteRun(Switches.into(List.of(step("interact", 2, 0), step("interact", 6, 0), step("exit", 10, 0)), secrets));

    private String now() { return run.current().type() + run.current().at()[0]; }

    @Test void theLeverComesBeforeItsChest() {
        assertEquals("[interact2, lever30, interact6, exit10]", run.steps().stream().map(s -> s.type() + s.at()[0]).toList().toString());
        run.plan(0, 70, 0);
        assertEquals("interact2", now());
        assertNotNull(SecretTaker.took(secrets, run, "chest", 2, 70, 0, 0.5));
        run.plan(5, 70, 0);
        assertEquals("lever30", now(), "o baú mais perto está trancado");
        assertNotNull(SecretTaker.took(secrets, run, "lever", 30, 70, 0, 0.5));
        run.plan(30, 70, 0);
        assertEquals("interact6", now());
        assertEquals(2, run.secrets(), "a alavanca não conta como secret");
        assertEquals(1, run.found());
    }

    @Test void walkingPastALeverDoesNotPullIt() {
        SecretTaker.took(secrets, run, "chest", 2, 70, 0, 0.5);
        run.plan(30, 70, 0);
        run.near(30, 70, 0);
        assertEquals("lever30", now());
    }

    @Test void aLeverWhoseChestIsGoneIsForgotten() {
        SecretTaker.took(secrets, run, "chest", 6, 70, 0, 0.5);
        SecretTaker.took(secrets, run, "chest", 2, 70, 0, 0.5);
        assertTrue(run.collected());
        assertEquals("exit10", now());
        run.move(-1);
        run.move(-1);
        run.plan(5, 70, 0);
        run.took("interact", 2, 70, 0, 0.5);
        run.plan(5, 70, 0);
        assertEquals("lever30", now(), "voltando, a alavanca volta");
    }

    /** O jogo disse "That chest is locked!": o clique na alavanca não tinha valido. */
    @Test void aLockedChestAsksForTheLeverAgain() {
        SecretTaker.took(secrets, run, "chest", 2, 70, 0, 0.5);
        SecretTaker.took(secrets, run, "lever", 30, 70, 0, 0.5);
        SecretTaker.Taken chest = SecretTaker.took(secrets, run, "chest", 6, 70, 0, 0.5);
        SecretTaker.giveBack(secrets, run, chest);
        run.plan(5, 70, 0);
        assertEquals("lever30", now());
    }

    @Test void aSkullIsPickedThenPlaced() {
        List<Secret> all = List.of(new Secret("place", 1, 70, 0, 2), new Secret("skull", 20, 70, 0, 1), new Secret("chest", 3, 70, 0, 2), new Secret("item", 9, 70, 0, 1));
        RouteRun r = new RouteRun(Switches.into(List.of(step("interact", 3, 0), step("item", 9, 0)), all));
        List<String> order = new ArrayList<>();
        for (r.plan(0, 70, 0); r.current() != null; r.plan(0, 70, 0)) {
            order.add(r.current().type());
            r.move(1);
            if (order.size() == 4) break;
        }
        assertTrue(order.indexOf("skull") < order.indexOf("place") && order.indexOf("place") < order.indexOf("interact"), order.toString());
        assertTrue(order.indexOf("skull") < order.indexOf("item"), order.toString());
    }

    @Test void neededInTheRoomList() {
        Secret lever = secrets.get(1);
        assertTrue(Switches.needed(secrets, secrets, lever));
        assertFalse(Switches.needed(secrets, List.of(secrets.get(0), lever), lever));
    }

    @Test void aWallIsForgottenWithItsLastSecret() {
        Secret wall = new Secret("superboom", 4, 70, 0, 6);
        Secret one = new Secret("chest", 5, 70, 0, 2);
        Secret two = new Secret("item", 9, 70, 0, 4);
        Secret other = new Secret("chest", 40, 70, 0, 8);
        List<Secret> all = List.of(wall, one, two, other);
        assertTrue(Switches.needed(all, all, wall));
        assertTrue(Switches.needed(all, List.of(wall, two, other), wall), "ainda falta um atrás dela");
        assertFalse(Switches.needed(all, List.of(wall, other), wall));
        assertTrue(Switches.needed(List.of(wall, other), List.of(wall, other), wall), "sem saber o que ela abre, fica");
    }

    /** Nos dados de verdade, toda alavanca que abre um secret da rota está nela, e antes dele. */
    @Test void everyRealLeverIsInItsRoute() {
        int levers = 0;
        for (DungeonData.Room room : DATA.rooms()) for (List<Step> route : DATA.routes(room.name())) {
            List<Secret> all = DATA.secrets(room.name());
            Switches.Plan plan = Switches.into(route, all);
            for (int i = 0; i < plan.steps().size(); i++) {
                if (!Switches.is(plan.steps().get(i).type())) continue;
                levers++;
                for (int j = 0; j < i; j++) assertFalse(Switches.before(plan.groups()[i], plan.groups()[j]), room.name());
            }
        }
        assertTrue(levers >= 60, "só " + levers);
    }
}
