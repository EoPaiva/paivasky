package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PadMazeTest {
    private static final int[][] CELLS = {{4, 6}, {4, 14}, {4, 22}, {12, 22}, {20, 22}, {20, 14}, {20, 6}};
    private final List<double[]> pads = new ArrayList<>();
    private final PadMaze maze;

    PadMazeTest() {
        for (int[] c : CELLS) for (int i = 0; i < 4; i++) pads.add(new double[] {c[0] + i / 2 * 6 + 0.5, c[1] + i % 2 * 6 + 0.5});
        maze = new PadMaze(pads);
    }

    /** Leva o jogador para dentro da cela, ao lado da placa, virado para a certa. */
    private void go(double fromX, double fromZ, int to, int exit) {
        int[] cell = CELLS[to / 4];
        double x = pads.get(to)[0] + (pads.get(to)[0] < cell[0] + 3 ? 1 : -1);
        double z = pads.get(to)[1] + (pads.get(to)[1] < cell[1] + 3 ? 1 : -1);
        double[] e = pads.get(exit);
        maze.moved(fromX, fromZ, x, z, (float) (Math.toDegrees(Math.atan2(e[1] - z, e[0] - x)) - 90));
    }

    @Test
    void twoTeleportsCrossAtTheRightPad() {
        int exit = 18; // na cela da outra ponta
        assertEquals(List.of(), maze.maybe());
        go(15.5, 12.5, 0, exit);
        assertTrue(maze.maybe().contains(exit) && maze.maybe().size() < 8, "sobram " + maze.maybe());
        go(pads.get(3)[0], pads.get(3)[1], 24, exit);
        assertEquals(exit, maze.maybe().getFirst(), "sobram " + maze.maybe());
        assertTrue(maze.maybe().size() <= 2, "sobram " + maze.maybe());
        assertTrue(maze.used(0) && maze.used(3) && maze.used(24));
    }

    @Test
    void theNextStepIsInThisCellAndNeverAUsedOne() {
        go(15.5, 12.5, 0, 18);
        int next = maze.next();
        assertTrue(next > 0 && next < 4, "a placa " + next);
        go(pads.get(next)[0], pads.get(next)[1], 1, 18);
        assertTrue(maze.next() > 0 && maze.next() < 4 && maze.next() != next && maze.next() != 1);
    }

    @Test
    void padsOnBothSidesOfAWallAreNotMixedUp() {
        go(15.5, 12.5, 1, 18); // a parede entre as celas separa esta da 4, a dois blocos
        assertTrue(maze.used(1));
        assertFalse(maze.used(4));
    }

    /** O servidor também puxa o jogador de volta quando a conexão falha. */
    @Test
    void beingPulledBackIsNotATeleport() {
        go(15.5, 12.5, 0, 18);
        List<Integer> before = maze.maybe();
        int next = maze.next();
        maze.moved(15.5, 2.5, 15.5, 12.5, 77);
        assertEquals(before, maze.maybe());
        assertEquals(next, maze.next());
    }

    @Test
    void theLastOneLeftIsTheRightOne() {
        for (int i = 0; i < 27; i++) go(15.5, 12.5, i, 3);
        assertEquals(List.of(27), maze.maybe());
    }

    /** Milhares de labirintos sorteados, com a direção um pouco torta: quando ele diz que é a saída, tem que ser. */
    @Test
    void whenItSaysExitItIsTheExit() {
        java.util.Random random = new java.util.Random(7);
        int games = 3000;
        int said = 0;
        int wrong = 0;
        int steps = 0;
        int lost = 0;
        for (int g = 0; g < games; g++) {
            PadMaze m = new PadMaze(pads);
            int exit = random.nextInt(28);
            // As placas vêm em pares; a certa leva para fora
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < 28; i++) if (i != exit) order.add(i);
            java.util.Collections.shuffle(order, random);
            int[] pair = new int[28];
            java.util.Arrays.fill(pair, -1);
            int first = order.removeFirst(); // a que vem da entrada
            for (int i = 0; i < 26; i += 2) {
                pair[order.get(i)] = order.get(i + 1);
                pair[order.get(i + 1)] = order.get(i);
            }
            int at = first;
            double fromX = 15.5;
            double fromZ = 12.5;
            int walked = 0;
            boolean told = false;
            while (walked++ < 28) {
                int[] cell = CELLS[at / 4];
                double x = pads.get(at)[0] + (pads.get(at)[0] < cell[0] + 3 ? 1 : -1);
                double z = pads.get(at)[1] + (pads.get(at)[1] < cell[1] + 3 ? 1 : -1);
                double ex = pads.get(exit)[0] + random.nextDouble(-0.3, 0.3);
                double ez = pads.get(exit)[1] + random.nextDouble(-0.3, 0.3);
                m.moved(fromX, fromZ, x, z, (float) (Math.toDegrees(Math.atan2(ez - z, ex - x)) - 90 + random.nextGaussian() * 1.5));
                if (!told && m.exit() >= 0) {
                    told = true;
                    said++;
                    if (m.exit() != exit) wrong++;
                }
                int next = m.next();
                if (next == exit) break;
                if (next < 0 || pair[next] < 0) break;
                fromX = pads.get(next)[0];
                fromZ = pads.get(next)[1];
                at = pair[next];
            }
            steps += walked;
            if (!told) lost++;
        }
        System.out.printf("[labirinto] disse em %d de %d, errou %d, calado %d, passos %.2f%n", said, games, wrong, lost, steps / (double) games);
        assertTrue(wrong <= said * 0.02, "errou " + wrong + " de " + said);
        assertTrue(said >= games * 0.6, "só disse em " + said);
    }
}
