package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/** Afasta os nomes que se cobririam na tela: quem pede primeiro fica no lugar, e os outros sobem. */
public final class Spread {
    private static final int MOST = 5;
    private final List<float[]> taken = new ArrayList<>();

    public void clear() { taken.clear(); }

    /** @return o alto em que o nome cabe, ou NaN se não há lugar perto */
    public float place(float x, float y, float w, float h) {
        float at = y;
        for (int i = 0; i <= MOST; i++) {
            float[] in = over(x, at, w, h);
            if (in == null) {
                taken.add(new float[] {x, at, w, h});
                return at;
            }
            at = in[1] - h - 1;
        }
        return Float.NaN;
    }

    private float[] over(float x, float y, float w, float h) {
        for (float[] t : taken) if (x < t[0] + t[2] && t[0] < x + w && y < t[1] + t[3] && t[1] < y + h) return t;
        return null;
    }
}
