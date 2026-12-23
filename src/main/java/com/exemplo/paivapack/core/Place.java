package com.exemplo.paivapack.core;

/** Onde fica um painel. Guarda a fração da sobra da tela, para continuar no canto certo quando a janela muda de tamanho. */
public final class Place {
    public double x;
    public double y;
    public double scale = 1;

    public Place() { }

    public Place(double x, double y, double scale) {
        this.x = x;
        this.y = y;
        this.scale = scale;
    }

    public int left(int screen, int width) { return left(x, screen, width); }

    public int top(int screen, int height) { return left(y, screen, height); }

    public void move(int left, int top, int screenW, int width, int screenH, int height) {
        x = fraction(left, screenW, width);
        y = fraction(top, screenH, height);
    }

    public void zoom(int steps) { scale = Math.clamp(Math.round((scale + steps * 0.1) * 10) / 10.0, 0.5, 2); }

    private static int left(double at, int screen, int size) {
        return (int) Math.round(Math.clamp(at, 0, 1) * Math.max(0, screen - size));
    }

    private static double fraction(int at, int screen, int size) {
        return screen <= size ? 0 : Math.clamp((double) at / (screen - size), 0, 1);
    }
}
