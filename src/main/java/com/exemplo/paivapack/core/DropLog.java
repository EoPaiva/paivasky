package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Todos os drops raros do jogador neste perfil, do mais antigo ao mais novo. */
public final class DropLog {
    public static final class Drop {
        public String name = "";
        /** O código do item, ou "" quando não se sabe. */
        public String id = "";
        public String tier = "";
        public int count = 1;
        /** Quanto valia no dia. */
        public long worth;
        public int find;
        public String place = "";
        public long when;
    }

    /** O mesmo item, quantas vezes veio. @param drops do mais novo ao mais antigo */
    public record Group(String name, String tier, int count, long worth, List<Drop> drops) {
        /** De quanto em quanto tempo veio, em média; -1 com menos de dois. */
        public long every() { return drops.size() < 2 ? -1 : (drops.getFirst().when - drops.getLast().when) / (drops.size() - 1); }
    }

    private static final Gson GSON = new Gson();
    private static final int KEPT = 3000;
    private final List<Drop> drops = new ArrayList<>();

    public static DropLog load(Path file) throws IOException {
        DropLog log = new DropLog();
        if (!Files.exists(file)) return log;
        try {
            List<Drop> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Drop>>() { }.getType());
            // O arquivo pode ter sido mexido à mão
            if (saved != null) saved.stream().filter(d -> d != null && d.name != null && !d.name.isBlank() && d.count > 0).forEach(d -> {
                d.id = Objects.requireNonNullElse(d.id, "");
                d.tier = Objects.requireNonNullElse(d.tier, "");
                d.place = Objects.requireNonNullElse(d.place, "");
                log.drops.add(d);
            });
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        log.drops.sort(Comparator.comparingLong(d -> d.when));
        return log;
    }

    public void save(Path file) throws IOException { SafeFile.write(file, GSON.toJson(drops)); }

    public void add(Drop d) {
        drops.add(d);
        if (drops.size() > KEPT) drops.removeFirst();
    }

    /** O que caiu antes de saber o perfil vale para ele. */
    public void merge(DropLog earlier) { earlier.drops.forEach(this::add); }

    public boolean empty() { return drops.isEmpty(); }

    /** Do mais novo ao mais antigo. */
    public List<Drop> drops() { return drops; }

    public List<Drop> since(long from) { return drops.reversed().stream().filter(d -> d.when >= from).toList(); }

    /** Um grupo por item, o que mais rendeu primeiro. */
    public static List<Group> groups(List<Drop> newest) {
        Map<String, List<Drop>> same = new LinkedHashMap<>();
        for (Drop d : newest) same.computeIfAbsent(d.name + "/" + d.tier, k -> new ArrayList<>()).add(d);
        List<Group> all = new ArrayList<>();
        same.values().forEach(l -> all.add(new Group(l.getFirst().name, l.getFirst().tier, l.stream().mapToInt(d -> d.count).sum(), worth(l), l)));
        all.sort(Comparator.comparingLong(Group::worth).reversed());
        return all;
    }

    public static long worth(List<Drop> some) { return some.stream().mapToLong(d -> d.worth).sum(); }
}
