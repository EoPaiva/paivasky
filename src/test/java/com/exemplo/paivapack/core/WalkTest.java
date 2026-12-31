package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WalkTest {
    /** Chão liso em y 69, com um muro e um buraco conforme o caso. */
    private static Walk.Blocks floor(Walk.Blocks more) { return (x, y, z) -> y <= 69 || more.solid(x, y, z); }

    private static List<int[]> go(Walk.Blocks b, int[] from, int[] to) {
        List<int[]> path = Walk.to(b, from, List.of(new Walk.Goal(to[0], to[1], to[2], 0)), 20_000);
        assertNotNull(path, "sem caminho");
        return Walk.corners(b, path);
    }

    private static double length(List<int[]> line) {
        double all = 0;
        for (int i = 1; i < line.size(); i++) all += Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[2] - line.get(i - 1)[2]);
        return all;
    }

    @Test void onOpenFloorTheLineIsStraight() {
        for (int[] to : new int[][] {{17, 70, 5}, {-3, 70, 20}, {-11, 70, -29}, {0, 70, 9}}) {
            List<int[]> line = go(floor((x, y, z) -> false), new int[] {0, 70, 0}, to);
            assertEquals(2, line.size(), "até " + to[0] + "," + to[2]);
            assertArrayEquals(to, line.getLast());
        }
    }

    @Test void itGoesAroundTheWallAndTheHole() {
        Walk.Blocks wall = floor((x, y, z) -> x == 5 && z < 6 && z > -20 && y < 80);
        List<int[]> line = go(wall, new int[] {0, 70, 0}, new int[] {10, 70, 0});
        assertTrue(line.size() > 2 && length(line) > 14, "atravessou o muro");
        inside(wall, line);
        Walk.Blocks hole = (x, y, z) -> y <= 69 && !(x > 2 && x < 7 && z > -20 && z < 6);
        line = go(hole, new int[] {0, 70, 0}, new int[] {10, 70, 0});
        assertTrue(line.stream().allMatch(p -> p[1] == 70), "desceu no buraco");
        inside(hole, line);
    }

    /** A cabeça também bate: um teto baixo não é passagem. */
    @Test void aLowCeilingIsAWall() {
        Walk.Blocks low = floor((x, y, z) -> y == 71 && x == 5 && z != 4);
        List<int[]> line = go(low, new int[] {0, 70, 0}, new int[] {10, 70, 0});
        assertTrue(line.size() > 2);
        inside(low, line);
    }

    @Test void stairsKeepEveryStep() {
        Walk.Blocks stairs = (x, y, z) -> y <= 69 + Math.clamp(x - 3, 0, 4);
        List<int[]> line = go(stairs, new int[] {0, 70, 0}, new int[] {12, 74, 0});
        assertEquals(70, line.getFirst()[1]);
        assertEquals(74, line.getLast()[1]);
        for (int i = 1; i < line.size(); i++) if (line.get(i)[1] != line.get(i - 1)[1]) assertEquals(1, Math.abs(line.get(i)[0] - line.get(i - 1)[0]), "a reta pulou um degrau");
    }

    /** Salas sorteadas: a linha nunca raspa em bloco nem fica sem chão, e nunca é mais comprida que o caminho. */
    @Test void inRandomRoomsItNeverTouchesABlock() {
        Random r = new Random(7);
        int found = 0;
        for (int round = 0; round < 150; round++) {
            boolean[][] full = new boolean[30][30];
            boolean[][] gone = new boolean[30][30];
            for (int i = 0; i < 160; i++) (i % 4 == 0 ? gone : full)[r.nextInt(30)][r.nextInt(30)] = true;
            full[1][1] = gone[1][1] = full[28][27] = gone[28][27] = false;
            Walk.Blocks b = (x, y, z) -> x < 0 || z < 0 || x > 29 || z > 29 || (y <= 69 ? y < 40 || !gone[x][z] : full[x][z] && y < 74);
            List<int[]> path = Walk.to(b, new int[] {1, 70, 1}, List.of(new Walk.Goal(28, 70, 27, 0)), 20_000);
            if (path == null) continue;
            found++;
            List<int[]> line = Walk.corners(b, path);
            assertArrayEquals(path.getFirst(), line.getFirst());
            assertArrayEquals(path.getLast(), line.getLast());
            assertTrue(length(line) <= length(path) + 1e-9);
            inside(b, line);
        }
        assertTrue(found > 60, "poucas salas com caminho: " + found);
    }

    private static void inside(Walk.Blocks b, List<int[]> line) {
        for (int i = 1; i < line.size(); i++) {
            int[] p = line.get(i - 1);
            int[] q = line.get(i);
            if (p[1] != q[1] || Math.abs(p[0] - q[0]) <= 1 && Math.abs(p[2] - q[2]) <= 1) continue; // de um bloco para o vizinho, quem garante é a busca
            for (int k = 0; k <= 400; k++) {
                int x = (int) Math.floor(p[0] + 0.5 + (q[0] - p[0]) * k / 400.0);
                int z = (int) Math.floor(p[2] + 0.5 + (q[2] - p[2]) * k / 400.0);
                assertFalse(b.solid(x, p[1], z) || b.solid(x, p[1] + 1, z), "raspa em " + x + "," + z);
                assertTrue(b.solid(x, p[1] - 1, z), "sem chão em " + x + "," + z);
            }
        }
    }
}
