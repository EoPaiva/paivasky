package com.exemplo.paivapack.core;

/**
 * Empilha os painéis que o jogador não moveu, para um nunca cobrir o outro. Os lados fogem do que o SkyBlock já ocupa: o placar no meio da
 * direita e a linha de vida e mana acima da barra de itens.
 */
public final class Stack {
    /** Esquerda e topo descem; o canto de baixo da direita sobe. */
    public enum Side { LEFT, TOP, RIGHT, CORNER }

    private final Side side;
    private final int screenW;
    private final int screenH;
    private final int edge;
    private final int gap;
    private int start;
    private int widest;
    private int next;
    private int left;
    private int top;
    private int limit;
    private int highest;

    /** @param edge distância até a borda da tela */
    public Stack(Side side, int screenW, int screenH, int edge, int gap) {
        this.side = side;
        this.screenW = screenW;
        this.screenH = screenH;
        this.edge = edge;
        this.gap = gap;
        start = edge;
        limit = screenH - edge;
        highest = screenH;
        next = first();
    }

    private int first() { return side == Side.TOP ? screenH * 8 / 100 : edge; }

    /** A pilha não passa desta altura: ali começa a do canto. */
    public Stack until(int bottom) {
        limit = Math.min(limit, bottom - gap);
        return this;
    }

    /** O ponto mais alto que a pilha já ocupou; a altura da tela, se está vazia. */
    public int highest() { return highest; }

    /** Reserva o lugar do próximo painel. */
    public void add(int width, int height) {
        if (next > first() && next + height > limit) { // não cabe: abre outra coluna ao lado
            start += widest + gap;
            widest = 0;
            next = first();
        }
        left = switch (side) {
            case LEFT -> start;
            case TOP -> (screenW - width) / 2;
            case RIGHT, CORNER -> Math.max(0, screenW - start - width);
        };
        top = side == Side.CORNER ? Math.max(0, screenH - next - height) : next;
        highest = Math.min(highest, top);
        next += height + gap;
        widest = Math.max(widest, width);
    }

    public int left() { return left; }

    public int top() { return top; }
}
