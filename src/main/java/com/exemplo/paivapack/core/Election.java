package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * O prefeito, o ministro e a votação, como a API pública do Hypixel os conta.
 *
 * @param year    o ano em que o prefeito foi eleito
 * @param mayor   nulo se a API não disser
 * @param minister nulo se não há
 * @param running os candidatos, do mais votado ao menos; vazio fora da votação
 */
public record Election(int year, Person mayor, Person minister, List<Person> running) {
    public record Perk(String name, String text) { }

    public record Person(String name, List<Perk> perks, long votes) { }

    private static final long DAY = 1_200_000;
    private static final long YEAR = 12 * 31 * DAY;
    /** O prefeito muda no dia 27 do fim da primavera. */
    private static final long CHANGE = 88 * DAY;
    /** A votação abre no dia 27 do fim do verão. */
    private static final long OPENS = 181 * DAY;

    /** @throws RuntimeException se o texto não for o que a API manda */
    public static Election parse(String json) {
        JsonObject all = JsonParser.parseString(json).getAsJsonObject();
        JsonObject mayor = all.getAsJsonObject("mayor");
        JsonObject minister = child(mayor, "minister");
        JsonObject won = child(mayor, "election");
        JsonObject now = child(all, "current");
        List<Person> running = new ArrayList<>();
        if (now != null && now.has("candidates")) for (JsonElement e : now.getAsJsonArray("candidates")) running.add(person(e.getAsJsonObject()));
        running.sort(Comparator.comparingLong(Person::votes).reversed());
        return new Election(won == null ? 0 : won.get("year").getAsInt(), person(mayor), minister == null ? null : person(minister), List.copyOf(running));
    }

    private static JsonObject child(JsonObject from, String name) {
        return from.has(name) && from.get(name).isJsonObject() ? from.getAsJsonObject(name) : null;
    }

    private static Person person(JsonObject o) {
        List<Perk> perks = new ArrayList<>();
        JsonArray many = o.has("perks") ? o.getAsJsonArray("perks") : new JsonArray();
        if (o.has("perk")) many.add(o.get("perk"));
        for (JsonElement e : many) {
            JsonObject p = e.getAsJsonObject();
            perks.add(new Perk(Legacy.strip(p.get("name").getAsString()), Legacy.strip(p.get("description").getAsString()).replaceAll("\\s+", " ").strip()));
        }
        return new Person(o.get("name").getAsString(), List.copyOf(perks), o.has("votes") ? o.get("votes").getAsLong() : 0);
    }

    /** Se este ainda é o prefeito. Logo depois da troca a API ainda responde o antigo. */
    public boolean valid(long now) { return mayor != null && year == SkyTime.year(now) - (inYear(now) >= CHANGE ? 1 : 2); }

    /** Se o bônus vale agora, venha do prefeito ou do ministro. */
    public boolean has(String perk, long now) {
        return valid(now) && (mayor.perks.stream().anyMatch(p -> p.name.equals(perk)) || minister != null && minister.perks.stream().anyMatch(p -> p.name.equals(perk)));
    }

    /** A parte dos votos de um candidato, de 0 a 1. */
    public double share(Person p) {
        long all = running.stream().mapToLong(Person::votes).sum();
        return all == 0 ? 0 : (double) p.votes / all;
    }

    public static long changeIn(long now) { return Math.floorMod(CHANGE - inYear(now) - 1, YEAR) + 1; }

    public static boolean voting(long now) { return inYear(now) >= OPENS || inYear(now) < CHANGE; }

    /** Quanto falta para a votação abrir; só faz sentido fora dela. */
    public static long opensIn(long now) { return Math.floorMod(OPENS - inYear(now), YEAR); }

    private static long inYear(long now) { return Math.floorMod(now - SkyTime.EPOCH, YEAR); }
}
