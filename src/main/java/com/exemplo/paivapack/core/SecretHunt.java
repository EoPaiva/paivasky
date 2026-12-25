package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Onde buscar os secrets que faltam para a pontuação, gastando o mínimo de tempo. */
public final class SecretHunt {
    /**
     * Uma sala limpa com secrets para trás.
     *
     * @param left  quantos faltam nela, no máximo
     * @param doors quantas portas há até lá
     */
    public record Place(String name, int left, int doors) {
        /** Segundos por secret, contando a caminhada. */
        private double cost() { return EACH + WALK * doors / left; }
    }

    private static final double EACH = 6;
    private static final double WALK = 4;
    private static final int MOST = 3;

    private SecretHunt() { }

    /** As salas que valem a pena, da melhor para a pior, só até completar {@code need}. */
    public static List<Place> pick(List<Place> all, int need) {
        List<Place> good = new ArrayList<>();
        int have = 0;
        for (Place p : all.stream().filter(p -> p.left > 0 && p.doors >= 0).sorted(Comparator.comparingDouble(p -> p.cost())).toList()) {
            if (have >= need || good.size() == MOST) break;
            good.add(p);
            have += p.left;
        }
        return good;
    }

    public static String text(List<Place> places) { return places.stream().map(p -> p.name + " " + p.left).collect(Collectors.joining(", ")); }
}
