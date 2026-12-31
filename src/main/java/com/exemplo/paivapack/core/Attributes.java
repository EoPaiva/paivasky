package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shards e atributos. Lista do NotEnoughUpdates-REPO (MIT). */
public final class Attributes {
    public static final int MAX = 10;

    public record Shard(String name, String id, String ability, String rarity) { }

    /** Um shard no menu. @param next quantos faltam para o próximo nível, zero no máximo */
    public record Held(Shard shard, int level, int owned, int next) {
        public boolean ready() { return next > 0 && owned >= next; }
    }

    private static final Pattern OWNED = Pattern.compile("Owned: ([\\d,]+) Shards?");
    private static final Pattern SYPHON = Pattern.compile("Syphon ([\\d,]+) (?:shards?|more) to (?:level up|unlock)!");
    private static final Pattern NAMED = Pattern.compile("(.+?)(?: ([IVX]+))?(?: \\(\\w+\\))?");
    private static Map<String, Shard> names;
    private static Map<String, Shard> abilities;
    private static Map<String, Shard> codes;
    private static Map<String, Shard> ids = Map.of();
    private static final Map<String, int[]> levels = new HashMap<>();

    private Attributes() { }

    /** Aceita "Grove", "Grove Shard" e "Grove Shard x3". */
    public static Shard named(String name) {
        load();
        return names.get(name.replaceFirst("^(?:BUY|SELL) ", "").replaceFirst(" Shards?(?: x\\d+)?$", "").strip());
    }

    /** Todos, pelo id do Bazar. */
    public static Map<String, Shard> byId() {
        load();
        return ids;
    }

    /** O shard do atributo guardado no item, como "hunters_fang"; nulo se não é conhecido. */
    public static Shard ability(String id) {
        load();
        return codes.get(letters(id));
    }

    private static String letters(String name) { return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", ""); }

    /** Lê um item dos menus de shards; nulo se não for um. */
    public static Held held(String title, List<String> lore) {
        load();
        Shard shard = named(title);
        int level = 0;
        Matcher m = NAMED.matcher(title.strip());
        if (shard == null && m.matches()) {
            shard = abilities.get(m.group(1));
            level = m.group(2) == null ? 0 : Roman.of(m.group(2));
        }
        if (shard == null) return null;
        int owned = 0;
        int next = 0;
        for (String line : lore) {
            Matcher o = OWNED.matcher(line);
            Matcher s = SYPHON.matcher(line);
            Matcher n = NAMED.matcher(line.strip());
            if (o.find()) owned = Digits.whole(o.group(1));
            else if (s.find()) next = Digits.whole(s.group(1));
            else if (level == 0 && n.matches() && n.group(2) != null && n.group(1).equals(shard.ability)) level = Roman.of(n.group(2));
        }
        return new Held(shard, level, owned, next);
    }

    /** Quantos shards ainda faltam para o nível 10, contando os que já estão guardados. */
    public static int left(Held h) {
        if (h.next == 0) return 0;
        int[] costs = levels.getOrDefault(h.shard.rarity, new int[0]);
        int sum = h.next;
        for (int i = h.level + 1; i < costs.length; i++) sum += costs[i];
        return Math.max(0, sum - h.owned);
    }

    /**
     * Quantos shards são precisos para sair de um nível e chegar a outro, sem descontar o que está guardado.
     *
     * @param next o que o jogo diz que falta para o próximo nível, ou zero se não foi visto
     */
    public static long toLevel(Shard shard, int level, int next, int target) {
        load();
        int[] costs = levels.getOrDefault(shard.rarity, new int[0]);
        long sum = 0;
        for (int i = level; i < Math.min(target, costs.length); i++) sum += i == level && next > 0 ? next : costs[i];
        return sum;
    }

    /** O shard de um atributo pelo nome dele, como "Nature Elemental"; nulo se não é conhecido. */
    public static Shard skill(String ability) {
        load();
        return abilities.get(ability.strip());
    }

    private static void load() {
        if (names != null) return;
        var data = Attributes.class.getResourceAsStream("/assets/paivapack/dados/atributos.json");
        if (data == null) { // o servidor de perfis usa esta classe sem os dados do mod
            names = abilities = codes = Map.of();
            return;
        }
        try (var in = new InputStreamReader(data, StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<String, Shard> byName = new HashMap<>();
            abilities = new HashMap<>();
            codes = new HashMap<>();
            all.getAsJsonArray("shards").forEach(e -> {
                JsonArray a = e.getAsJsonArray();
                Shard s = new Shard(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsString(), a.get(3).getAsString());
                byName.put(s.name, s);
                abilities.put(s.ability, s);
                codes.put(letters(s.ability), s);
            });
            all.getAsJsonObject("niveis").entrySet().forEach(e -> {
                JsonArray a = e.getValue().getAsJsonArray();
                int[] costs = new int[a.size()];
                for (int i = 0; i < costs.length; i++) costs[i] = a.get(i).getAsInt();
                levels.put(e.getKey(), costs);
            });
            Map<String, Shard> byId = new HashMap<>();
            for (Shard s : byName.values()) byId.put(s.id, s);
            ids = byId;
            names = byName;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
