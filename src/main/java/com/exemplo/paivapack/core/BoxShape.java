package com.exemplo.paivapack.core;

/** O que se vê de uma caixa: só as faces viradas para a câmera e as linhas delas. As do fundo só sujam a tela. */
public final class BoxShape {
    /** As doze linhas: os dois cantos (bits x, y, z) e as duas faces que se encontram ali. */
    private static final int[][] EDGES = new int[12][];
    private static final int ALL = 0b111111;

    static {
        int n = 0;
        for (int axis = 0; axis < 3; axis++) for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
            int one = (axis + 1) % 3;
            int two = (axis + 2) % 3;
            int from = a << one | b << two;
            EDGES[n++] = new int[] {from, from | 1 << axis, one * 2 + a, two * 2 + b};
        }
    }

    private BoxShape() { }

    /** Um bit por face visível: x menor, x maior, y menor, y maior, z menor, z maior. De dentro, todas. */
    public static int faces(double x0, double y0, double z0, double x1, double y1, double z1, double cx, double cy, double cz) {
        int seen = (cx < x0 ? 1 : 0) | (cx > x1 ? 2 : 0) | (cy < y0 ? 4 : 0) | (cy > y1 ? 8 : 0) | (cz < z0 ? 16 : 0) | (cz > z1 ? 32 : 0);
        return seen == 0 ? ALL : seen;
    }

    /** As linhas que tocam uma face visível, como {canto, canto}. Em cada canto, os bits 0, 1 e 2 dizem se é o x, y e z maior. */
    public static int[][] edges(int faces) {
        int n = 0;
        for (int[] e : EDGES) if (shows(e, faces)) n++;
        int[][] out = new int[n][];
        n = 0;
        for (int[] e : EDGES) if (shows(e, faces)) out[n++] = e;
        return out;
    }

    private static boolean shows(int[] e, int faces) { return (faces >> e[2] & 1 | faces >> e[3] & 1) != 0; }
}
