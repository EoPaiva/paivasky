package com.exemplo.paivapack.core;

/** Reparte uma imagem quadrada em pedaços, em prateleiras. Deixa um ponto vazio em volta de cada um, para um não vazar no outro. */
public final class Shelf {
    private static final int GAP = 1;

    private final int size;
    private int nextX = GAP;
    private int shelfY = GAP;
    private int shelfHeight;
    private int x;
    private int y;

    public Shelf(int size) { this.size = size; }

    /** @return falso se não há mais lugar */
    public boolean add(int w, int h) {
        if (w + 2 * GAP > size) return false;
        if (nextX + w + GAP > size) {
            nextX = GAP;
            shelfY += shelfHeight + GAP;
            shelfHeight = 0;
        }
        if (shelfY + h + GAP > size) return false;
        x = nextX;
        y = shelfY;
        nextX += w + GAP;
        shelfHeight = Math.max(shelfHeight, h);
        return true;
    }

    /** Verdadeiro quando sobra menos de um décimo: melhor refazer com calma do que deixar uma letra de fora. */
    public boolean crowded() { return shelfY + shelfHeight > size * 0.9; }

    public void clear() {
        nextX = shelfY = GAP;
        shelfHeight = 0;
    }

    public int x() { return x; }

    public int y() { return y; }
}
