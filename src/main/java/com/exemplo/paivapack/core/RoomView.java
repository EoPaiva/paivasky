package com.exemplo.paivapack.core;

import java.util.Collection;

/** De que lado e de que distância se olha para uma sala. Sem perspectiva: os tamanhos podem ser comparados. */
public final class RoomView {
    private static final double LOWEST = 0.15;
    private static final double HIGHEST = Math.PI / 2;
    private static final double NEAREST = 6;
    private double turn = 0.7;
    private double tilt = 0.75;
    private double zoom = 1;
    private double middleX;
    private double middleY;
    private double middleZ;
    /** De cada ponto, a distância do meio para o lado e para cima. */
    private double[][] reach = {{1, 1}};
    /** Até onde os pontos vão na tela, qualquer que seja o giro: nada sai do quadro e o tamanho não muda. */
    private double wide = 1;
    private double tall = 1;
    private double size = 1;
    private double left;
    private double top;

    /** @param points tudo o que tem que caber */
    public void look(Collection<double[]> points) {
        double[] low = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] high = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] p : points) for (int i = 0; i < 3; i++) {
            low[i] = Math.min(low[i], p[i]);
            high[i] = Math.max(high[i], p[i]);
        }
        zoom = 1;
        if (points.isEmpty()) return;
        middleX = (low[0] + high[0]) / 2;
        middleY = (low[1] + high[1]) / 2;
        middleZ = (low[2] + high[2]) / 2;
        reach = points.stream().map(p -> new double[] {Math.hypot(p[0] - middleX, p[2] - middleZ), Math.abs(p[1] - middleY)}).toArray(double[][]::new);
        measure();
    }

    private void measure() {
        wide = 4;
        tall = 2;
        for (double[] r : reach) {
            wide = Math.max(wide, r[0]);
            tall = Math.max(tall, r[0] * Math.sin(tilt) + r[1] * Math.cos(tilt));
        }
    }

    /** O pedaço da tela onde a sala é desenhada. */
    public void frame(double x, double y, double width, double height) {
        left = x + width / 2;
        top = y + height / 2;
        size = zoom * Math.min(width / 2 / wide, height / 2 / tall);
    }

    public void turn(double by, double up) {
        turn = (turn + by) % (Math.PI * 2);
        double next = Math.clamp(tilt + up, LOWEST, HIGHEST);
        if (next == tilt) return;
        tilt = next;
        measure();
    }

    public void zoom(double by) { zoom = Math.clamp(zoom * by, 1, NEAREST); }

    public double size() { return size; }

    public float x(double x, double z) { return (float) (left + ((x - middleX) * Math.cos(turn) - (z - middleZ) * Math.sin(turn)) * size); }

    public float y(double x, double y, double z) {
        double deep = (x - middleX) * Math.sin(turn) + (z - middleZ) * Math.cos(turn);
        return (float) (top + (deep * Math.sin(tilt) - (y - middleY) * Math.cos(tilt)) * size);
    }
}
