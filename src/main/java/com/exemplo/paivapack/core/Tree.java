package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lê uma resposta da internet sem quebrar quando falta um pedaço: o que não veio vale zero, vazio ou falso. */
public record Tree(JsonElement json) {
    public static final Tree NOTHING = new Tree(JsonNull.INSTANCE);

    public static Tree parse(String text) { return new Tree(JsonParser.parseString(text)); }

    /** @param path nomes separados por ponto */
    public Tree at(String path) {
        if (path.isEmpty()) return this;
        JsonElement now = json;
        for (String name : path.split("\\.")) {
            if (!(now instanceof JsonObject o) || !o.has(name)) return NOTHING;
            now = o.get(name);
        }
        return new Tree(now);
    }

    /** Uma cópia rasa deste grupo com mais um pedaço. */
    public Tree with(String name, Tree more) {
        JsonObject all = new JsonObject();
        if (json instanceof JsonObject o) o.entrySet().forEach(e -> all.add(e.getKey(), e.getValue()));
        all.add(name, more.json);
        return new Tree(all);
    }

    public boolean exists() { return !json.isJsonNull(); }

    public double number(String path) {
        JsonElement e = at(path).json;
        try {
            return e.isJsonPrimitive() ? e.getAsDouble() : 0;
        } catch (NumberFormatException wrong) {
            return 0;
        }
    }

    public long whole(String path) { return (long) number(path); }

    public String text(String path) {
        JsonElement e = at(path).json;
        return e.isJsonPrimitive() ? e.getAsString() : "";
    }

    public boolean yes(String path) {
        JsonElement e = at(path).json;
        return e.isJsonPrimitive() && e.getAsBoolean();
    }

    public List<Tree> list(String path) {
        List<Tree> all = new ArrayList<>();
        if (at(path).json instanceof JsonArray a) a.forEach(e -> all.add(new Tree(e)));
        return all;
    }

    public Map<String, Tree> children(String path) {
        Map<String, Tree> all = new LinkedHashMap<>();
        if (at(path).json instanceof JsonObject o) o.entrySet().forEach(e -> all.put(e.getKey(), new Tree(e.getValue())));
        return all;
    }

    /** O próprio valor, quando este pedaço é só um número. */
    public double number() { return json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber() ? json.getAsDouble() : 0; }

    public String text() { return json.isJsonPrimitive() ? json.getAsString() : ""; }
}
