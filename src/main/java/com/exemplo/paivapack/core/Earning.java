package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Quanto uma coisa que o jogador faz rende, pelo histórico dele.
 *
 * @param what  o andar, como "M7", ou o nome da atividade
 * @param each  o lucro de cada vez
 * @param cycle de quanto em quanto tempo ele faz uma, já com a espera
 * @param whole se só vale fazer inteira: uma dungeon pela metade não rende nada
 */
public record Earning(String what, double each, long cycle, boolean whole) {
    /** Com menos corridas com baú aberto do que isto, a média ainda engana. */
    public static final int ENOUGH = 3;
    private static final double HOUR = 3_600_000;
    private static final long MINUTE = 60_000;
    /** Mais horas do que isto não dizem mais nada. */
    private static final double FAR = 10_000;

    /** O que cabe em um tempo. @param times quantas vezes, ou zero se não é de contar */
    public record Fit(Earning of, int times, double coins) { }

    public double hourly() { return each * HOUR / cycle; }

    /** Cada andar que o jogador faz e que dá lucro, do mais feito para o menos. */
    public static List<Earning> of(RunLog log, Notebook book) {
        List<Earning> all = new ArrayList<>();
        for (String floor : log.floors()) {
            long cycle = log.cycle(floor);
            double each = FloorMoney.each(book, floor);
            if (FloorMoney.runs(book, floor) >= ENOUGH && cycle >= MINUTE && each > 0) all.add(new Earning(floor, each, cycle, true));
        }
        return all;
    }

    /** O que mais rende neste tempo vem primeiro; o que não cabe fica de fora. */
    public static List<Fit> fit(List<Earning> all, long time) {
        List<Fit> fits = new ArrayList<>();
        for (Earning e : all) {
            long times = time / e.cycle;
            if (!e.whole) fits.add(new Fit(e, 0, e.hourly() * time / HOUR));
            else if (times > 0) fits.add(new Fit(e, (int) times, e.each * times));
        }
        fits.sort(Comparator.comparingDouble(Fit::coins).reversed());
        return fits;
    }

    /** "41 h de M7", ou vazio se dá menos de uma hora ou tempo demais para fazer sentido. */
    public String hours(double coins) {
        double hours = coins / hourly();
        if (!(hours >= 1) || hours > FAR) return "";
        String text = hours < 10 ? String.format(java.util.Locale.ROOT, "%.1f", hours).replace(".0", "").replace('.', t(",", ".").charAt(0)) : "" + Math.round(hours);
        return text + t(" h de ", " h of ") + what;
    }
}
