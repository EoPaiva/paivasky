package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/** Contagens e horários que precisam continuar depois de fechar o jogo, um arquivo por perfil. */
public final class Notebook {
    private static final Gson GSON = new Gson();
    private final Map<String, Long> notes = new TreeMap<>();
    private boolean changed;

    public static Notebook load(Path file) throws IOException {
        Notebook book = new Notebook();
        if (!Files.exists(file)) return book;
        try {
            Map<String, Long> saved = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, Long>>() { }.getType());
            if (saved != null) saved.forEach((k, v) -> { if (v != null) book.notes.put(k, v); });
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        return book;
    }

    public long get(String key) { return notes.getOrDefault(key, 0L); }

    public boolean has(String key) { return notes.containsKey(key); }

    public void set(String key, long value) {
        Long old = notes.put(key, value);
        changed |= old == null || old != value;
    }

    public long add(String key, long amount) {
        long now = get(key) + amount;
        set(key, now);
        return now;
    }

    /** Guarda só se for maior. @return se bateu o que havia */
    public boolean best(String key, long value) {
        if (has(key) && get(key) >= value) return false;
        set(key, value);
        return true;
    }

    public void remove(String key) { changed |= notes.remove(key) != null; }

    /** O que começa com o prefixo, já sem ele. */
    public Map<String, Long> under(String prefix) {
        Map<String, Long> found = new TreeMap<>();
        notes.forEach((k, v) -> { if (k.startsWith(prefix)) found.put(k.substring(prefix.length()), v); });
        return found;
    }

    /** O que foi anotado antes de saber o perfil vale para ele. */
    public void merge(Notebook earlier) { earlier.notes.forEach(this::set); }

    public boolean changed() { return changed; }

    public void save(Path file) throws IOException {
        SafeFile.write(file, GSON.toJson(notes));
        changed = false;
    }
}
