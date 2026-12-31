package com.exemplo.paivapack.core;

import java.util.List;

/** As contas de quem arrasta painéis: o encaixe, mover vários juntos e pôr todos na mesma linha. Em pontos da tela. */
public final class Arrange {
    public record Box(int x, int y, int w, int h) { }

    /** @param guide onde riscar a linha do encaixe, ou -1 sem encaixe */
    public record Pull(int at, int guide) { }

    public enum Side { LEFT, CENTER, RIGHT, TOP, MIDDLE, BOTTOM }

    private Arrange() { }

    /**
     * Perto da margem, do meio da tela ou da linha de outro painel, encaixa no mais próximo.
     *
     * @param others começo e fim de cada um dos outros, no mesmo eixo
     */
    public static Pull pull(int at, int size, int screen, int margin, double reach, List<int[]> others) {
        Pull best = new Pull(at, -1);
        double least = reach;
        for (int[] o : lines(size, screen, margin, others)) {
            double off = Math.abs(at - o[0]);
            if (off > least || best.guide >= 0 && off == least) continue;
            least = off;
            best = new Pull(o[0], o[1]);
        }
        return best;
    }

    private static List<int[]> lines(int size, int screen, int margin, List<int[]> others) {
        List<int[]> all = new java.util.ArrayList<>(List.of(new int[] {margin, margin}, new int[] {screen - margin - size, screen - margin}, new int[] {(screen - size) / 2, screen / 2}));
        for (int[] o : others) {
            all.add(new int[] {o[0], o[0]});
            all.add(new int[] {o[1] - size, o[1]});
            all.add(new int[] {(o[0] + o[1] - size) / 2, (o[0] + o[1]) / 2});
        }
        return all;
    }

    /** Quanto dá para andar sem ninguém sair da tela: as distâncias entre eles não mudam. */
    public static int[] together(List<Box> boxes, int dx, int dy, int screenW, int screenH) {
        for (Box b : boxes) {
            dx = Math.clamp(dx, Math.min(0, -b.x), Math.max(0, screenW - b.w - b.x));
            dy = Math.clamp(dy, Math.min(0, -b.y), Math.max(0, screenH - b.h - b.y));
        }
        return new int[] {dx, dy};
    }

    /** O novo começo de um deles para todos ficarem na linha do que está mais para aquele lado. Só muda o eixo pedido. */
    public static Box line(Box b, List<Box> all, Side side) {
        int left = all.stream().mapToInt(Box::x).min().orElse(b.x), right = all.stream().mapToInt(o -> o.x + o.w).max().orElse(b.x + b.w);
        int top = all.stream().mapToInt(Box::y).min().orElse(b.y), bottom = all.stream().mapToInt(o -> o.y + o.h).max().orElse(b.y + b.h);
        return switch (side) {
            case LEFT -> new Box(left, b.y, b.w, b.h);
            case CENTER -> new Box((left + right - b.w) / 2, b.y, b.w, b.h);
            case RIGHT -> new Box(right - b.w, b.y, b.w, b.h);
            case TOP -> new Box(b.x, top, b.w, b.h);
            case MIDDLE -> new Box(b.x, (top + bottom - b.h) / 2, b.w, b.h);
            case BOTTOM -> new Box(b.x, bottom - b.h, b.w, b.h);
        };
    }
}
