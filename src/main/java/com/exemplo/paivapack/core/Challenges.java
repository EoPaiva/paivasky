package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Os desafios do dia, um pouco acima do que o próprio jogador costuma fazer. Saem do histórico de antes de hoje, e por isso não mudam durante o dia. */
public final class Challenges {
    public enum Kind { PACE, SECRETS, CLEAN, COINS }

    /** @param floor o andar, ou "" para o de moedas @param goal milissegundos, secrets, corridas ou moedas */
    public record Challenge(Kind kind, String floor, double goal) {
        public String text() {
            return switch (kind) {
                case PACE -> t("Termine a ", "Finish ") + floor + t(" em menos de ", " in under ") + SkyTime.clock((long) goal);
                case SECRETS -> t("Ache ", "Find ") + (int) goal + t(" secrets em uma ", " secrets in one ") + floor;
                case CLEAN -> t("Faça ", "Do ") + (int) goal + " " + floor + t(" seguidas sem morrer", " in a row without dying");
                case COINS -> t("Ganhe ", "Earn ") + Prices.format(goal) + t(" jogando", " by playing");
            };
        }

        /** O melhor de hoje, na mesma medida do alvo; zero se ainda não tentou. */
        public double done(List<RunLog.Run> runs, String me, double earned, long since) {
            if (kind == Kind.COINS) return Math.max(0, earned);
            double best = 0;
            int row = 0;
            for (RunLog.Run r : runs) {
                if (r.when < since || !r.floor.equals(floor)) continue;
                switch (kind) {
                    case PACE -> best = r.time <= 0 ? best : best == 0 ? r.time : Math.min(best, r.time);
                    case SECRETS -> best = Math.max(best, secrets(r, me));
                    default -> {
                        row = died(r, me) ? 0 : row + 1;
                        best = Math.max(best, row);
                    }
                }
            }
            return best;
        }

        public boolean ready(List<RunLog.Run> runs, String me, double earned, long since) {
            double done = done(runs, me, earned, since);
            return kind == Kind.PACE ? done > 0 && done < goal : done >= goal;
        }
    }

    private static final int ENOUGH = 5;
    private static final int LATELY = 20;
    private static final long MONTH = 30 * 86_400_000L;
    private static final long STEP = 5000;
    private static final int ROW = 3;
    private static final int WEEK = 7;
    /** Quem morre menos do que isto por corrida já não precisa do desafio. */
    private static final double DIES = 0.15;
    private static final double LEAST = 1_000_000;
    private static final String LAST = "desafio.ultimo";
    private static final String STREAK = "desafio.seguidos";
    private static final String RECORD = "desafio.recorde";

    private Challenges() { }

    /** @param usual quanto o jogador ganha por dia @param since o começo do dia */
    public static List<Challenge> today(List<RunLog.Run> runs, String me, double usual, long since) {
        List<Challenge> all = new ArrayList<>();
        Map<String, List<RunLog.Run>> floors = new HashMap<>();
        for (RunLog.Run r : runs) {
            if (r.when < since && since - r.when <= MONTH && !r.floor.startsWith("K") && r.time > 0) floors.computeIfAbsent(r.floor, k -> new ArrayList<>()).add(r);
        }
        var most = floors.entrySet().stream().max(Comparator.comparingInt((Map.Entry<String, List<RunLog.Run>> e) -> e.getValue().size()).thenComparing(Map.Entry::getKey)).orElse(null);
        if (most != null && most.getValue().size() >= ENOUGH) {
            String floor = most.getKey();
            List<RunLog.Run> last = most.getValue().subList(Math.max(0, most.getValue().size() - LATELY), most.getValue().size());
            long[] times = last.stream().mapToLong(r -> r.time).sorted().toArray();
            all.add(new Challenge(Kind.PACE, floor, Math.floor(times[times.length / 2] * 0.97 / STEP) * STEP));
            double found = last.stream().mapToInt(r -> secrets(r, me)).filter(n -> n >= 0).average().orElse(-1);
            if (found > 0) all.add(new Challenge(Kind.SECRETS, floor, Math.ceil(found) + 2));
            if (last.stream().filter(r -> died(r, me)).count() >= DIES * last.size()) all.add(new Challenge(Kind.CLEAN, floor, ROW));
        }
        if (usual >= LEAST) all.add(new Challenge(Kind.COINS, "", Math.round(usual * 1.2 / 100_000) * 100_000.0));
        return all;
    }

    /** Quanto entra na bolsa jogando em um dia comum: a média dos dias jogados na semana antes de hoje. */
    public static double usual(Notebook book, long today) {
        double sum = 0;
        int days = 0;
        for (long day = today - WEEK; day < today; day++) {
            double in = earned(book, day);
            if (in <= 0) continue;
            sum += in;
            days++;
        }
        return days == 0 ? 0 : sum / days;
    }

    public static double earned(Notebook book, long day) {
        Ledger.Flow play = Ledger.sum(book, day, day).get(Ledger.Kind.PLAY);
        return play == null ? 0 : play.in();
    }

    private static int secrets(RunLog.Run r, String me) {
        TeamRun.Part mine = r.of(me);
        return mine == null ? -1 : mine.secrets;
    }

    private static boolean died(RunLog.Run r, String me) { return r.falls.stream().anyMatch(f -> f.who().equals(me)); }

    /** Um desafio foi feito hoje. @return há quantos dias seguidos o jogador faz pelo menos um */
    public static long finished(Notebook book, long day) {
        if (book.get(LAST) != day || !book.has(LAST)) {
            book.set(STREAK, streak(book, day) + 1);
            book.set(LAST, day);
            book.best(RECORD, book.get(STREAK));
        }
        return book.get(STREAK);
    }

    /** Ontem ainda conta: hoje dá tempo de fazer. */
    public static long streak(Notebook book, long day) { return book.has(LAST) && day - book.get(LAST) <= 1 ? book.get(STREAK) : 0; }

    public static long record(Notebook book) { return book.get(RECORD); }
}
