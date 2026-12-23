package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Escavação de fósseis: onde é mais provável que o resto dele esteja. As formas vêm do Skyblocker (LGPL-3.0). */
public final class Fossil {
    public static final int WIDTH = 9;
    public static final int HEIGHT = 6;

    /** O que se sabe de cada espaço. */
    public enum Tile { UNKNOWN, EMPTY, BONE }

    /** @param left quantos espaços ainda faltam cavar no melhor caso */
    public record Guess(double[] chance, int possible, String name, int left) { }

    /** @param turns 0 a 3 giros à direita; 4 a 7 são os mesmos depois de virar de cabeça para baixo */
    private record Shape(String name, String turns, String... rows) { }

    private record Placed(Shape shape, long bones, int count) { }

    private static final List<Shape> SHAPES = List.of(
            new Shape("Claw", "0256", ".#....", "####..", ".##.#.", ".#.#.#", "..#.#."),
            new Shape("Tusk", "0127", "....#", ".#..#", "#...#", ".#.#.", "..#.."),
            new Shape("Ugly", "0123", "..##..", ".####.", "######", ".####."),
            new Shape("Helix", "0127", "#####", "#...#", "#.#.#", "#.###"),
            new Shape("Webbed", "04", "...#...", "#..#..#", ".#.#.#.", "..###.."),
            new Shape("Footprint", "0123", "#.#.#", "#.#.#", ".###.", ".###.", "..#.."),
            new Shape("Clubbed", "0246", "......##", ".#....##", "#....#..", ".####..."),
            new Shape("Spine", "0123", "..##..", ".####.", "######"));
    private static final double ROUNDING = 0.11;
    private static List<Placed> all;

    private Fossil() { }

    /** @param tiles 54 espaços, da esquerda para a direita e de cima para baixo
     *  @param percent quanto do fóssil já saiu, como o menu mostra; negativo se não se sabe */
    public static Guess solve(Tile[] tiles, double percent) {
        long bones = 0;
        long empty = 0;
        for (int i = 0; i < WIDTH * HEIGHT; i++) {
            if (tiles[i] == Tile.BONE) bones |= 1L << i;
            if (tiles[i] == Tile.EMPTY) empty |= 1L << i;
        }
        int[] hits = new int[WIDTH * HEIGHT];
        int possible = 0;
        int left = WIDTH * HEIGHT;
        String name = null;
        boolean mixed = false;
        for (Placed p : places()) {
            if ((p.bones & bones) != bones || (p.bones & empty) != 0) continue;
            if (percent > 0 && Math.abs(100.0 * Long.bitCount(bones) / p.count - percent) > ROUNDING) continue;
            possible++;
            left = Math.min(left, p.count - Long.bitCount(bones));
            mixed |= name != null && !name.equals(p.shape.name);
            name = p.shape.name;
            for (int i = 0; i < hits.length; i++) if ((p.bones >> i & 1) == 1 && tiles[i] == Tile.UNKNOWN) hits[i]++;
        }
        double[] chance = new double[hits.length];
        if (possible > 0) for (int i = 0; i < hits.length; i++) chance[i] = (double) hits[i] / possible;
        return new Guess(chance, possible, mixed ? null : name, possible == 0 ? 0 : left);
    }

    /** Toda forma, em todo giro e todo lugar em que cabe. */
    private static List<Placed> places() {
        if (all != null) return all;
        List<Placed> made = new ArrayList<>();
        for (Shape s : SHAPES) {
            for (char t : s.turns.toCharArray()) {
                boolean[][] grid = turn(s.rows, t - '0');
                for (int y = 0; y + grid.length <= HEIGHT; y++) for (int x = 0; x + grid[0].length <= WIDTH; x++) {
                    long bones = 0;
                    for (int r = 0; r < grid.length; r++) for (int c = 0; c < grid[0].length; c++) {
                        if (grid[r][c]) bones |= 1L << (y + r) * WIDTH + x + c;
                    }
                    made.add(new Placed(s, bones, Long.bitCount(bones)));
                }
            }
        }
        return all = made;
    }

    private static boolean[][] turn(String[] rows, int way) {
        boolean[][] grid = new boolean[rows.length][rows[0].length()];
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < grid[0].length; c++) {
            grid[r][c] = rows[way >= 4 ? rows.length - 1 - r : r].charAt(c) == '#';
        }
        for (int i = 0; i < way % 4; i++) {
            boolean[][] next = new boolean[grid[0].length][grid.length];
            for (int r = 0; r < grid.length; r++) for (int c = 0; c < grid[0].length; c++) next[c][grid.length - 1 - r] = grid[r][c];
            grid = next;
        }
        return grid;
    }
}
