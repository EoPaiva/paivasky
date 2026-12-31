package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que falta clicar em cada terminal do andar 7. Só marca; quem clica é o jogador. */
public final class Terminal {
    /** @param item id do Minecraft, sem "minecraft:" */
    public record Cell(int slot, String item, String name, int count, boolean glint) { }

    /** @param strength de 0 a 1: o próximo clique é o mais forte */
    public record Mark(int slot, String text, float strength) { }

    private enum Kind { ORDER, STARTS, COLOR, SAME, PANES }

    private static final Pattern STARTS = Pattern.compile("What starts with: ['\"](.+)['\"]\\?");
    private static final Pattern COLOR = Pattern.compile("Select all the (.+) items!");
    /** A ordem em que cada clique esquerdo troca a cor do vidro. */
    private static final List<String> WHEEL = List.of("red", "orange", "yellow", "green", "blue");
    private static final Map<String, String> OTHER_DYES = Map.of("bone_meal", "white", "lapis_lazuli", "blue",
            "cocoa_beans", "brown", "ink_sac", "black");
    private static final Pattern DYED = Pattern.compile("(.+)_(?:dye|wool|stained_glass|stained_glass_pane|terracotta|concrete)");

    private final Kind kind;
    private final String wanted;

    private Terminal(Kind kind, String wanted) {
        this.kind = kind;
        this.wanted = wanted;
    }

    /** O terminal com esse título, ou nulo. */
    public static Terminal of(String title) {
        if (title.equals("Click in order!")) return new Terminal(Kind.ORDER, "");
        if (title.equals("Change all to same color!")) return new Terminal(Kind.SAME, "");
        if (title.equals("Correct all the panes!")) return new Terminal(Kind.PANES, "");
        Matcher starts = STARTS.matcher(title);
        if (starts.matches()) return new Terminal(Kind.STARTS, starts.group(1).toLowerCase(Locale.ROOT));
        Matcher color = COLOR.matcher(title);
        if (!color.matches()) return null;
        String name = color.group(1).toLowerCase(Locale.ROOT).replace(' ', '_');
        return new Terminal(Kind.COLOR, name.equals("silver") ? "light_gray" : name);
    }

    public Solver solver() {
        return switch (kind) {
            case ORDER -> Solver.ORDER;
            case STARTS -> Solver.STARTS;
            case COLOR -> Solver.COLORS;
            case SAME -> Solver.SAME;
            case PANES -> Solver.PANES;
        };
    }

    public List<Mark> solve(List<Cell> cells) {
        return switch (kind) {
            case ORDER -> order(cells);
            case SAME -> same(cells);
            case PANES -> all(cells.stream().filter(c -> c.item.equals("red_stained_glass_pane")).toList());
            // O item já clicado fica com brilho
            case STARTS -> all(cells.stream().filter(c -> !c.glint && !filler(c) && c.name.toLowerCase(Locale.ROOT).startsWith(wanted)).toList());
            case COLOR -> all(cells.stream().filter(c -> !c.glint && !filler(c) && wanted.equals(color(c.item))).toList());
        };
    }

    /** Se este clique resolve alguma coisa. Sem nada marcado ainda, tudo passa. @param button 1 é o direito */
    public boolean allows(List<Cell> cells, int slot, int button) {
        List<Mark> marks = solve(cells);
        if (marks.isEmpty()) return true;
        for (Mark m : marks) {
            if (m.slot != slot) continue;
            return kind == Kind.SAME ? m.text.startsWith("-") == (button == 1) : kind != Kind.ORDER || m.strength == 1;
        }
        return false;
    }

    private static List<Mark> all(List<Cell> cells) { return cells.stream().map(c -> new Mark(c.slot, "", 1)).toList(); }

    /** O vidro da borda não tem nome. */
    private static boolean filler(Cell c) { return c.name.isBlank() || c.item.equals("black_stained_glass_pane") && c.name.length() < 2; }

    static String color(String item) {
        String other = OTHER_DYES.get(item);
        if (other != null) return other;
        Matcher m = DYED.matcher(item);
        return m.matches() ? m.group(1) : null;
    }

    private static List<Mark> order(List<Cell> cells) {
        List<Cell> left = cells.stream().filter(c -> c.item.equals("red_stained_glass_pane")).sorted(Comparator.comparingInt(Cell::count)).toList();
        List<Mark> marks = new ArrayList<>();
        for (int i = 0; i < Math.min(3, left.size()); i++) marks.add(new Mark(left.get(i).slot, "", 1 - i * 0.35F));
        return marks;
    }

    /** Escolhe a cor que pede menos cliques no total. Número negativo: botão direito, que anda para trás. */
    private static List<Mark> same(List<Cell> cells) {
        int best = -1;
        int fewest = Integer.MAX_VALUE;
        for (int target = 0; target < WHEEL.size(); target++) {
            int sum = 0;
            for (Cell c : cells) if (wheel(c) >= 0) sum += Math.abs(turns(wheel(c), target));
            if (sum < fewest) {
                fewest = sum;
                best = target;
            }
        }
        List<Mark> marks = new ArrayList<>();
        for (Cell c : cells) {
            int turns = wheel(c) < 0 ? 0 : turns(wheel(c), best);
            if (turns != 0) marks.add(new Mark(c.slot, "" + turns, 1));
        }
        return marks;
    }

    private static int wheel(Cell c) { return c.item.endsWith("_stained_glass_pane") ? WHEEL.indexOf(color(c.item)) : -1; }

    private static int turns(int from, int to) {
        int ahead = Math.floorMod(to - from, WHEEL.size());
        return ahead <= WHEEL.size() / 2 ? ahead : ahead - WHEEL.size();
    }
}
