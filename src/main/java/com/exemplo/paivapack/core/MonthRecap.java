package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.Ledger.Flow;
import com.exemplo.paivapack.core.RunLog.Run;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O que o jogador fez em um mês, com o que o mod já anota.
 *
 * @param days   um por dia do mês, na ordem
 * @param floors os andares feitos, do mais feito para o menos
 * @param drops  os drops raros, o que mais rendeu primeiro
 */
public record MonthRecap(YearMonth month, List<Day> days, List<Floor> floors, List<DropLog.Group> drops) {
    /** Este mês e o anterior inteiros, e nada além disso. */
    public static final int KEPT = 62;

    public record Day(LocalDate date, long minutes, long coins, int runs, long drops) {
        public boolean quiet() { return minutes == 0 && coins == 0 && runs == 0 && drops == 0; }
    }

    /** @param best o tempo da mais rápida no mês, em ms, ou zero se nenhuma tem tempo; @param record se ela é a mais rápida de todas */
    public record Floor(String name, int runs, long best, boolean record) { }

    public static MonthRecap of(YearMonth month, Notebook book, RunLog log, DropLog found, ZoneId zone) {
        long from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
        long to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli();
        List<Run> runs = log.runs().stream().filter(r -> r.when >= from && r.when < to).toList();
        List<DropLog.Drop> drops = found.since(from).stream().filter(d -> d.when < to).toList();
        int[] done = new int[month.lengthOfMonth()];
        long[] worth = new long[month.lengthOfMonth()];
        for (Run r : runs) done[day(r.when, zone)]++;
        for (DropLog.Drop d : drops) worth[day(d.when, zone)] += d.worth;
        List<Day> days = new ArrayList<>();
        for (int i = 0; i < done.length; i++) {
            LocalDate date = month.atDay(i + 1);
            long key = date.toEpochDay();
            days.add(new Day(date, PlayTime.minutes(book, key), Ledger.total(Ledger.sum(book, key, key)).net(), done[i], worth[i]));
        }
        return new MonthRecap(month, days, floors(runs, log), DropLog.groups(drops));
    }

    private static int day(long when, ZoneId zone) { return Instant.ofEpochMilli(when).atZone(zone).getDayOfMonth() - 1; }

    private static List<Floor> floors(List<Run> runs, RunLog log) {
        Map<String, List<Run>> each = new LinkedHashMap<>();
        for (Run r : runs) each.computeIfAbsent(r.floor, k -> new ArrayList<>()).add(r);
        List<Floor> all = new ArrayList<>();
        each.forEach((name, some) -> {
            long best = fastest(some);
            all.add(new Floor(name, some.size(), best, best > 0 && best == fastest(log.runs(name)) && log.runs(name).size() > 1));
        });
        all.sort(Comparator.comparingInt(Floor::runs).reversed());
        return all;
    }

    private static long fastest(List<Run> some) { return some.stream().mapToLong(r -> r.time).filter(t -> t > 0).min().orElse(0); }

    public boolean empty() { return days.stream().allMatch(Day::quiet) && floors.isEmpty() && drops.isEmpty(); }

    public long minutes() { return days.stream().mapToLong(Day::minutes).sum(); }

    /** Em quantos dias o jogador entrou. */
    public int played() { return (int) days.stream().filter(d -> !d.quiet()).count(); }

    public int runs() { return floors.stream().mapToInt(Floor::runs).sum(); }

    public Flow coins(Notebook book) { return Ledger.total(Ledger.sum(book, month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())); }

    public long found() { return drops.stream().mapToLong(DropLog.Group::worth).sum(); }

    /** O dia em que a bolsa mais cresceu; nulo se nenhum terminou com lucro. */
    public Day richest() { return days.stream().filter(d -> d.coins > 0).max(Comparator.comparingLong(Day::coins)).orElse(null); }

    /** "38h", "1h 20m" ou "45m". */
    public static String hours(long minutes) {
        if (minutes < 60) return minutes + "m";
        return minutes >= 600 || minutes % 60 == 0 ? minutes / 60 + "h" : minutes / 60 + "h " + minutes % 60 + "m";
    }
}
