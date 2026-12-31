package com.exemplo.paivapack.core;

/**
 * Onde fica um painel. Solto, guarda a fração da sobra da tela, para continuar no canto certo quando a janela muda de tamanho,
 * e quando ele cresce ou encolhe a borda mais próxima da tela fica parada.
 * Preso a um lado, guarda a distância até ele. Uma tela pequena só encosta o painel na borda: o que está guardado não muda.
 */
public final class Place {
    public static final int FREE = 0;
    public static final int START = 1;
    public static final int MIDDLE = 2;
    public static final int END = 3;
    /** Até onde um painel solto ainda está no meio da tela, e cresce para os dois lados. */
    private static final double CENTER = 0.02;

    public double x;
    public double y;
    /** Só para ler arquivos antigos: o tamanho agora fica em {@link PanelLook}. */
    public double scale = 1;
    /** A que lado está preso: solto, esquerda, meio ou direita; e topo, meio ou base. */
    public int across;
    public int down;
    /** A distância até o lado, para dentro, na medida que cresce com a tela. */
    public double farX;
    public double farY;
    /** O tamanho que tinha quando foi posto, na medida que cresce com a tela; zero nos arquivos antigos. */
    public double wide;
    public double high;

    public Place() { }

    public Place(double x, double y, double scale) {
        this.x = x;
        this.y = y;
        this.scale = scale;
    }

    public Place fix() {
        x = PanelLook.within(x, 0, 1);
        y = PanelLook.within(y, 0, 1);
        if (across < FREE || across > END) across = FREE;
        if (down < FREE || down > END) down = FREE;
        if (!Double.isFinite(farX)) farX = 0;
        if (!Double.isFinite(farY)) farY = 0;
        if (!(wide > 0 && wide < 1e6)) wide = 0;
        if (!(high > 0 && high < 1e6)) high = 0;
        if (!(scale >= 0.5 && scale <= 2)) scale = 1; // um infinito aqui impediria de guardar o arquivo
        return this;
    }

    /** @param unit quantos pontos vale uma unidade nesta tela */
    public int left(int screen, int width, double unit) { return at(across, x, farX, wide, screen, width, unit); }

    public int top(int screen, int height, double unit) { return at(down, y, farY, high, screen, height, unit); }

    public void move(int left, int top, int screenW, int width, int screenH, int height, double unit) {
        x = fraction(left, screenW, width);
        y = fraction(top, screenH, height);
        wide = width / unit;
        high = height / unit;
        farX = across == FREE ? 0 : far(across, left, screenW, width) / unit;
        farY = down == FREE ? 0 : far(down, top, screenH, height) / unit;
    }

    /** A distância em pontos até o lado em que está preso; solto, até a esquerda ou o topo. */
    public static int far(int side, int at, int screen, int size) { return side == END ? screen - size - at : side == MIDDLE ? at - (screen - size) / 2 : at; }

    /** O contrário de {@link #far}. */
    public static int near(int side, int far, int screen, int size) { return side == END ? screen - size - far : side == MIDDLE ? (screen - size) / 2 + far : far; }

    /** @param was o tamanho de quando foi posto, ou zero */
    private static int at(int side, double part, double far, double was, int screen, int size, double unit) {
        int free = Math.max(0, screen - size);
        if (side == FREE) {
            part = Math.clamp(part, 0, 1);
            int before = was > 0 && Math.abs(part - 0.5) > CENTER ? Math.max(0, screen - (int) Math.round(was * unit)) : free;
            int start = (int) Math.round(part * before);
            return Math.clamp(part > 0.5 ? free - (before - start) : start, 0, free);
        }
        return Math.clamp(near(side, (int) Math.round(far * unit), screen, size), 0, free);
    }

    private static double fraction(int at, int screen, int size) { return screen <= size ? 0 : Math.clamp((double) at / (screen - size), 0, 1); }
}
