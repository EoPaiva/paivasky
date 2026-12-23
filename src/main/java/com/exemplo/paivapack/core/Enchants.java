package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Que encantamentos cada tipo de item aceita. Dados do NotEnoughUpdates-REPO (MIT). */
public final class Enchants {
    private record Data(Map<String, List<String>> items, List<List<String>> pools) { }

    private static Data data;

    private Enchants() { }

    private static Data data() {
        if (data == null) {
            try (var in = new InputStreamReader(Enchants.class.getResourceAsStream("/assets/paivapack/dados/encantamentos.json"), StandardCharsets.UTF_8)) {
                data = new Gson().fromJson(in, Data.class);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return data;
    }

    /**
     * O que ainda cabe no item. De cada grupo que não combina entre si entra só um, e nenhum se já há um deles.
     * @param type a última linha da descrição sem a raridade, como "SWORD"
     */
    public static List<String> missing(String type, Set<String> has) {
        List<String> all = data().items.get(type.replace("DUNGEON ", ""));
        if (all == null || has.isEmpty()) return List.of();
        boolean ultimate = has.stream().anyMatch(h -> h.startsWith("ultimate_"));
        List<String> missing = new ArrayList<>();
        for (String name : all) {
            String id = name.toLowerCase(Locale.ROOT);
            if (has.contains(id) || id.startsWith("ultimate_")) continue;
            boolean taken = false;
            for (List<String> pool : data().pools) {
                if (!pool.contains(name)) continue;
                for (String other : pool) taken |= !other.equals(name) && (has.contains(other.toLowerCase(Locale.ROOT)) || missing.contains(other.toLowerCase(Locale.ROOT)));
            }
            if (!taken) missing.add(id);
        }
        if (!ultimate && all.stream().anyMatch(n -> n.startsWith("ultimate_"))) missing.add("ultimate");
        return missing;
    }
}
