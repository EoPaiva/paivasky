package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonData.Step;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RouteTapeTest {
    private final RouteTape tape = new RouteTape();

    private void line(int x0, int z0, int x1, int z1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) tape.walk(x0 + (x1 - x0) * i / n, 69, z0 + (z1 - z0) * i / n);
    }

    @Test
    void keepsOnlyTheTurns() {
        line(0, 0, 10, 0);
        line(10, 0, 10, 8);
        assertTrue(tape.secret("interact", 11, 69, 8));
        assertEquals("[[0, 69, 0], [10, 69, 0], [10, 69, 8]]", Arrays.deepToString(tape.steps().getFirst().path()));
        assertNull(tape.steps().getFirst().ether());
    }

    @Test
    void anEtherwarpStaysInThePath() {
        line(0, 0, 4, 0);
        tape.ether(20, 80, 0);
        line(20, 0, 24, 0);
        tape.mine(5, 5, 5);
        tape.mine(5, 5, 5);
        tape.secret("item", 24, 69, 0);
        Step s = tape.steps().getFirst();
        assertTrue(Arrays.deepToString(s.path()).startsWith("[[0, 69, 0], [4, 69, 0], [20, 81, 0]"), Arrays.deepToString(s.path()));
        assertEquals(1, s.ether().length);
        assertEquals(1, s.mine().length);
    }

    @Test
    void theSameChestTwiceIsOneSecret() {
        line(0, 0, 5, 0);
        assertTrue(tape.secret("interact", 6, 69, 0));
        assertFalse(tape.secret("interact", 6, 69, 0));
        assertEquals(1, tape.finish().size());
        line(5, 0, 5, 9);
        assertEquals("exit", tape.finish().getLast().type());
    }

    @Test
    void undoGoesBackOneThingAtATime() {
        line(0, 0, 5, 0);
        tape.secret("interact", 6, 69, 0);
        line(5, 0, 5, 9);
        tape.undo();
        assertEquals(1, tape.size());
        tape.undo();
        assertEquals(0, tape.size());
        tape.undo();
        assertEquals(List.of(), tape.finish());
    }

    @Test
    void aSharedRouteComesBackTheSame(@TempDir Path folder) throws IOException {
        line(0, 0, 5, 0);
        tape.tnt(3, 69, 1);
        tape.secret("interact", 6, 69, 0);
        MyRoutes.Shared got = MyRoutes.read("  " + MyRoutes.share("Altar-6", tape.steps()) + "\n");
        assertEquals("Altar-6", got.room());
        assertArrayEquals(new int[] {6, 69, 0}, got.steps().getFirst().at());
        MyRoutes mine = new MyRoutes();
        mine.put(got.room(), got.steps());
        Path file = folder.resolve("rotas.json");
        mine.save(file);
        assertEquals(1, MyRoutes.load(file).get("ALTAR-6").size());
        assertTrue(mine.remove("altar-6") && mine.get("Altar-6") == null);
        Files.writeString(file, "{\"a\":[{\"type\":\"interact\"}],\"b\":null}");
        assertNull(MyRoutes.load(file).get("a"));
    }

    @Test
    void refusesWhatIsNotARoute() {
        assertNull(MyRoutes.read(null));
        assertNull(MyRoutes.read("oi"));
        assertNull(MyRoutes.read("PaivaSky-rota:@@@"));
        assertNull(MyRoutes.read("PaivaSky-rota:AAAA"));
        assertNull(MyRoutes.read(MyRoutes.share("Altar-6", List.of())));
        assertNull(MyRoutes.read(MyRoutes.share("Altar-6", List.of(new Step(null, null, null, null, null, null, "interact", new int[] {9999, 1, 1})))));
        assertNull(MyRoutes.read(MyRoutes.share("Altar-6", List.of(new Step(null, null, null, null, null, null, "/kick", new int[] {1, 1, 1})))));
        assertNull(MyRoutes.read(MyRoutes.share("x".repeat(300_000), List.of(new Step(null, null, null, null, null, null, "bat", new int[] {1, 1, 1})))));
    }
}
