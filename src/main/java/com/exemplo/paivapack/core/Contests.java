package com.exemplo.paivapack.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O concurso do Jacob: o seu ritmo, onde ele termina, o corte de cada faixa e a Farming Fortune que falta. */
public final class Contests {
    /** Da mais fácil à mais difícil. */
    public static final List<String> BRACKETS = List.of("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND");
    /** Quantos cortes entram na referência, e com quantos ela já vale. */
    static final int LAST = 20;
    static final int ENOUGH = 5;
    private static final String NAMES = "BRONZE|SILVER|GOLD|PLATINUM|DIAMOND";
    private static final Pattern CROP = Pattern.compile("[^\\p{L}\\d]*([A-Z][A-Za-z ]+?) ((?:\\d+[hms] ?)+)");
    private static final Pattern SCORE = Pattern.compile("(?:(" + NAMES + ")\\b)?.*?(\\d{1,3}(?:,\\d{3})+|\\d+)(?!.*\\d).*");
    private static final Pattern TOP = Pattern.compile(".*Top ([\\d.]+)%.*");
    private static final Pattern NEXT = Pattern.compile("[^\\p{L}\\d]*([A-Z][A-Za-z ]+?)(?: .\\s*Top.*)?");
    private static final Pattern DATE = Pattern.compile("(.+) (\\d+)(?:st|nd|rd|th), Year (\\d+)");
    private static final Pattern TITLE = Pattern.compile("(.+) Contest");
    private static final Pattern MINE = Pattern.compile("Your score: ([\\d,]+).*");
    private static final Pattern CUT = Pattern.compile("(" + NAMES + ") \\(Top \\d{1,2}%\\): ([\\d,]+)");
    private static final Pattern PLACED = Pattern.compile("You placed in the (" + NAMES + ") bracket!?");

    /**
     * O concurso de agora.
     *
     * @param left    quanto falta, em ms
     * @param score   os pontos, ou -1 enquanto o placar não mostra
     * @param bracket a faixa que o placar mostra, ou vazio
     * @param top     em que porcentagem o Tab diz que você está, ou NaN
     */
    public record Live(String crop, long left, long score, String bracket, double top) { }

    /** Um concurso que acabou, como o menu do Jacob mostra. */
    public static final class Result {
        /** A data no calendário do SkyBlock: a mesma data é o mesmo concurso. */
        public String date = "";
        public String crop = "";
        public long score;
        public String bracket = "";
        public Map<String, Long> cuts = new LinkedHashMap<>();
        /** Com o Finnegan, cabe mais gente em cada faixa, e o corte não se compara com os outros. */
        public boolean wide;
        public long seen;
    }

    /** @param value o corte do meio  @param low e @param high entre que valores ficou a metade deles */
    public record Cut(long value, long low, long high, int samples) {
        public boolean enough() { return samples >= ENOUGH; }
    }

    /** @param projected onde o ritmo de agora termina  @param needed quantos por minuto a meta exige  @param missing quantos pontos faltam no ritmo de agora */
    public record Forecast(double projected, double needed, double missing) { }

    private Contests() { }

    // ---- ler

    /** @return nulo fora de um concurso */
    public static Live live(List<String> board, List<String> tab) {
        for (int i = 0; i + 1 < board.size(); i++) {
            if (!board.get(i).strip().startsWith("Jacob's Contest")) continue;
            Matcher crop = CROP.matcher(board.get(i + 1).strip());
            if (!crop.matches()) return null;
            long score = -1;
            String bracket = "";
            Matcher m = i + 2 < board.size() ? SCORE.matcher(board.get(i + 2).strip()) : null;
            if (m != null && (board.get(i + 2).contains("Collected") || BRACKETS.stream().anyMatch(board.get(i + 2)::contains)) && m.matches()) {
                score = Digits.large(m.group(2));
                bracket = m.group(1) == null ? "" : m.group(1);
            }
            double top = Double.NaN;
            for (String line : tab) {
                Matcher t = TOP.matcher(line);
                if (line.contains(crop.group(1)) && t.matches()) top = Digits.real(t.group(1));
            }
            return new Live(crop.group(1), Compost.time(crop.group(2)), score, bracket, top);
        }
        return null;
    }

    /** As culturas que o Tab anuncia. */
    public static List<String> crops(List<String> tab) {
        List<String> all = new ArrayList<>();
        for (String line : tab) {
            Matcher m = NEXT.matcher(line.strip());
            if (!line.contains(":") && m.matches() && all.size() < 3) all.add(m.group(1));
        }
        return all;
    }

    /** Um concurso do menu "Your Contests"; nulo se o item não é um. */
    public static Result result(String name, List<String> lore, long now) {
        if (!DATE.matcher(name.strip()).matches()) return null;
        Result r = new Result();
        r.date = name.strip();
        r.seen = now;
        for (String line : lore) {
            String text = line.strip();
            Matcher title = TITLE.matcher(text);
            Matcher mine = MINE.matcher(text);
            Matcher cut = CUT.matcher(text);
            Matcher placed = PLACED.matcher(text);
            if (r.crop.isEmpty() && title.matches()) r.crop = title.group(1).replaceAll("^[^\\p{L}]+", "");
            else if (mine.matches()) r.score = Digits.large(mine.group(1));
            else if (cut.matches()) r.cuts.put(cut.group(1), Digits.large(cut.group(2)));
            else if (placed.matches()) r.bracket = placed.group(1);
            else if (text.contains("boosted by Finnegan")) r.wide = true;
        }
        return r.crop.isEmpty() || r.score == 0 && r.cuts.isEmpty() ? null : r;
    }

    /** Guarda ou corrige: o mesmo concurso nunca entra duas vezes. @return se algo mudou */
    public static boolean keep(List<Result> book, Result r) {
        for (int i = 0; i < book.size(); i++) {
            Result old = book.get(i);
            if (!old.date.equals(r.date) || !old.crop.equals(r.crop)) continue;
            if (old.score == r.score && old.cuts.equals(r.cuts) && old.bracket.equals(r.bracket)) return false;
            r.seen = old.seen;
            book.set(i, r);
            return true;
        }
        book.add(r);
        while (book.size() > 1000) book.removeFirst();
        return true;
    }

    // ---- o corte

    /** O corte do meio dos últimos concursos iguais: mesma cultura, mesma faixa e a mesma regra de quantos cabem nela. */
    public static Cut cut(Collection<Result> book, String crop, String bracket, boolean wide) {
        List<Result> same = book.stream().filter(r -> r.crop.equals(crop) && r.wide == wide && r.cuts.containsKey(bracket)).sorted((a, b) -> Long.compare(order(b), order(a))).limit(LAST).toList();
        List<Long> all = same.stream().map(r -> r.cuts.get(bracket)).sorted().toList();
        return all.isEmpty() ? new Cut(0, 0, 0, 0) : new Cut(at(all, 0.5), at(all, 0.25), at(all, 0.75), all.size());
    }

    private static long order(Result r) {
        Matcher m = DATE.matcher(r.date);
        if (!m.matches()) return 0;
        List<String> seasons = List.of("Early Spring", "Spring", "Late Spring", "Early Summer", "Summer", "Late Summer", "Early Autumn", "Autumn", "Late Autumn", "Early Winter", "Winter", "Late Winter");
        return (Long.parseLong(m.group(3)) * 12 + seasons.indexOf(m.group(1))) * 31 + Long.parseLong(m.group(2));
    }

    private static long at(List<Long> sorted, double part) {
        double i = (sorted.size() - 1) * part;
        int low = (int) Math.floor(i);
        int high = (int) Math.ceil(i);
        return Math.round(sorted.get(low) + (sorted.get(high) - sorted.get(low)) * (i - low));
    }

    // ---- a conta

    public static Forecast forecast(double score, double perMinute, double minutes, double cut) {
        double projected = score + perMinute * Math.max(0, minutes);
        return new Forecast(projected, minutes > 0 ? Math.max(0, cut - score) / minutes : 0, Math.max(0, cut - projected));
    }

    /**
     * A Fortune que a meta pede, mantendo o mesmo ritmo de quebra.
     *
     * @param now   a Fortune de agora naquela cultura, ou menos de zero quando não se sabe
     * @return NaN quando falta algo para a conta
     */
    public static double fortune(double now, double perMinute, double needed) {
        if (now < 0 || perMinute <= 0 || needed <= 0) return Double.NaN;
        double bare = perMinute / (1 + now / 100);
        return Math.max(0, 100 * (needed / bare - 1));
    }

    /** Os pontos por minuto do último minuto e meio, com as pausas. */
    public static final class Pace {
        static final long WINDOW = 90_000;
        static final long LEAST = 30_000;
        private final Deque<long[]> seen = new ArrayDeque<>();
        private String crop = "";

        /** Cada leitura do placar. Outra cultura, ou pontos a menos, começa outra medida. */
        public void see(String crop, long score, long now) {
            if (!crop.equals(this.crop) || !seen.isEmpty() && score < seen.getLast()[1]) {
                seen.clear();
                this.crop = crop;
            }
            seen.add(new long[] {now, score});
            while (seen.size() > 2 && now - seen.peekFirst()[0] > WINDOW) seen.removeFirst();
        }

        public boolean ready(long now) { return !seen.isEmpty() && now - seen.peekFirst()[0] >= LEAST; }

        /** A janela inteira já foi medida. */
        public boolean whole(long now) { return !seen.isEmpty() && now - seen.peekFirst()[0] >= WINDOW * 0.9; }

        /** Sem o que entrou de uma vez só, como uma coleta na estufa: ele conta nos pontos, mas não se repete a cada minuto. */
        public double perMinute(long now) {
            if (!ready(now)) return Double.NaN;
            List<Long> gains = new ArrayList<>();
            long[] before = null;
            for (long[] s : seen) {
                if (before != null && s[1] > before[1]) gains.add(s[1] - before[1]);
                before = s;
            }
            if (gains.isEmpty()) return 0;
            List<Long> sorted = gains.stream().sorted().toList();
            long middle = sorted.get(sorted.size() / 2);
            double sum = gains.stream().filter(g -> gains.size() < 5 || g <= middle * 10).mapToLong(Long::longValue).sum();
            return sum / (now - seen.peekFirst()[0]) * 60_000;
        }
    }
}
