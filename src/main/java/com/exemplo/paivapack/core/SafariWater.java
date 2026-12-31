package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import java.util.Arrays;

/** Quanto da água aparece em cada bioma do Safari, de 0 (invisível) a 100. Não muda depois de pronta: quem monta o mundo lê de outra thread. */
public final class SafariWater {
    public static final int USUAL = 60;
    private final int[] shown;

    public SafariWater(int forest, int cavern, int icy, int haunted) {
        shown = new int[Biome.values().length];
        put(Biome.FOREST, forest);
        put(Biome.CAVERN, cavern);
        put(Biome.ICY, icy);
        put(Biome.HAUNTED, haunted);
    }

    private void put(Biome biome, int percent) { shown[biome.ordinal()] = Math.round(Math.clamp(percent, 0, 100) * 2.55F); }

    /** A mesma cor, menos opaca; nunca mais do que já era. Fora dos quatro biomas ela fica como está. */
    public int color(int argb, int x, int y, int z) {
        Biome biome = SafariList.at(x + 0.5, y, z + 0.5);
        return biome == null ? argb : Math.min(argb >>> 24, shown[biome.ordinal()]) << 24 | argb & 0xFFFFFF;
    }

    /** Se neste bioma ela fica diferente da do jogo. */
    public boolean changes(Biome biome) { return biome != null && shown[biome.ordinal()] < 255; }

    @Override
    public boolean equals(Object o) { return o instanceof SafariWater w && Arrays.equals(shown, w.shown); }

    @Override
    public int hashCode() { return Arrays.hashCode(shown); }
}
