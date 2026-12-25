package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.Map;

/** As cores do mod que o jogador pode trocar. Quem desenha usa sempre a cor normal, e a troca acontece na hora de pintar. */
public enum Tint {
    TEXT(0xFFFFFF), GOOD(0x9BE8BF), BAD(0xFF8A8A), ACCENT(0xC9B8FF), RARE(0xF5B3EC), SOFT(0x9A9A9A);

    public final int normal;

    Tint(int normal) { this.normal = normal; }

    public String label() {
        return switch (this) {
            case TEXT -> t("Letras e linhas", "Text and lines");
            case GOOD -> t("Bom ou pronto", "Good or ready");
            case BAD -> t("Ruim ou perigo", "Bad or danger");
            case ACCENT -> t("Destaque", "Accent");
            case RARE -> t("Raro", "Rare");
            case SOFT -> t("Texto de apoio", "Secondary text");
        };
    }

    /** @param mine as trocadas; a força, nos oito bits de cima, continua a mesma */
    public static int apply(Map<Tint, Integer> mine, int argb) {
        int rgb = argb & 0xFFFFFF;
        for (Map.Entry<Tint, Integer> e : mine.entrySet()) if (e.getKey().normal == rgb) return argb & 0xFF000000 | e.getValue();
        return argb;
    }
}
