package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import com.exemplo.paivapack.core.Replay.Person;
import com.exemplo.paivapack.core.Replay.Share;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReplayTest {
    private static final List<Person> TEAM = List.of(new Person("Eu", 1), new Person("Ana", 2));

    /** Três salas em fila, de 16 pontos com 4 de vão. */
    private static DungeonGrid grid(Mark... marks) {
        List<Room> rooms = new java.util.ArrayList<>();
        for (int i = 0; i < marks.length; i++) rooms.add(new Room((byte) 63, List.of(new Cell(i, 0)), marks[i]));
        return new DungeonGrid(4, 4, 16, rooms, List.of(new Door(new Cell(0, 0), false, (byte) 63)));
    }

    private static float[] in(int col) { return new float[] {12 + 20 * col, 12}; }

    private static void stay(Replay r, int from, int to, int me, int ana) {
        for (int at = from; at < to; at += Replay.STEP) r.frame(at, TEAM, Arrays.asList(in(me), in(ana)));
    }

    private static Replay run() {
        Replay r = new Replay();
        r.name(new Cell(1, 0), "Altar-6");
        r.scene(0, grid(Mark.DONE, Mark.NONE, Mark.NONE));
        stay(r, 0, 10_000, 1, 2);
        r.scene(10_000, grid(Mark.DONE, Mark.DONE, Mark.NONE));
        stay(r, 10_000, 20_000, 1, 2); // eu fiquei parado na sala pronta
        stay(r, 20_000, 30_000, 2, 2);
        r.scene(30_000, grid(Mark.DONE, Mark.DONE, Mark.PERFECT));
        stay(r, 30_000, 31_000, 2, 2);
        return r;
    }

    @Test
    void whoClearedWhat() {
        var clears = run().clears();
        assertEquals(2, clears.size()); // a primeira já estava pronta
        assertEquals(10_000, clears.get(0).at());
        assertEquals(List.of(0), clears.get(0).who());
        assertEquals(List.of(0, 1), clears.get(1).who());
    }

    @Test
    void theShareOfEachOne() {
        assertEquals(List.of(new Share(2, 1, 11_000), new Share(1, 0, 1000)), run().shares());
    }

    @Test
    void theMapGoesWithTheTime() {
        Replay r = run();
        assertEquals(Mark.NONE, r.grid(9_999).rooms().get(1).mark());
        assertEquals(Mark.DONE, r.grid(10_000).rooms().get(1).mark());
        assertEquals(30_500, r.length());
        assertEquals(List.of(1, 2, 3), List.of(r.done(0), r.done(12_000), r.done(99_000)));
    }

    @Test
    void peopleWalkBetweenTwoNotes() {
        Replay r = new Replay();
        r.scene(0, grid(Mark.NONE));
        r.frame(0, TEAM, Arrays.asList(new float[] {10, 10}, null));
        r.frame(200, TEAM, Arrays.asList(new float[] {99, 99}, null)); // cedo demais
        r.frame(500, TEAM, Arrays.asList(new float[] {20, 10}, null));
        assertEquals(15, r.at(0, 250)[0], 0.01);
        assertEquals(20, r.at(0, 99_999)[0], 0.01);
        assertNull(r.at(1, 250));
    }

    @Test
    void aGapRepeatsTheLastPlace() {
        Replay r = new Replay();
        r.scene(0, grid(Mark.NONE));
        r.frame(0, TEAM, Arrays.asList(in(0), in(0)));
        r.frame(5000, TEAM, Arrays.asList(in(1), in(1)));
        assertEquals(5000, r.length());
        assertEquals(in(0)[0], r.at(0, 3000)[0], 0.01);
    }

    @Test
    void theClassArrivesLater() {
        Replay r = new Replay();
        r.frame(0, List.of(new Person("Ana", 0)), List.of(in(0)));
        r.frame(500, List.of(new Person("Eu", 5), new Person("Ana", 7)), List.of(in(1), in(0)));
        assertEquals(List.of(new Person("Ana", 7), new Person("Eu", 5)), r.people());
        assertEquals(in(0)[0], r.at(0, 500)[0], 0.01);
    }

    @Test
    void saveAndLoad(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("a/1.replay");
        Replay r = run();
        r.save(file);
        Replay back = Replay.load(file);
        assertEquals(r.people(), back.people());
        assertEquals(r.scenes(), back.scenes());
        assertEquals(r.shares(), back.shares());
        assertEquals("Altar-6", back.name(new Cell(1, 0)));
        assertTrue(Files.size(file) < 2000, "" + Files.size(file));
    }

    @Test
    void aBrokenFileIsNoReplay(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("1.replay");
        assertNull(Replay.load(file));
        run().save(file);
        byte[] all = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(all, all.length / 2));
        assertNull(Replay.load(file));
        Files.writeString(file, "nada");
        assertNull(Replay.load(file));
    }
}
