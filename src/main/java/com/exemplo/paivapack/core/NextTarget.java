package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Os nove alvos do quarto aparelho: o próximo é sorteado, então vale mirar entre dois que faltam, perto do que acabou de sair. */
public final class NextTarget {
    private static final int SIDE = 3;

    private NextTarget() { }

    /** @param now o alvo aceso, de 0 a 8, linha por linha @return um ou dois alvos vizinhos, ou nada quando este é o último */
    public static List<Integer> after(int now, Set<Integer> done) {
        List<List<Integer>> pairs = new ArrayList<>();
        List<List<Integer>> alone = new ArrayList<>();
        for (int i = 0; i < SIDE * SIDE; i++) {
            if (!left(i, now, done)) continue;
            alone.add(List.of(i));
            if (i % SIDE < SIDE - 1 && left(i + 1, now, done)) pairs.add(List.of(i, i + 1));
        }
        List<Integer> best = List.of();
        for (List<Integer> one : pairs.isEmpty() ? alone : pairs) if (best.isEmpty() || far(one, now) < far(best, now)) best = one;
        return best;
    }

    private static boolean left(int i, int now, Set<Integer> done) { return i != now && !done.contains(i); }

    private static double far(List<Integer> aim, int now) {
        double column = aim.stream().mapToInt(i -> i % SIDE).average().orElse(0);
        return Math.hypot(column - now % SIDE, aim.getFirst() / SIDE - now / SIDE);
    }
}
