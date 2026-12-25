package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Uma pessoa feita de pontos, de 1,8 bloco de altura, com os pés no zero. */
public final class Figure {
    /** @param pivot a altura do ombro ou do quadril, em volta da qual o membro balança; zero no que não balança. @param way o lado do passo */
    private record Dot(double x, double y, double z, double pivot, int way) { }

    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    private static final List<Dot> DOTS = new ArrayList<>();

    static {
        // meio, tamanho e quantos pontos de cada parte
        part(0, 1.58, 0.17, 0.21, 0.17, 16, 0, 0);
        part(0, 1.04, 0.21, 0.34, 0.12, 24, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            part(side * 0.3, 1.03, 0.06, 0.32, 0.06, 9, 1.33, side);
            part(side * 0.11, 0.37, 0.08, 0.37, 0.08, 11, 0.74, -side);
        }
    }

    private Figure() { }

    /** Pontos espalhados por igual na casca de uma bola esticada. */
    private static void part(double x, double y, double wide, double tall, double deep, int count, double pivot, int way) {
        for (int i = 0; i < count; i++) {
            double up = 1 - 2 * (i + 0.5) / count;
            double ring = Math.sqrt(1 - up * up);
            DOTS.add(new Dot(x + wide * ring * Math.cos(GOLDEN * i), y + tall * up, deep * ring * Math.sin(GOLDEN * i), pivot, way));
        }
    }

    public static int size() { return DOTS.size(); }

    /**
     * Onde fica um dos pontos, a partir dos pés.
     *
     * @param turn  para onde ele olha, em radianos: zero é para o Z positivo
     * @param swing quanto o passo abre, em radianos
     */
    public static double[] dot(int i, double turn, double swing) {
        Dot d = DOTS.get(i);
        double y = d.y;
        double z = d.z;
        if (d.pivot > 0) {
            double by = swing * d.way;
            double down = d.y - d.pivot;
            y = d.pivot + down * Math.cos(by) + z * Math.sin(by);
            z = z * Math.cos(by) - down * Math.sin(by);
        }
        return new double[] {d.x * Math.cos(turn) + z * Math.sin(turn), y, z * Math.cos(turn) - d.x * Math.sin(turn)};
    }
}
