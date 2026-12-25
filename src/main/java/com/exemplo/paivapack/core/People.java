package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Com quem o jogador já fez dungeon, e o que ele anotou de cada um. Fica só no computador dele. */
public final class People {
    public static final class Person {
        public String name = "";
        public int runs;
        public int deaths;
        /** A soma das pontuações, para a média. */
        public long score;
        public long last;
        public String floor = "";
        public String note = "";

        public double deathsEach() { return runs == 0 ? 0 : (double) deaths / runs; }

        /** "0,4", ou "2" quando a conta é redonda. */
        public String deathsText() {
            String text = String.format(Locale.ROOT, "%.1f", deathsEach());
            return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text.replace('.', t(",", ".").charAt(0));
        }

        public int scoreEach() { return runs == 0 ? 0 : (int) Math.round((double) score / runs); }

        /** "5 dungeons com você, 0,4 morte por corrida, média 298". */
        public String story() {
            if (runs == 0) return t("nenhuma dungeon com você", "no dungeons with you");
            return runs + (runs == 1 ? t(" dungeon com você, ", " dungeon with you, ") : t(" dungeons com você, ", " dungeons with you, "))
                    + (deaths == 0 ? t("nunca morreu", "never died") : deathsText() + (deathsEach() < 2 ? t(" morte por corrida", " deaths per run") : t(" mortes por corrida", " deaths per run")))
                    + t(", média ", ", average ") + scoreEach();
        }
    }

    private static final Gson GSON = new Gson();
    private static final int KEPT = 2000;
    private static final int NOTE = 60;
    private final Map<String, Person> all = new HashMap<>();

    public static People load(Path path) throws IOException {
        People people = new People();
        if (!Files.exists(path)) return people;
        try {
            List<Person> saved = GSON.fromJson(Files.readString(path), new TypeToken<List<Person>>() { }.getType());
            if (saved != null) for (Person p : saved) {
                if (p == null || p.name == null || p.name.isBlank() || p.runs < 0) continue; // arquivo mexido à mão
                if (p.note == null) p.note = "";
                if (p.floor == null) p.floor = "";
                people.all.put(key(p.name), p);
            }
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        return people;
    }

    public void save(Path path) throws IOException { SafeFile.write(path, GSON.toJson(all.values())); }

    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }

    /** Nulo se o jogador nunca fez dungeon com essa pessoa nem anotou nada dela. */
    public Person get(String name) { return all.get(key(name)); }

    /** Uma dungeon acabou. @param deaths quantas vezes cada um morreu */
    public void met(Collection<String> team, Map<String, Integer> deaths, String floor, int score, long now) {
        for (String name : team) {
            Person p = of(name);
            p.runs++;
            p.deaths += deaths.getOrDefault(name, 0);
            p.score += score;
            p.floor = floor;
            p.last = now;
        }
        if (all.size() > KEPT) all.values().stream().filter(p -> p.note.isEmpty()).sorted(Comparator.comparingLong(p -> p.last)).limit(all.size() - KEPT).map(p -> key(p.name)).toList().forEach(all::remove);
    }

    /** Texto vazio apaga a nota, e a pessoa também se não há mais nada dela. */
    public void note(String name, String text, long now) {
        Person p = of(name);
        String clean = text.strip();
        p.note = clean.substring(0, Math.min(NOTE, clean.length()));
        if (p.last == 0) p.last = now;
        if (p.note.isEmpty() && p.runs == 0) forget(name);
    }

    public void forget(String name) { all.remove(key(name)); }

    private Person of(String name) {
        Person p = all.computeIfAbsent(key(name), k -> new Person());
        p.name = name;
        return p;
    }

    /** Quem foi visto por último vem primeiro. */
    public List<Person> list(String search) {
        String wanted = key(search.strip());
        List<Person> found = new ArrayList<>(all.values());
        found.removeIf(p -> !key(p.name).contains(wanted) && !key(p.note).contains(wanted));
        found.sort(Comparator.comparingLong((Person p) -> p.last).reversed().thenComparing(p -> p.name));
        return found;
    }
}
