package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.util.HashMap;
import java.util.Map;

/** O que já foi doado ao museu, pelo que o jogador viu nas páginas dele. */
public final class Museum {
    private static final Gson GSON = new Gson();
    private final Map<String, Boolean> items = new HashMap<>();

    /** Verdadeiro se mudou alguma coisa. */
    public boolean page(Map<String, Boolean> seen) {
        boolean changed = false;
        for (var e : seen.entrySet()) changed |= !e.getValue().equals(items.put(e.getKey(), e.getValue()));
        return changed;
    }

    /** Nulo se o jogador ainda não viu a página desse item. O nome pode ter reforja na frente e estrelas atrás. */
    public Boolean donated(String name) {
        String clean = name.replaceAll("[^\\p{L}\\d'\\- ]", "").strip();
        while (true) {
            Boolean known = items.get(clean);
            if (known != null) return known;
            int space = clean.indexOf(' ');
            if (space < 0) return null;
            clean = clean.substring(space + 1);
        }
    }

    public String toJson() { return GSON.toJson(items); }

    public static Museum fromJson(String json) {
        Museum museum = new Museum();
        try {
            Map<String, Boolean> saved = GSON.fromJson(json, new TypeToken<Map<String, Boolean>>() { }.getType());
            if (saved != null) saved.forEach((k, v) -> { if (v != null) museum.items.put(k, v); });
        } catch (JsonParseException e) {
            // Só uma lembrança: abrir o museu de novo refaz
        }
        return museum;
    }
}
