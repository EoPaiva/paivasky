package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Um terminal do andar 7 para treinar, com os mesmos espaços e regras do jogo. */
public final class TerminalGame {
    public enum Kind {
        PANES("Correct all the panes!", 5), ORDER("Click in order!", 4), STARTS("", 5), COLOR("", 6), SAME("Change all to same color!", 5), MELODY("Click the button on time!", 6);

        private final String title;
        public final int rows;

        Kind(String title, int rows) {
            this.title = title;
            this.rows = rows;
        }
    }

    /** O item de um espaço. A borda tem nome vazio. */
    public record Thing(String item, String name) { }

    private static final List<String> WHEEL = List.of("red", "orange", "yellow", "green", "blue");
    private static final List<String> COLORS = List.of("red", "orange", "yellow", "lime", "green", "blue", "light_blue", "cyan", "purple", "magenta", "pink", "white", "light_gray", "gray", "black", "brown");
    private static final List<String> SHAPES = List.of("dye", "wool", "stained_glass", "terracotta", "concrete");
    /** O vidro da melodia anda uma casa neste tempo. */
    private static final long STEP = 500;
    private static final int LANES = 5;

    private final Kind kind;
    private final String title;
    private final Terminal.Cell[] cells;
    private final Random random;
    private int target;
    private int lane;
    private int misses;

    /** @param things itens com nome, para "começa com" */
    public TerminalGame(Kind kind, Random random, List<Thing> things) {
        this.kind = kind;
        this.random = random;
        cells = new Terminal.Cell[kind.rows * 9];
        for (int i = 0; i < cells.length; i++) put(i, "black_stained_glass_pane", "", 1, false);
        title = switch (kind) {
            case PANES -> panes();
            case ORDER -> order();
            case STARTS -> starts(things);
            case COLOR -> colors();
            case SAME -> same();
            case MELODY -> melody();
        };
    }

    private void put(int slot, String item, String name, int count, boolean glint) { cells[slot] = new Terminal.Cell(slot, item, name, count, glint); }

    private static List<Integer> slots(int row, int rows, int col, int cols) {
        List<Integer> all = new ArrayList<>();
        for (int r = row; r < row + rows; r++) for (int c = col; c < col + cols; c++) all.add(r * 9 + c);
        return all;
    }

    private String panes() {
        for (int s : slots(1, 3, 2, 5)) pane(s, random.nextInt(4) == 0);
        if (done()) pane(slots(1, 3, 2, 5).get(random.nextInt(15)), false);
        return kind.title;
    }

    private void pane(int slot, boolean on) { put(slot, on ? "lime_stained_glass_pane" : "red_stained_glass_pane", on ? "On" : "Off", 1, false); }

    private String order() {
        List<Integer> where = slots(1, 2, 1, 7);
        Collections.shuffle(where, random);
        for (int i = 0; i < where.size(); i++) put(where.get(i), "red_stained_glass_pane", "" + (i + 1), i + 1, false);
        return kind.title;
    }

    private String starts(List<Thing> things) {
        List<Thing> pool = new ArrayList<>(things);
        Collections.shuffle(pool, random);
        String letter = pool.getFirst().name().substring(0, 1).toUpperCase(Locale.ROOT);
        List<Thing> right = pool.stream().filter(t -> t.name().toUpperCase(Locale.ROOT).startsWith(letter)).limit(4 + random.nextInt(4)).toList();
        fill(slots(1, 3, 1, 7), right, pool.stream().filter(t -> !t.name().toUpperCase(Locale.ROOT).startsWith(letter)).toList());
        return "What starts with: '" + letter + "'?";
    }

    private String colors() {
        List<Thing> all = new ArrayList<>();
        for (String c : COLORS) for (String s : SHAPES) all.add(new Thing(c + "_" + s, words(c + "_" + s)));
        Collections.shuffle(all, random);
        String color = COLORS.get(random.nextInt(COLORS.size()));
        List<Thing> right = all.stream().filter(t -> color.equals(Terminal.color(t.item()))).limit(3 + random.nextInt(3)).toList();
        fill(slots(1, 4, 1, 7), right, all.stream().filter(t -> !color.equals(Terminal.color(t.item()))).toList());
        return "Select all the " + (color.equals("light_gray") ? "SILVER" : color.replace('_', ' ').toUpperCase(Locale.ROOT)) + " items!";
    }

    private void fill(List<Integer> where, List<Thing> right, List<Thing> others) {
        List<Thing> all = new ArrayList<>(right);
        for (int i = 0; all.size() < where.size(); i++) all.add(others.get(i % others.size()));
        Collections.shuffle(all, random);
        for (int i = 0; i < where.size(); i++) put(where.get(i), all.get(i).item(), all.get(i).name(), 1, false);
    }

    private static String words(String id) {
        StringBuilder all = new StringBuilder();
        for (String w : id.split("_")) all.append(all.isEmpty() ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return all.toString();
    }

    private String same() {
        do {
            for (int s : slots(1, 3, 3, 3)) turn(s, random.nextInt(WHEEL.size()));
        } while (done());
        return kind.title;
    }

    private void turn(int slot, int color) { put(slot, WHEEL.get(color) + "_stained_glass_pane", words(WHEEL.get(color)), 1, false); }

    private String melody() {
        target = random.nextInt(LANES);
        for (int row = 1; row <= 4; row++) put(row * 9 + 7, row == 1 ? "lime_terracotta" : "red_terracotta", "Button", 1, false);
        tick(0);
        return kind.title;
    }

    /** Onde está o vidro que anda: vai até o fim e volta. */
    private static int moving(long time) {
        int at = (int) (time / STEP % (2 * LANES - 2));
        return at < LANES ? at : 2 * LANES - 2 - at;
    }

    /** Só a melodia muda sozinha. @param time desde o começo */
    public void tick(long time) {
        if (kind != Kind.MELODY || done()) return;
        for (int col = 0; col < LANES; col++) {
            put(1 + col, col == target ? "magenta_stained_glass_pane" : "black_stained_glass_pane", "", 1, false);
            for (int row = 1; row <= 4; row++) {
                boolean on = row - 1 == lane && col == moving(time);
                put(row * 9 + 1 + col, on ? "lime_stained_glass_pane" : row - 1 == lane ? "red_stained_glass_pane" : "white_stained_glass_pane", "", 1, false);
            }
        }
    }

    /** @return verdadeiro se o clique valeu */
    public boolean click(int slot, boolean right, long time) {
        boolean good = slot >= 0 && slot < cells.length && !done() && take(cells[slot], right, time);
        if (!good) misses++;
        return good;
    }

    private boolean take(Terminal.Cell c, boolean right, long time) {
        switch (kind) {
            case PANES -> {
                if (c.name().isEmpty()) return false;
                boolean on = c.name().equals("On");
                pane(c.slot(), !on);
                return !on;
            }
            case ORDER -> {
                if (!c.item().equals("red_stained_glass_pane") || left().stream().anyMatch(o -> o.count() < c.count())) return false;
                put(c.slot(), "lime_stained_glass_pane", c.name(), c.count(), false);
                return true;
            }
            case STARTS, COLOR -> {
                if (Terminal.of(title).solve(cells()).stream().noneMatch(m -> m.slot() == c.slot())) return false;
                put(c.slot(), c.item(), c.name(), 1, true);
                return true;
            }
            case SAME -> {
                int at = c.name().isEmpty() ? -1 : WHEEL.indexOf(Terminal.color(c.item()));
                if (at < 0) return false;
                turn(c.slot(), Math.floorMod(at + (right ? -1 : 1), WHEEL.size()));
                return true;
            }
            default -> {
                if (c.slot() != (lane + 1) * 9 + 7 || moving(time) != target) return false;
                put(c.slot(), "green_terracotta", "Button", 1, false);
                lane++;
                target = random.nextInt(LANES);
                if (lane < 4) put((lane + 1) * 9 + 7, "lime_terracotta", "Button", 1, false);
                return true;
            }
        }
    }

    private List<Terminal.Cell> left() {
        return cells().stream().filter(c -> c.item().equals("red_stained_glass_pane")).sorted(Comparator.comparingInt(Terminal.Cell::count)).toList();
    }

    public boolean done() { return kind == Kind.MELODY ? lane == 4 : kind == Kind.PANES || kind == Kind.ORDER ? left().isEmpty() : hints().isEmpty(); }

    /** O que falta clicar, como o mod marca no jogo. */
    public List<Terminal.Mark> hints() {
        if (kind == Kind.MELODY) return List.of();
        String name = title == null ? kind.title : title;
        return Terminal.of(name).solve(cells());
    }

    public List<Terminal.Cell> cells() { return List.of(cells); }

    public String title() { return title; }

    public Kind kind() { return kind; }

    public int misses() { return misses; }
}
