package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Onde fica cada página do Ender Chest e cada mochila quando todas aparecem juntas. Medidas em pontos da interface do jogo. */
public final class StorageGrid {
    public static final int SLOT = 18;
    public static final int COLUMNS = 9;
    /** Largura de uma página. */
    public static final int WIDE = COLUMNS * SLOT;
    /** A linha do nome, em cima dos espaços. */
    public static final int HEAD = 13;
    public static final int GAP = 14;
    public static final int BELOW = 9;
    private static final int MOST = 4;

    /** @param rows linhas de espaços @param x a partir da esquerda do quadro @param y a partir do alto, sem contar a rolagem */
    public record Place(String page, int rows, int x, int y) {
        public int tall() { return HEAD + rows * SLOT; }
    }

    public final List<Place> places;
    public final int columns;
    public final int width;
    public final int height;

    private StorageGrid(List<Place> places, int columns, int height) {
        this.places = List.copyOf(places);
        this.columns = columns;
        this.width = wide(columns);
        this.height = height;
    }

    /** @param room a largura livre na tela */
    public static StorageGrid of(List<String> pages, List<Integer> rows, int room) {
        int columns = Math.clamp(Math.min((room + GAP) / (WIDE + GAP), pages.size()), 1, MOST);
        List<Place> places = new ArrayList<>();
        int y = 0;
        int tallest = 0;
        for (int i = 0; i < pages.size(); i++) {
            int column = i % columns;
            if (column == 0 && i > 0) {
                y += tallest + BELOW;
                tallest = 0;
            }
            Place p = new Place(pages.get(i), Math.max(1, rows.get(i)), column * (WIDE + GAP), y);
            places.add(p);
            tallest = Math.max(tallest, p.tall());
        }
        return new StorageGrid(places, columns, y + tallest);
    }

    /**
     * A maior escala da interface em que as páginas do Ender Chest cabem sem rolar; sem nenhuma, vale para as mochilas.
     * @param wide a janela em pontos da tela @param normal a escala do jogador, que nunca aumenta @param rest o que não é das páginas na altura
     */
    public static int scale(List<String> pages, List<Integer> rows, int wide, int tall, int normal, int edge, int rest) {
        int least = Math.min(normal, Math.max(2, Math.round(tall / 540F)));
        boolean ender = pages.stream().anyMatch(p -> p.startsWith("Ender"));
        for (int scale = normal; scale > least; scale--) {
            StorageGrid grid = of(pages, rows, wide / scale - 2 * edge);
            int end = grid.places.stream().filter(p -> !ender || p.page.startsWith("Ender")).mapToInt(p -> p.y + p.tall()).max().orElse(0);
            if (grid.columns * (WIDE + GAP) - GAP <= wide / scale && end <= tall / scale - rest) return scale;
        }
        return least;
    }

    private static int wide(int columns) { return columns * (WIDE + GAP) - GAP; }

    public Place find(String page) { return places.stream().filter(p -> p.page.equals(page)).findFirst().orElse(null); }

    /** A rolagem que cabe: nunca passa do começo nem do fim. */
    public double clamp(double scroll, int view) { return Math.clamp(scroll, 0, Math.max(0, height - view)); }

    /** O menor movimento que deixa a página inteira à vista. Se ela é maior que a janela, vale o alto dela. */
    public double showing(String page, double scroll, int view) {
        Place p = find(page);
        if (p == null) return clamp(scroll, view);
        if (p.y < scroll || p.tall() > view) return clamp(p.y, view);
        return clamp(Math.max(scroll, p.y + p.tall() - view), view);
    }

    /** Se a faixa de altura inteira está dentro da janela. O que não cabe inteiro não aparece, para nada ficar por cima do inventário. */
    public static boolean inside(double y, int tall, int view) { return y >= -0.5 && y + tall <= view + 0.5; }

    /** A página embaixo deste ponto, ou nulo. @param y já com a rolagem somada */
    public Place at(double x, double y) {
        for (Place p : places) if (x >= p.x && x < p.x + WIDE && y >= p.y && y < p.y + p.tall()) return p;
        return null;
    }

    /** O espaço embaixo deste ponto dentro da página, ou -1. */
    public static int slot(Place p, double x, double y) {
        double dy = y - p.y - HEAD;
        if (dy < 0 || x < p.x || x >= p.x + WIDE || dy >= p.rows * SLOT) return -1;
        return (int) (dy / SLOT) * COLUMNS + (int) ((x - p.x) / SLOT);
    }
}
