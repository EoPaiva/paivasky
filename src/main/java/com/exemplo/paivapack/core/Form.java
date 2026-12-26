package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Quando o jogador rende mais: em que parte do dia, e a partir de quantas corridas seguidas ele começa a cansar. */
public final class Form {
    /** Corridas do mesmo andar para existir uma média com que comparar. */
    private static final int FLOOR = 4;
    /** Corridas de cada lado para a diferença não ser sorte. */
    private static final int ENOUGH = 8;
    /** A corrida em que uma sessão passa a ser longa. */
    private static final int LONG = 7;
    private static final double NOTICED = 0.05;
    private static final int TIRED = 3;
    private static final double SLOWER = 0.08;

    /** @param part quanto demorou perto da média do próprio andar: 1 é a média @param order qual foi na sessão, a partir de 1 */
    private record One(double part, int deaths, int order, int hour) { }

    private Form() { }

    public static List<String> lines(List<RunLog.Run> runs, ZoneId zone) {
        List<One> all = read(runs, zone);
        List<String> lines = new ArrayList<>();
        String long1 = longSession(all);
        if (long1 != null) lines.add(long1);
        String day = partOfDay(all);
        if (day != null) lines.add(day);
        return lines;
    }

    private static List<One> read(List<RunLog.Run> runs, ZoneId zone) {
        Map<String, double[]> floors = new HashMap<>();
        for (RunLog.Run r : runs) {
            double[] sum = floors.computeIfAbsent(r.floor, k -> new double[2]);
            sum[0] += r.time;
            sum[1]++;
        }
        List<One> all = new ArrayList<>();
        int order = 0;
        RunLog.Run before = null;
        for (RunLog.Run r : runs) {
            order = before != null && r.when - r.time - before.when <= Session.PAUSE ? order + 1 : 1;
            before = r;
            double[] sum = floors.get(r.floor);
            if (sum[1] < FLOOR || sum[0] <= 0) continue;
            all.add(new One(r.time * sum[1] / sum[0], r.deaths, order, Instant.ofEpochMilli(r.when - r.time).atZone(zone).getHour()));
        }
        return all;
    }

    private static List<One> of(List<One> all, Predicate<One> which) { return all.stream().filter(which).toList(); }

    private static double time(List<One> some) { return some.stream().mapToDouble(One::part).average().orElse(1); }

    private static double deaths(List<One> some) { return some.stream().mapToInt(One::deaths).average().orElse(0); }

    private static String longSession(List<One> all) {
        List<One> early = of(all, o -> o.order < LONG);
        List<One> late = of(all, o -> o.order >= LONG);
        if (early.size() < ENOUGH || late.size() < ENOUGH) return null;
        double change = time(late) / time(early) - 1;
        if (Math.abs(change) < NOTICED) return null;
        boolean dies = deaths(late) > deaths(early) * 1.3 + 0.1;
        return t("Da ", "From run ") + LONG + t("ª corrida seguida em diante você fica ", " in a row onwards you get ") + Math.round(Math.abs(change) * 100)
                + (change > 0 ? t("% mais lento", "% slower") : t("% mais rápido", "% faster")) + (dies ? t(" e morre mais", " and die more") : "") + ".";
    }

    private static String partOfDay(List<One> all) {
        int best = -1;
        int worst = -1;
        double[] times = new double[4];
        for (int p = 0; p < 4; p++) {
            int part = p;
            List<One> some = of(all, o -> o.hour / 6 == part);
            if (some.size() < ENOUGH) continue;
            times[p] = time(some);
            if (best < 0 || times[p] < times[best]) best = p;
            if (worst < 0 || times[p] > times[worst]) worst = p;
        }
        if (best == worst || 1 - times[best] / times[worst] < NOTICED) return null;
        return t("Você joga melhor ", "You play best ") + name(best) + ": " + Math.round((1 - times[best] / times[worst]) * 100) + t("% mais rápido que ", "% faster than ") + name(worst) + ".";
    }

    private static String name(int part) {
        return switch (part) {
            case 0 -> t("de madrugada", "late at night");
            case 1 -> t("de manhã", "in the morning");
            case 2 -> t("à tarde", "in the afternoon");
            default -> t("à noite", "in the evening");
        };
    }

    /** O aviso de que esta sessão já está mais lenta do que começou, ou nulo. Só compara o mesmo andar. */
    public static String tired(List<RunLog.Run> runs) {
        List<RunLog.Run> session = Session.last(runs);
        if (session.isEmpty()) return null;
        String floor = session.getLast().floor;
        List<RunLog.Run> same = session.stream().filter(r -> r.floor.equals(floor)).toList();
        if (same.size() < TIRED * 2) return null;
        double first = same.subList(0, TIRED).stream().mapToLong(r -> r.time).average().orElse(0);
        double last = same.subList(same.size() - TIRED, same.size()).stream().mapToLong(r -> r.time).average().orElse(0);
        if (first <= 0 || last / first - 1 < SLOWER) return null;
        return t("Suas ", "Your last ") + TIRED + t(" últimas corridas foram ", " runs were ") + SkyTime.clock(Math.round(last - first))
                + t(" mais lentas que as primeiras desta sessão. Uma pausa costuma ajudar.", " slower than this session's first ones. A break usually helps.");
    }
}
