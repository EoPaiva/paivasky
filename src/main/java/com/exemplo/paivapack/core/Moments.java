package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Os destaques de um perfil: cada feito uma vez só, com os selos dele e, se houver, o vídeo. */
public final class Moments {
    public static final String DROP = "drop";
    public static final String CHEST = "chest";
    public static final String RECORD = "record";
    public static final String GOAL = "goal";
    public static final String DRY = "dry";
    public static final String MANUAL = "manual";
    /** Do mais completo para o menos: quando dois sinais são o mesmo feito, o primeiro dá o título. */
    public static final List<String> KINDS = List.of(CHEST, DROP, DRY, RECORD, GOAL, MANUAL);
    /** O baú aberto, a linha do chat e a seca que acabou chegam em instantes diferentes. */
    private static final long SAME = 20_000;
    private static final int GONE = 400;

    public static final class Moment {
        public String id = "";
        public String kind = "";
        /** O nome do item, do andar, do boss, da corrida ou da meta. */
        public String what = "";
        /** O título que o jogador escreveu. */
        public String name = "";
        public long when;
        public String place = "";
        /** dungeon, master, kuudra, slayer, race ou vazio. */
        public String mode = "";
        public String floor = "";
        /** observado, estimado ou manual. */
        public String quality = "observado";
        public Set<String> seals = new LinkedHashSet<>();
        /** De que sinais ela veio. O mesmo sinal duas vezes são dois feitos. */
        public Set<String> from = new LinkedHashSet<>();
        /** Os itens do feito, para juntar os sinais do mesmo. */
        public Set<String> items = new LinkedHashSet<>();
        public Map<String, Double> n = new TreeMap<>();
        public boolean star;
        /** O nome do arquivo do vídeo, ou vazio. */
        public String clip = "";
        /** Em que ponto do vídeo aconteceu, em milissegundos. */
        public long mark;
        public boolean partial;

        public Moment() { }

        public Moment(String kind, String what, long when, String more) {
            this.kind = kind;
            this.what = what;
            this.when = when;
            id = kind + ":" + more;
            seals.add(kind);
            from.add(kind);
        }

        public Moment num(String key, double value) {
            if (Double.isFinite(value) && value != 0) n.put(key, value);
            return this;
        }

        public double get(String key) { return n.getOrDefault(key, 0.0); }

        public boolean has(String key) { return n.containsKey(key); }

        private boolean broken() { return id == null || kind == null || what == null || name == null || place == null || mode == null || floor == null || quality == null || seals == null || from == null || items == null || n == null || clip == null; }
    }

    /** O tempo novo diante do guardado. @param before zero se é a primeira marca */
    public record Mark(boolean best, long before) {
        public boolean first() { return before == 0; }
    }

    /** O que a galeria mostra. Vazio ou zero não filtra. */
    public record Filter(String text, String kind, int year, int month, String mode, boolean starred, boolean media) {
        public static final Filter ALL = new Filter("", "", 0, 0, "", false, false);
    }

    private static final class File {
        int version = 1;
        List<Moment> moments = new ArrayList<>();
        Map<String, Long> records = new TreeMap<>();
        /** Os que o jogador apagou: o mesmo feito não volta. */
        Set<String> gone = new LinkedHashSet<>();
    }

    private static final Gson GSON = new Gson();
    private File file = new File();
    private static final String CLIP = "(?:\\d{4}-\\d{2}-\\d{2} \\d{2}-\\d{2}-\\d{2}(?: \\d{1,3})?\\.mp4)?";

    private String saved = GSON.toJson(new File());

    public static Moments load(Path from) throws IOException {
        Moments all = new Moments();
        if (!Files.exists(from)) return all;
        try {
            File read = GSON.fromJson(Files.readString(from), File.class);
            if (read == null || read.moments == null) throw new IOException("arquivo vazio: " + from.getFileName());
            all.file = read;
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        if (all.file.records == null) all.file.records = new TreeMap<>();
        if (all.file.gone == null) all.file.gone = new LinkedHashSet<>();
        all.file.moments.removeIf(m -> m == null || m.broken());
        // O nome vira um caminho: só vale o que o gravador escreve, nunca uma pasta
        all.file.moments.forEach(m -> { if (!m.clip.matches(CLIP)) m.clip = ""; });
        all.saved = GSON.toJson(all.file);
        return all;
    }

    /** O texto a gravar, ou nulo se nada mudou. */
    public String pending() {
        String now = GSON.toJson(file);
        if (now.equals(saved)) return null;
        saved = now;
        return now;
    }

    public List<Moment> all() { return file.moments; }

    public Moment get(String id) { return file.moments.stream().filter(m -> m.id.equals(id)).findFirst().orElse(null); }

    /** Junta ao que já existe ou guarda como novo. @return a ficha que ficou, ou nulo se o jogador já apagou este feito */
    public Moment add(Moment m) {
        if (file.gone.contains(m.id)) return null;
        Moment old = get(m.id);
        if (old == null) old = sibling(m);
        if (old == null) {
            file.moments.add(m);
            return m;
        }
        merge(old, m);
        return old;
    }

    /** Outro sinal do mesmo feito. Dois drops iguais seguidos são dois feitos. */
    private Moment sibling(Moment m) {
        if (m.items.isEmpty()) return null;
        return file.moments.stream().filter(o -> Math.abs(o.when - m.when) <= SAME && o.items.stream().anyMatch(m.items::contains) && java.util.Collections.disjoint(o.from, m.from))
                .max(Comparator.comparingLong(o -> o.when)).orElse(null);
    }

    private static void merge(Moment into, Moment m) {
        if (KINDS.indexOf(m.kind) < KINDS.indexOf(into.kind)) {
            into.kind = m.kind;
            into.what = m.what;
        }
        if (into.place.isEmpty()) into.place = m.place;
        if (into.mode.isEmpty()) into.mode = m.mode;
        if (into.floor.isEmpty()) into.floor = m.floor;
        into.seals.addAll(m.seals);
        into.from.addAll(m.from);
        into.items.addAll(m.items);
        // O baú sabe o valor já sem a taxa: o aviso do chat não troca as contas dele
        boolean known = into.n.containsKey("margin");
        m.n.forEach((key, value) -> { if (!known || !key.equals("worth")) into.n.put(key, value); });
    }

    /** Tira a ficha. O mesmo feito não volta se o sinal chegar de novo. */
    public void remove(Moment m) {
        file.moments.remove(m);
        file.gone.add(m.id);
        while (file.gone.size() > GONE) file.gone.remove(file.gone.iterator().next());
    }

    /** Quantos destaques ainda usam este vídeo. */
    public long uses(String clip) { return clip.isEmpty() ? 0 : file.moments.stream().filter(m -> m.clip.equals(clip)).count(); }

    /** Tira o vídeo da ficha; o feito fica. @return verdadeiro se ninguém mais usa o arquivo */
    public boolean unclip(Moment m) {
        String clip = m.clip;
        m.clip = "";
        m.mark = 0;
        m.partial = false;
        return !clip.isEmpty() && uses(clip) == 0;
    }

    // ---- recordes

    /** Um recorde que o jogador já tinha antes de os destaques existirem. */
    public void seed(String key, long time) { if (time > 0) file.records.merge(key, time, Math::min); }

    /** Compara e guarda. Empate não é recorde. */
    public Mark record(String key, long time) {
        long before = file.records.getOrDefault(key, 0L);
        if (time <= 0) return new Mark(false, before);
        boolean best = before == 0 || time < before;
        if (best) file.records.put(key, time);
        return new Mark(best, before);
    }

    // ---- a galeria

    public List<Moment> find(Filter f, ZoneId zone) {
        return file.moments.stream().filter(m -> {
            if (!f.kind.isEmpty() && !m.seals.contains(f.kind) || !f.mode.isEmpty() && !m.mode.equals(f.mode) && !m.floor.equals(f.mode) || f.starred && !m.star || f.media && m.clip.isEmpty()) return false;
            if (f.year > 0 || f.month > 0) {
                ZonedDateTime at = Instant.ofEpochMilli(m.when).atZone(zone);
                if (f.year > 0 && at.getYear() != f.year || f.month > 0 && at.getMonthValue() != f.month) return false;
            }
            return f.text.isBlank() || Search.matches(m.name + " " + m.what + " " + m.place + " " + m.floor + " " + String.join(" ", m.items), f.text);
        }).sorted(Comparator.comparingLong((Moment m) -> m.when).reversed()).toList();
    }

    /** Os anos, os modos e os andares que têm alguma coisa, na ordem em que a tela mostra. */
    public Map<String, Set<String>> choices(ZoneId zone) {
        Map<String, Set<String>> all = new LinkedHashMap<>();
        for (String k : List.of("year", "mode", "floor")) all.put(k, new java.util.TreeSet<>());
        for (Moment m : file.moments) {
            all.get("year").add("" + Instant.ofEpochMilli(m.when).atZone(zone).getYear());
            if (!m.mode.isEmpty()) all.get("mode").add(m.mode);
            if (!m.floor.isEmpty()) all.get("floor").add(m.floor);
        }
        return all;
    }
}
