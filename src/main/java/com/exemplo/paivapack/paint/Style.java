package com.exemplo.paivapack.paint;

/** Os textos do pacote. Tamanho e espaço são para uma tela de 1080 pontos de altura. */
public enum Style {
    GIANT(Type.Family.LIGHT, 132, -5.6F), TITLE(Type.Family.LIGHT, 64, -2.4F), ALERT(Type.Family.LIGHT, 50, -1.6F), TITLE_SMALL(Type.Family.LIGHT, 42, -1.4F),
    HERO(Type.Family.LIGHT, 38, -1.1F), MARK(Type.Family.LIGHT, 27, -0.8F),
    /** O nome no alto da janela, um número em destaque e os dois na tela pequena. */
    HEADLINE(Type.Family.BOLD, 26, -0.3F), HEADLINE_SMALL(Type.Family.BOLD, 24, -0.2F), FIGURE(Type.Family.BOLD, 34, -0.5F), FIGURE_SMALL(Type.Family.BOLD, 29, -0.3F),
    ROW(Type.Family.REGULAR, 18, 0), BODY(Type.Family.REGULAR, 15, 0), DETAIL(Type.Family.REGULAR, 14, 0),
    VALUE(Type.Family.MEDIUM, 15, 0), LABEL(Type.Family.MEDIUM, 13, 0), HEAD(Type.Family.BOLD, 13, 0), /** O número principal de um painel. */ SUM(Type.Family.BOLD, 23, -0.3F), NAV(Type.Family.MEDIUM, 12, 2);

    /** Menor que isto ninguém lê. */
    private static final int LEAST = 11;

    private final Type.Family family;
    private final int size;
    private final float track;
    private Type last;
    private float lastScale;
    private int lastGeneration = -1;

    Style(Type.Family family, int size, float track) {
        this.family = family;
        this.size = size;
        this.track = track;
    }

    public Type at(float scale) {
        if (scale != lastScale || lastGeneration != Atlas.generation()) {
            last = Type.get(family, Math.max(LEAST, Math.round(size * scale)), track * scale);
            lastScale = scale;
            lastGeneration = Atlas.generation();
        }
        return last;
    }
}
