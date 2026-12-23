package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Figures;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import java.util.EnumMap;
import java.util.Map;

/** A nuvem de partículas do menu. Ela gira devagar e, ao trocar de página, vira a figura da outra. */
final class Cloud {
    private static final int MANY = 2400;
    private static final int FEW = 1100;
    private static final float MORPH = 1.1F;
    private static final double TILT = 0.32;
    private static final double SPEED = 0.22;

    private final int count;
    private final Map<Figures.Kind, float[]> ready = new EnumMap<>(Figures.Kind.class);
    private final float[] now;
    private final float[] from;
    private Figures.Kind kind;
    private float time;
    private double angle = -0.5;

    Cloud(boolean light) {
        count = light ? FEW : MANY;
        now = new float[count * 4];
        from = new float[count * 4];
    }

    void turnInto(Figures.Kind next) {
        if (next == kind) return;
        if (kind == null) { // nasce de uma nuvem um pouco aberta
            float[] p = shape(next);
            for (int i = 0; i < now.length; i++) now[i] = i % 4 == 3 ? 0 : p[i] * 1.5F;
        }
        System.arraycopy(now, 0, from, 0, now.length);
        kind = next;
        time = 0;
    }

    private float[] shape(Figures.Kind k) { return ready.computeIfAbsent(k, x -> Figures.points(x, count)); }

    /** @param size quantos pontos da tela valem uma unidade da figura */
    void draw(Ink ink, float centerX, float centerY, float size, float unit, float seconds) {
        angle += SPEED * seconds;
        if (time < MORPH) {
            time += seconds;
            float[] to = shape(kind);
            for (int i = 0; i < count; i++) {
                float t = Ease.expoOut((time - i % 97 * 0.0024F) / (MORPH - 0.24F));
                for (int k = i * 4; k < i * 4 + 4; k++) now[k] = from[k] + (to[k] - from[k]) * t;
            }
        }
        double s = Math.sin(angle);
        double c = Math.cos(angle);
        double ts = Math.sin(TILT);
        double tc = Math.cos(TILT);
        for (int i = 0; i < now.length; i += 4) {
            double x = now[i] * c + now[i + 2] * s;
            double back = -now[i] * s + now[i + 2] * c;
            double y = now[i + 1] * tc - back * ts;
            double z = now[i + 1] * ts + back * tc;
            double d = 3.2 / (3.2 - z);
            double light = Math.clamp((0.42 + 0.42 * z) * Math.min(1, now[i + 3]) + 0.12, 0.1, 1);
            boolean moon = now[i + 3] > 1.5F;
            float dot = Math.max(1, (z > 0.35 ? 2.4F : z > -0.2 ? 1.8F : 1.3F) * unit);
            ink.dot(centerX + (float) (x * size * d), centerY - (float) (y * size * d), dot,
                    Colors.argb(moon ? light + 0.25 : light, moon ? Colors.MOON : Colors.WHITE));
        }
    }
}
