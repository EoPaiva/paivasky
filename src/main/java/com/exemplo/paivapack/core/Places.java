package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lugares fixos do mapa: Fairy Souls (NotEnoughUpdates-REPO, MIT) e os caminhos da Mirrorverse (TylertheTurtled, no Skyblocker). */
public final class Places {
    public record Spot(int x, int y, int z) {
        public String key() { return x + "," + y + "," + z; }

        public double away(double px, double py, double pz) { return Math.sqrt((x + 0.5 - px) * (x + 0.5 - px) + (y + 0.5 - py) * (y + 0.5 - py) + (z + 0.5 - pz) * (z + 0.5 - pz)); }
    }

    private static Map<String, List<Spot>> souls;
    private static List<Spot> mirror = List.of();

    private Places() { }

    public static List<Spot> souls(String area) {
        load();
        return souls.getOrDefault(area, List.of());
    }

    public static List<Spot> mirror() {
        load();
        return mirror;
    }

    private static void load() {
        if (souls != null) return;
        try (var in = new InputStreamReader(Places.class.getResourceAsStream("/assets/paivapack/dados/lugares.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<String, List<Spot>> read = new HashMap<>();
            all.getAsJsonObject("almas").entrySet().forEach(e -> read.put(e.getKey(), spots(e.getValue().getAsJsonArray())));
            mirror = spots(all.getAsJsonArray("espelho"));
            souls = read;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<Spot> spots(JsonArray list) {
        List<Spot> spots = new ArrayList<>();
        list.forEach(p -> {
            JsonArray a = p.getAsJsonArray();
            spots.add(new Spot(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()));
        });
        return List.copyOf(spots);
    }
}
