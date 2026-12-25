package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Empilha os painéis que o jogador não moveu, para um nunca cobrir o outro nem o que o jogo já desenha: o placar, o chat e a linha de vida
 * e mana acima da barra de itens.
 */
public final class Stack {
    /** Esquerda e topo descem; o canto de baixo da direita sobe. */
    public enum Side { LEFT, TOP, RIGHT, CORNER }

    /** Um lugar ocupado, medido como a pilha anda: {@code near} e {@code far} a partir do lado dela, {@code from} e {@code to} a partir de onde ela começa. */
    private record Taken(int near, int far, int from, int to, boolean wall) { }

    private final Side side;
    private final int screenW;
    private final int screenH;
    private final int edge;
    private final int gap;
    private final List<Taken> taken = new ArrayList<>();
    private int start;
    private int widest;
    private int next;
    private int left;
    private int top;
    private boolean crowded;

    /** @param edge distância até a borda da tela */
    public Stack(Side side, int screenW, int screenH, int edge, int gap) {
        this.side = side;
        this.screenW = screenW;
        this.screenH = screenH;
        this.edge = edge;
        this.gap = gap;
        start = edge;
        next = first();
    }

    private int first() { return side == Side.TOP ? screenH * 8 / 100 : edge; }

    /** @param wall a coluna para antes deste lugar; sem isso, ela continua depois dele */
    public Stack avoid(int fromX, int fromY, int toX, int toY, boolean wall) {
        boolean mirrored = side == Side.RIGHT || side == Side.CORNER;
        boolean up = side == Side.CORNER;
        taken.add(new Taken(mirrored ? screenW - toX : fromX, mirrored ? screenW - fromX : toX, up ? screenH - toY : fromY, up ? screenH - fromY : toY, wall));
        return this;
    }

    /** Verdadeiro se algum painel não achou lugar livre. */
    public boolean crowded() { return crowded; }

    /** Reserva o lugar do próximo painel. */
    public void add(int width, int height) {
        if (side != Side.TOP) search(width, height);
        left = switch (side) {
            case LEFT -> start;
            case TOP -> (screenW - width) / 2;
            case RIGHT, CORNER -> Math.max(0, screenW - start - width);
        };
        top = side == Side.CORNER ? Math.max(0, screenH - next - height) : next;
        next += height + gap;
        widest = Math.max(widest, width);
    }

    /** Desce a coluna, e abre outra ao lado quando ela acaba, até achar um lugar livre. */
    private void search(int width, int height) {
        int passed = 0; // até onde vai o que já ficou para trás nesta coluna
        while (start + width <= screenW - edge) {
            Taken hit = hit(width, height);
            if (hit == null && next + height <= screenH - edge) return;
            if (hit != null && !hit.wall) {
                next = hit.to + gap;
                passed = Math.max(passed, hit.far);
                continue;
            }
            if (widest > 0) start += widest + gap;
            else if (hit != null) start = hit.far + gap;
            else if (passed > 0) start = passed + gap;
            else break; // mais alto do que a tela
            widest = 0;
            passed = 0;
            next = first();
        }
        crowded = true;
        start = edge;
        next = first();
    }

    private Taken hit(int width, int height) {
        for (Taken t : taken) {
            if (start < t.far + gap && t.near < start + width + gap && next < t.to + gap && t.from < next + height + gap) return t;
        }
        return null;
    }

    public int left() { return left; }

    public int top() { return top; }
}
