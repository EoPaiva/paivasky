package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Os Mineshafts em que o jogador entrou: o tipo, quanto tempo durou e o que cada corpo deu, pelo preço da hora. */
public final class ShaftLog {
    public record Item(String name, int count, double worth) { }

    public static final class Corpse {
        public String kind = "";
        /** Quando foi aberto; zero nos guardados antes de existir esta conta. */
        public long when;
        /** O preço da chave que ele gastou. */
        public double key;
        public List<Item> items = new ArrayList<>();

        public double worth() { return items.stream().mapToDouble(Item::worth).sum(); }

        public double profit() { return worth() - key; }
    }

    public static final class Visit {
        public String code = "";
        public long when;
        /** Em milissegundos. */
        public long time;
        public List<Corpse> corpses = new ArrayList<>();

        public double profit() { return corpses.stream().mapToDouble(Corpse::profit).sum(); }
    }

    /** @param each quanto cada um rendeu, em média */
    public record Line(String key, int count, double each, long time) { }

    private static final class File {
        List<Visit> visits = new ArrayList<>();
    }

    private static final Gson GSON = new Gson();
    private static final int KEPT = 1000;
    private File file = new File();

    public static ShaftLog load(Path path) throws IOException {
        ShaftLog log = new ShaftLog();
        if (!Files.exists(path)) return log;
        try {
            File saved = GSON.fromJson(Files.readString(path), File.class);
            if (saved != null && saved.visits != null) log.file = saved;
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        // O arquivo pode ter sido mexido à mão
        log.file.visits.removeIf(v -> v == null || v.code == null || v.corpses == null || v.time < 0);
        for (Visit v : log.file.visits) {
            v.corpses.removeIf(c -> c == null || c.kind == null || c.items == null);
            v.corpses.forEach(c -> c.items.removeIf(i -> i == null || i.name() == null));
        }
        return log;
    }

    public void save(Path path) throws IOException { SafeFile.write(path, GSON.toJson(file)); }

    public List<Visit> visits() { return file.visits; }

    public void add(Visit visit) {
        file.visits.add(visit);
        while (file.visits.size() > KEPT) file.visits.removeFirst();
    }

    /** O lucro por hora dentro dos Mineshafts, ou 0 sem tempo contado. */
    public static double perHour(List<Visit> visits) {
        long time = visits.stream().mapToLong(v -> v.time).sum();
        return time < 1000 ? 0 : visits.stream().mapToDouble(Visit::profit).sum() * 3_600_000 / time;
    }

    /** O lucro por hora contando também o tempo de procurar o portal; 0 no primeiro minuto, em que a conta não diz nada. */
    public static double perHour(List<Visit> visits, long time) {
        return time < 60_000 ? 0 : visits.stream().mapToDouble(Visit::profit).sum() * 3_600_000 / time;
    }

    /** Só o que aconteceu daqui em diante: um corpo aberto antes não conta, mesmo que a visita ainda não tenha acabado. */
    public static List<Visit> since(List<Visit> visits, long begun) {
        List<Visit> all = new ArrayList<>();
        for (Visit v : visits) {
            if (v.when + v.time < begun) continue; // terminou antes: nem olha os corpos
            Visit part = new Visit();
            part.code = v.code;
            part.when = v.when;
            part.time = v.time;
            part.corpses = new ArrayList<>(v.corpses.stream().filter(c -> c.when >= begun).toList());
            if (v.when >= begun || !part.corpses.isEmpty()) all.add(part);
        }
        return all;
    }

    /** Quanto as chaves custaram. */
    public static double keys(List<Visit> visits) { return visits.stream().flatMap(v -> v.corpses.stream()).mapToDouble(c -> c.key).sum(); }

    /** Cada tipo de Mineshaft, do que rende mais ao que rende menos. As variantes do mesmo tipo contam separadas. */
    public static List<Line> shafts(List<Visit> visits) {
        Map<String, List<Visit>> by = new LinkedHashMap<>();
        for (Visit v : visits) by.computeIfAbsent(v.code, k -> new ArrayList<>()).add(v);
        return by.entrySet().stream().map(e -> new Line(e.getKey(), e.getValue().size(), e.getValue().stream().mapToDouble(Visit::profit).average().orElse(0),
                (long) e.getValue().stream().mapToLong(v -> v.time).average().orElse(0))).sorted(Comparator.comparingDouble(Line::each).reversed()).toList();
    }

    /** Cada tipo de corpo, já sem o preço da chave. */
    public static List<Line> corpses(List<Visit> visits) {
        Map<String, List<Corpse>> by = new LinkedHashMap<>();
        for (Visit v : visits) for (Corpse c : v.corpses) by.computeIfAbsent(c.kind, k -> new ArrayList<>()).add(c);
        return by.entrySet().stream().map(e -> new Line(e.getKey(), e.getValue().size(), e.getValue().stream().mapToDouble(Corpse::profit).average().orElse(0), 0))
                .sorted(Comparator.comparingDouble(Line::each).reversed()).toList();
    }

    /** Os itens que mais renderam, somados. */
    public static List<Item> items(List<Visit> visits) {
        Map<String, Item> by = new LinkedHashMap<>();
        for (Visit v : visits) for (Corpse c : v.corpses) for (Item i : c.items) by.merge(i.name(), i, (a, b) -> new Item(a.name(), a.count() + b.count(), a.worth() + b.worth()));
        return by.values().stream().sorted(Comparator.comparingDouble(Item::worth).reversed()).toList();
    }
}
