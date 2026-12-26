package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** A fita de itens que corre, freia e para no que caiu. O resultado já é conhecido antes de ela andar: é só um jeito de mostrar. */
public final class Reel<T> {
    /** Quantos passam antes do que caiu. */
    public static final int BEFORE = 32;
    /** Quantos ainda se veem depois dele. */
    public static final int AFTER = 5;
    /** Ela para um pouco fora do meio, e depois se ajeita. */
    private static final double NUDGE = 0.34;
    private static final double SETTLE = 0.12;

    private final List<T> all;
    private final double nudge;

    /** @param others o que passa na fita; não pode estar vazio */
    public Reel(T winner, List<T> others, RandomGenerator random) {
        List<T> made = new ArrayList<>();
        T last = winner;
        for (int i = 0; i <= BEFORE + AFTER; i++) {
            T next = i == BEFORE ? winner : others.get(random.nextInt(others.size()));
            // Dois iguais lado a lado parecem um erro; com poucos itens não há como evitar
            for (int again = 0; again < 4 && i != BEFORE && (next.equals(last) || i == BEFORE - 1 && next.equals(winner)); again++) next = others.get(random.nextInt(others.size()));
            made.add(next);
            last = next;
        }
        all = List.copyOf(made);
        nudge = (random.nextDouble() * 2 - 1) * NUDGE;
    }

    public List<T> all() { return all; }

    public T winner() { return all.get(BEFORE); }

    /** O lugar da fita que está no meio da tela. @param part de 0, parada no começo, a 1, parada no que caiu; um pouco depois de 1 ela se ajeita */
    public double at(double part) {
        double left = 1 - Math.clamp(part, 0, 1);
        double end = BEFORE + nudge;
        double at = end * (1 - left * left * left * left);
        double settle = Math.clamp((part - 1) / SETTLE, 0, 1);
        return at - nudge * settle * settle * (3 - 2 * settle);
    }
}
