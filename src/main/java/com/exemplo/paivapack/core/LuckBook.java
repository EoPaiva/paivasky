package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cada chance que o jogador teve e o mod viu, e o que saiu nela. As secas são contadas a partir daqui, então um item que chega atrasado conserta a conta sozinho.
 * O que o mod não viu nunca vira uma tentativa perdida: vira uma lacuna.
 */
public final class LuckBook {
    /** Uma chance. Uma pilha de cinco é um acerto e cinco itens. */
    public static final class Try {
        public final long id;
        public final long when;
        /** De onde ela veio; em uma lacuna, vazio vale para todas as origens. */
        public final String pool;
        /** O mod pode ter perdido algo aqui. */
        public final boolean gap;
        public final Map<String, Integer> got = new LinkedHashMap<>();
        /** O item que saiu porque o medidor garantiu, ou vazio. */
        public String sure = "";
        /** O que ela é no jogo, como o mesmo baú da mesma corrida: vista de novo, não é outra. Vazio quando não se repete. */
        public String key = "";

        private Try(long id, long when, String pool, boolean gap) {
            this.id = id;
            this.when = when;
            this.pool = pool;
            this.gap = gap;
        }
    }

    /** Um item que o jogador acompanha. */
    public static final class Target {
        public String item = "";
        /** Só estas origens contam. */
        public LinkedHashSet<String> pools = new LinkedHashSet<>();
        public boolean favorite;
        public boolean archived;
        /** Desde quando está pausado; zero se não está. */
        public long paused;
        /** Os trechos em que ficou pausado. */
        public List<long[]> rests = new ArrayList<>();
        /** Recomeçou a contar aqui. O que veio antes continua guardado. */
        public List<Long> restarts = new ArrayList<>();
        public long since;
        /** A data das regras quando ele foi criado. */
        public String rule = "";

        public long from() { return restarts.isEmpty() ? 0 : restarts.getLast(); }
    }

    /** Uma seca que acabou. @param id a chance que acabou com ela @param misses quantas sem sair antes desta @param sure acabou por garantia @param dry quantas de cada origem @param whole falso se ela começou depois de uma lacuna */
    public record Streak(long id, int misses, long when, boolean sure, int count, Map<String, Integer> dry, boolean whole) { }

    /**
     * @param tries as chances vistas @param hits quantas deram certo @param items quantos vieram @param sure quantas foram garantidas
     * @param now a seca de agora, só no trecho sem lacunas @param best a maior já vista
     * @param broken a seca de agora começou depois de uma lacuna, então pode ser maior @param first zero sem nenhuma
     * @param each quantas de cada origem @param dry quantas de cada origem na seca de agora
     */
    public record Look(int tries, int hits, int items, int sure, int now, int best, boolean broken, int gaps, long first, long last, List<Streak> streaks, Map<String, Integer> each, Map<String, Integer> dry) {
        /** Quantas saíram por chance; NaN sem nenhuma. */
        public double rate() { return tries == 0 ? Double.NaN : hits / (double) tries; }
    }

    private static final class File {
        int version = 1;
        List<Target> targets = new ArrayList<>();
        Scenario scenario = new Scenario();
    }

    /** As contas de "e se" do jogador. Nunca entram no histórico. */
    public static final class Scenario {
        public String chance = "1%";
        public long done;
        public long next = 100;
    }

    private static final Gson GSON = new Gson();
    private static final int KEPT = 60_000;
    private final TreeMap<Long, Try> tries = new TreeMap<>();
    private final Map<String, Try> known = new java.util.HashMap<>();
    /** As linhas que ainda não foram para o arquivo. */
    private final StringBuilder fresh = new StringBuilder();
    private File file = new File();
    private String saved = "";
    private final List<Hit> hits = new ArrayList<>();
    private final java.util.Set<String> told = new java.util.HashSet<>();
    private int lines;

    // ---- arquivo

    /** @param log uma linha por chance; a última com o mesmo número é a que vale */
    public static LuckBook load(Path log, Path targets) throws IOException {
        LuckBook book = new LuckBook();
        if (Files.exists(log)) for (String line : Files.readAllLines(log, StandardCharsets.UTF_8)) {
            Try t = read(line);
            book.lines++;
            if (t != null) book.tries.put(t.id, t);
        }
        while (book.tries.size() > KEPT) book.tries.pollFirstEntry();
        for (Try t : book.tries.values()) if (!t.key.isEmpty()) book.known.put(t.key, t);
        if (Files.exists(targets)) try {
            File saved = GSON.fromJson(Files.readString(targets), File.class);
            if (saved != null && saved.targets != null) book.file = saved;
            if (book.file.scenario == null) book.file.scenario = new Scenario();
            book.file.targets.removeIf(t -> t == null || t.item == null || t.pools == null || t.rests == null || t.restarts == null);
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        book.saved = GSON.toJson(book.file);
        return book;
    }

    /** O que falta gravar: {linhas novas, alvos}. O segundo é nulo se não mudou. */
    public synchronized String[] pending() {
        String now = GSON.toJson(file);
        String[] out = {fresh.toString(), now.equals(saved) ? null : now};
        fresh.setLength(0);
        saved = now;
        return out;
    }

    /** Verdadeiro se o arquivo tem linhas velhas demais e vale escrever tudo de novo. */
    public boolean bulky() { return lines > 2000 && lines > tries.size() * 2; }

    public String all() {
        StringBuilder text = new StringBuilder();
        for (Try t : tries.values()) write(text, t);
        lines = tries.size();
        return text.toString();
    }

    public static void append(Path log, String text) throws IOException {
        Files.createDirectories(log.getParent());
        // Uma linha cortada por uma queda de luz não pode grudar na próxima
        boolean torn = Files.exists(log) && Files.size(log) > 0 && !ends(log);
        Files.writeString(log, torn ? "\n" + text : text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static boolean ends(Path log) throws IOException {
        try (var in = new java.io.RandomAccessFile(log.toFile(), "r")) {
            in.seek(in.length() - 1);
            return in.read() == '\n';
        }
    }

    private static void write(StringBuilder to, Try t) {
        to.append(t.id).append('\t').append(t.when).append('\t').append(t.gap ? "?" : "").append(t.pool).append('\t').append(clean(t.sure)).append('\t').append(clean(t.key));
        t.got.forEach((name, n) -> to.append('\t').append(n).append(' ').append(clean(name)));
        to.append("\t.\n"); // o ponto no fim diz que a linha chegou inteira
    }

    private static String clean(String text) { return text.replace('\t', ' ').replace('\n', ' '); }

    private static Try read(String line) {
        String[] p = line.split("\t", -1);
        if (p.length < 6 || !p[p.length - 1].equals(".")) return null;
        try {
            boolean gap = p[2].startsWith("?");
            Try t = new Try(Long.parseLong(p[0]), Long.parseLong(p[1]), gap ? p[2].substring(1) : p[2], gap);
            t.sure = p[3];
            t.key = p[4];
            for (int i = 5; i < p.length - 1; i++) {
                int cut = p[i].indexOf(' ');
                t.got.put(p[i].substring(cut + 1), Integer.parseInt(p[i].substring(0, cut)));
            }
            return t;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Um item acompanhado que acabou de sair. */
    public record Hit(Target target, Try in) { }

    /** Os que saíram desde a última pergunta. */
    public synchronized List<Hit> hits() {
        if (hits.isEmpty()) return List.of();
        List<Hit> all = List.copyOf(hits);
        hits.clear();
        return all;
    }

    // ---- o que aconteceu

    /** Um alvo sem origem descobre de onde o item vem na primeira vez que ele sai. */
    private void learn(Try t) { for (Target one : file.targets) if (one.pools.isEmpty() && t.got.containsKey(one.item)) one.pools.add(t.pool); }

    private void touch(Try t) {
        learn(t);
        for (Target one : file.targets) if (!one.archived && one.paused == 0 && t.got.containsKey(one.item) && told.add(t.id + " " + one.item)) hits.add(new Hit(one, t));
        write(fresh, t);
        lines++;
    }

    public synchronized Try add(String pool, long when, Map<String, Integer> got) {
        Try t = new Try(tries.isEmpty() ? 1 : tries.lastKey() + 1, when, pool, false);
        t.got.putAll(got);
        tries.put(t.id, t);
        touch(t);
        return t;
    }

    /** O mesmo sorteio visto de novo só completa o que faltava; não é outra chance. */
    public synchronized Try once(String key, String pool, long when, Map<String, Integer> got) {
        Try t = known.get(key);
        if (t == null) {
            t = new Try(tries.isEmpty() ? 1 : tries.lastKey() + 1, when, pool, false);
            t.key = key;
            t.got.putAll(got);
            tries.put(t.id, t);
            known.put(key, t);
            touch(t);
            return t;
        }
        boolean more = false;
        for (var e : got.entrySet()) if (t.got.getOrDefault(e.getKey(), 0) < e.getValue()) {
            t.got.put(e.getKey(), e.getValue());
            more = true;
        }
        if (more) touch(t);
        return t;
    }

    private static boolean covers(String gap, String pool) { return gap.isEmpty() || pool.equals(gap) || pool.startsWith(gap + "/"); }

    /** O mod parou de olhar no meio de uma chance desta origem. "chest/F7" vale para todos os baús do F7. */
    public synchronized void gap(String pool, long when) {
        for (Try t : tries.descendingMap().values()) {
            if (t.gap && t.pool.equals(pool)) return; // nada foi visto desde a última
            if (!t.gap && covers(pool, t.pool)) break;
        }
        Try t = new Try(tries.isEmpty() ? 1 : tries.lastKey() + 1, when, pool, true);
        tries.put(t.id, t);
        touch(t);
    }

    /** Um prêmio que chegou depois da chance dele. */
    public synchronized void late(Try t, String item, int count, boolean sure) {
        t.got.merge(item, count, Integer::sum);
        if (sure) t.sure = item;
        touch(t);
    }

    /** O jogador diz que aquele foi garantido, ou que não foi. */
    public synchronized void sure(long id, String item, boolean yes) {
        Try t = tries.get(id);
        if (t == null || !t.got.containsKey(item)) return;
        t.sure = yes ? item : "";
        touch(t);
    }

    public Try get(long id) { return tries.get(id); }

    public Collection<Try> tries() { return tries.values(); }

    // ---- os alvos

    public List<Target> targets() { return file.targets; }

    public Scenario scenario() { return file.scenario; }

    public Target target(String item) { return file.targets.stream().filter(t -> t.item.equals(item)).findFirst().orElse(null); }

    /** Começa a acompanhar. O que o mod já viu entra na conta. */
    public Target follow(String item, long now) {
        Target t = target(item);
        if (t != null) {
            t.archived = false;
            return t;
        }
        t = new Target();
        t.item = item;
        t.since = now;
        t.rule = LuckRules.version();
        t.pools.addAll(LuckRules.of(item).keySet());
        if (t.pools.isEmpty()) for (Try one : tries.values()) if (one.got.containsKey(item)) t.pools.add(one.pool);
        file.targets.add(t);
        return t;
    }

    public void pause(Target t, long now) {
        if (t.paused == 0) t.paused = now;
        else {
            t.rests.add(new long[] {t.paused, now});
            t.paused = 0;
        }
    }

    /** De onde já vieram chances, com quantas de cada. */
    public Map<String, Integer> pools() {
        Map<String, Integer> all = new TreeMap<>();
        for (Try t : tries.values()) if (!t.gap) all.merge(t.pool, 1, Integer::sum);
        return all;
    }

    /** Todos os nomes que já saíram. */
    public java.util.Set<String> seen() {
        java.util.Set<String> all = new java.util.TreeSet<>();
        for (Try t : tries.values()) all.addAll(t.got.keySet());
        return all;
    }

    private static boolean rested(Target t, long when) {
        if (t.paused > 0 && when >= t.paused) return true;
        for (long[] r : t.rests) if (r.length == 2 && when >= r[0] && when < r[1]) return true;
        return false;
    }

    /** @param from só as chances a partir daqui @param natural sem contar as garantidas */
    public Look look(Target t, long from, boolean natural) {
        int count = 0;
        int hits = 0;
        int items = 0;
        int sure = 0;
        int now = 0;
        int best = 0;
        int gaps = 0;
        boolean broken = false;
        long first = 0;
        long last = 0;
        List<Streak> streaks = new ArrayList<>();
        Map<String, Integer> each = new TreeMap<>();
        Map<String, Integer> dry = new TreeMap<>();
        long start = Math.max(from, t.from());
        for (Try one : tries.values()) {
            if (one.when < start || !(one.gap ? t.pools.stream().anyMatch(p -> covers(one.pool, p)) : t.pools.contains(one.pool))) continue;
            // Enquanto estava pausado o mod não olhou por ele: não dá para juntar os dois lados
            if (one.gap || rested(t, one.when)) {
                if (count == 0) continue;
                if (!broken || now > 0) gaps++;
                now = 0;
                dry.clear();
                broken = true;
                continue;
            }
            int got = one.got.getOrDefault(t.item, 0);
            boolean given = got > 0 && one.sure.equals(t.item);
            if (first == 0) first = one.when;
            if (given) sure++;
            if (!(given && natural)) {
                count++;
                each.merge(one.pool, 1, Integer::sum);
            }
            if (got == 0) {
                now++;
                dry.merge(one.pool, 1, Integer::sum);
                best = Math.max(best, now);
                continue;
            }
            if (!(given && natural)) {
                hits++;
                items += got;
            }
            last = one.when;
            streaks.add(new Streak(one.id, now, one.when, given, got, Map.copyOf(dry), !broken));
            now = 0;
            dry.clear();
            broken = false;
        }
        return new Look(count, hits, items, sure, now, best, broken, gaps, first, last, streaks, each, dry);
    }

    /** A chance de já ter saído pelo menos um em tantas de cada origem; nulo se a de alguma não é conhecida. */
    public static LuckRules.Chance some(String item, Map<String, Integer> each) {
        double low = 0;
        double high = 0;
        for (var e : each.entrySet()) {
            LuckRules.Chance c = LuckRules.of(item).get(e.getKey());
            if (c == null) return null;
            if (c.low() >= 1) return new LuckRules.Chance(1, 1);
            low += e.getValue() * Math.log1p(-c.low());
            high += e.getValue() * Math.log1p(-c.high());
        }
        return new LuckRules.Chance(-Math.expm1(low) + 0.0, -Math.expm1(high) + 0.0);
    }
}
