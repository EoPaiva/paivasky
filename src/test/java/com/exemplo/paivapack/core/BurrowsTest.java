package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Burrows.Kind;
import com.exemplo.paivapack.core.Burrows.Point;
import com.exemplo.paivapack.core.Burrows.Spot;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BurrowsTest {
    /** A curva que o servidor desenha: o segundo ponto de controle sai na direção do olhar. */
    private static void throwSpade(Burrows b, Point from, double pitch, double yaw, Point to, int sent, int total) {
        double w = Math.sqrt(25 - 24 * Math.sin(pitch));
        double flat = Math.cos(pitch);
        double down = Math.sin(pitch) - 0.75;
        double size = Math.hypot(flat, down);
        double[] p0 = from.axes();
        double[] p1 = {from.x() + w * flat / size * Math.cos(yaw), from.y() - w * down / size, from.z() + w * flat / size * Math.sin(yaw)};
        double[] p2 = {to.x(), to.y() + 20, to.z()};
        double[] p3 = to.axes();
        for (int i = 0; i < sent; i++) {
            double t = (double) i / total;
            double u = 1 - t;
            double[] at = new double[3];
            for (int a = 0; a < 3; a++) at[a] = u * u * u * p0[a] + 3 * u * u * t * p1[a] + 3 * u * t * t * p2[a] + t * t * t * p3[a];
            b.spark(Point.of(at));
        }
    }

    @Test void theSpadeCurveEndsAtTheBurrow() {
        for (double pitch : new double[] {-0.6, 0, 0.4, 1.1}) {
            Burrows b = new Burrows();
            b.spade();
            throwSpade(b, new Point(10.5, 72.6, -40.5), pitch, 2.1, new Point(-60.5, 81.5 + 0.5, 90.5), 12, 90);
            assertEquals(new Spot(-61, 81, 90), b.guess(), "olhar " + pitch);
        }
    }

    @Test void aSecondThrowStartsOver() {
        Burrows b = new Burrows();
        throwSpade(b, new Point(0, 70, 0), 0, 0, new Point(50.5, 71, 0.5), 8, 60);
        b.spade();
        throwSpade(b, new Point(30, 70, 30), 0, 1, new Point(-20.5, 66, 80.5), 8, 60);
        assertEquals(new Spot(-21, 65, 80), b.guess());
    }

    @Test void theArrowPointsToABlock() {
        Point base = new Point(0.5, 72, 0.5); // a base fica 1,5 acima do centro do bloco cavado
        Spot target = new Spot(43, 76, -88);
        Point way = new Point(target.x() + 0.5 - 0.5, target.y() + 0.5 - 70.5, target.z() + 0.5 - 0.5);
        double size = way.length();
        Point d = new Point(way.x() / size, way.y() / size, way.z() / size);
        Burrows b = new Burrows();
        for (int i = 0; i < 20; i++) b.arrow(new Point(base.x() + d.x() * i * 0.1, base.y() + d.y() * i * 0.1, base.z() + d.z() * i * 0.1), 0, 117, s -> true);
        assertNull(b.guess());
        Point tip = new Point(base.x() + d.x() * 1.8, base.y() + d.y() * 1.8, base.z() + d.z() * 1.8);
        b.arrow(new Point(tip.x() + 0.1, tip.y(), tip.z() + 0.05), 0, 117, s -> true);
        assertEquals(target, b.guess());
    }

    @Test void aBurrowNeedsBothParticles() {
        Burrows b = new Burrows();
        Spot at = new Spot(1, 70, 1);
        b.trace(at, Kind.MOB, 0);
        assertTrue(b.seen().isEmpty());
        b.trace(at, null, 10);
        assertEquals(Map.of(at, Kind.MOB), b.seen());
        b.forget(9000, s -> false);
        assertEquals(1, b.seen().size());
        b.forget(9000, s -> true);
        assertTrue(b.seen().isEmpty());
    }
}
