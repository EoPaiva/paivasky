package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Onde pôr os painéis que o jogador moveu e ficaram tortos ou por cima de outra coisa. Só propõe: quem aplica é o jogador.
 * Os que estão na pilha automática já se arrumam sozinhos, então aqui eles são só lugar ocupado.
 */
public final class Tidy {
    /** @param moved foi o jogador que o pôs ali; os outros não saem do lugar */
    public record Box(String id, int x, int y, int w, int h, boolean moved) {
        boolean over(Box o, int gap) { return x < o.x + o.w + gap && o.x < x + w + gap && y < o.y + o.h + gap && o.y < y + h + gap; }

        Box to(int nx, int ny) { return new Box(id, nx, ny, w, h, moved); }
    }

    public enum Why { COVERS, OUT, CROOKED }

    /** @param other com quem ele se choca ou se alinha; vazio se é a borda da tela */
    public record Change(String id, int x, int y, Why why, String other) { }

    /** @param stuck os que cobrem algo e não têm para onde ir */
    public record Plan(List<Change> changes, List<String> stuck) { }

    private static final int PASSES = 8;

    private Tidy() { }

    /** @param edge a margem até a borda; @param near a diferença que parece erro, e não escolha; @param kept os que o jogador mandou deixar */
    public static Plan of(List<Box> all, int width, int height, int edge, int gap, int near, Set<String> kept) {
        Map<String, Change> changes = new LinkedHashMap<>();
        Plan next = new Plan(List.of(), List.of());
        // Um que se mexe pode abrir ou fechar o caminho de outro: repete até sossegar
        for (int i = 0; i < PASSES; i++) {
            next = pass(all.stream().map(b -> changes.containsKey(b.id) ? b.to(changes.get(b.id).x, changes.get(b.id).y) : b).toList(), width, height, edge, gap, near, kept);
            if (next.changes.isEmpty()) break;
            for (Change c : next.changes) changes.merge(c.id, c, (first, last) -> new Change(c.id, last.x, last.y, first.why, first.other));
        }
        changes.values().removeIf(c -> all.stream().anyMatch(b -> b.id.equals(c.id) && b.x == c.x && b.y == c.y));
        return new Plan(List.copyOf(changes.values()), next.stuck);
    }

    private static Plan pass(List<Box> all, int width, int height, int edge, int gap, int near, Set<String> kept) {
        List<Box> fixed = new ArrayList<>(all.stream().filter(b -> !b.moved || kept.contains(b.id)).toList());
        List<Change> changes = new ArrayList<>();
        List<String> stuck = new ArrayList<>();
        for (Box b : all.stream().filter(b -> b.moved && !kept.contains(b.id)).sorted(Comparator.comparingInt(Box::y).thenComparingInt(Box::x)).toList()) {
            Box in = b.to(inside(b.x, b.w, width, edge), inside(b.y, b.h, height, edge));
            Why why = in.equals(b) ? null : Why.OUT;
            String other = "";
            Box hit = first(in, fixed);
            if (hit == null) {
                Box at = in;
                List<Box> beside = all.stream().filter(o -> !o.id.equals(b.id) && at.over(o, gap * 8)).toList();
                // Quem já está na linha de um vizinho fica nela: dois vizinhos tortos não disputam o painel
                boolean column = beside.stream().anyMatch(o -> o.x == at.x || o.x + o.w == at.x + at.w);
                boolean row = beside.stream().anyMatch(o -> o.y == at.y || o.y + o.h == at.y + at.h);
                for (Box o : fixed) {
                    if (!at.over(o, gap * 8)) continue;
                    Box line = column ? in : in.to(snap(in.x, in.w, o.x, o.w, near), in.y);
                    if (line.equals(in) && !row) line = in.to(in.x, snap(in.y, in.h, o.y, o.h, near));
                    if (line.equals(in) || first(line, fixed) != null || !fits(line, width, height, edge)) continue;
                    in = line;
                    why = Why.CROOKED;
                    other = o.id;
                    break;
                }
            } else {
                Box free = free(in, fixed, width, height, edge, gap);
                if (free == null) {
                    stuck.add(b.id);
                    fixed.add(b);
                    continue;
                }
                in = free;
                why = Why.COVERS;
                other = hit.id;
            }
            if (why != null) changes.add(new Change(b.id, in.x, in.y, why, other));
            fixed.add(in);
        }
        return new Plan(changes, stuck);
    }

    private static int inside(int at, int size, int screen, int edge) { return size + 2 * edge > screen ? at : Math.clamp(at, edge, screen - edge - size); }

    private static boolean fits(Box b, int width, int height, int edge) { return b.x >= edge && b.y >= edge && b.x + b.w <= width - edge && b.y + b.h <= height - edge; }

    private static Box first(Box b, List<Box> fixed) { return fixed.stream().filter(o -> b.over(o, 0)).findFirst().orElse(null); }

    /** Encosta a ponta de um na ponta do outro, se a diferença é pequena. */
    private static int snap(int at, int size, int other, int otherSize, int near) {
        if (Math.abs(at - other) <= near) return other;
        return Math.abs(at + size - other - otherSize) <= near ? other + otherSize - size : at;
    }

    /** O lugar livre mais perto: encostado nas bordas ou nas pontas do que já está na tela. */
    private static Box free(Box b, List<Box> fixed, int width, int height, int edge, int gap) {
        List<Integer> xs = new ArrayList<>(List.of(b.x, edge, width - edge - b.w)), ys = new ArrayList<>(List.of(b.y, edge, height - edge - b.h));
        for (Box o : fixed) {
            xs.addAll(List.of(o.x, o.x + o.w - b.w, o.x + o.w + gap, o.x - gap - b.w));
            ys.addAll(List.of(o.y, o.y + o.h - b.h, o.y + o.h + gap, o.y - gap - b.h));
        }
        Box best = null;
        long least = Long.MAX_VALUE;
        for (int x : xs) for (int y : ys) {
            long dx = x - b.x, dy = y - b.y, away = dx * dx + dy * dy;
            Box to = b.to(x, y);
            if (away >= least || !fits(to, width, height, edge) || first(to, fixed) != null) continue;
            best = to;
            least = away;
        }
        return best;
    }
}
