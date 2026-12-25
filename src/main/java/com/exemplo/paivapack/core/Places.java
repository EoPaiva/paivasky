package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lugares fixos do mapa: Fairy Souls (NotEnoughUpdates-REPO, MIT), Enigma Souls e relíquias (SkyHanni-REPO, MIT) e os caminhos da
 * Mirrorverse (TylertheTurtled, no Skyblocker, LGPL-3.0).
 */
public final class Places {
    public record Spot(int x, int y, int z) {
        public String key() { return x + "," + y + "," + z; }

        public double away(double px, double py, double pz) { return Math.sqrt((x + 0.5 - px) * (x + 0.5 - px) + (y + 0.5 - py) * (y + 0.5 - py) + (z + 0.5 - pz) * (z + 0.5 - pz)); }
    }

    public record Npc(String area, String name, Spot at) { }

    private static Map<String, List<Spot>> souls;
    private static List<Spot> mirror = List.of();
    private static List<Spot> relics = List.of();
    private static List<Spot> enigmas = List.of();
    private static List<Npc> npcs;

    /** Quanto um lugar pode mudar de uma versão para outra e ainda ser o mesmo. Os mais próximos entre si ficam a 6 blocos. */
    private static final double SAME = 5;

    private Places() { }

    /** @param found as chaves já anotadas, que podem ser de uma versão com o lugar um pouco diferente */
    public static boolean taken(Collection<String> found, Spot spot) {
        if (found.contains(spot.key())) return true;
        for (String key : found) {
            String[] p = key.split(",");
            if (p.length == 3 && spot.away(Integer.parseInt(p[0]) + 0.5, Integer.parseInt(p[1]) + 0.5, Integer.parseInt(p[2]) + 0.5) <= SAME) return true;
        }
        return false;
    }

    public static List<Spot> souls(String area) {
        load();
        return souls.getOrDefault(area, List.of());
    }

    public static List<Spot> mirror() {
        load();
        return mirror;
    }

    /** As 28 relíquias do Spider's Den. */
    public static List<Spot> relics() {
        load();
        return relics;
    }

    public static List<Spot> enigmas() {
        load();
        return enigmas;
    }

    public static List<Npc> npcs() {
        if (npcs == null) {
            try (var in = Places.class.getResourceAsStream("/assets/paivapack/dados/npcs.txt")) {
                npcs = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.startsWith("#") && !l.isBlank()).map(l -> {
                    String[] p = l.split("\\|");
                    return new Npc(p[0], p[1], new Spot(Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4])));
                }).toList();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return npcs;
    }

    /**
     * O NPC que alguém quis dizer: o nome igual vale mais que o começo, e o começo mais que o meio. Entre iguais, o desta ilha e o mais perto.
     * @return nulo se nenhum tem esse nome
     */
    public static Npc npc(String query, String area, double x, double y, double z) {
        String wanted = plain(query);
        if (wanted.isEmpty()) return null;
        return npcs().stream().filter(n -> plain(n.name).contains(wanted)).min(Comparator
                .comparingInt((Npc n) -> plain(n.name).equals(wanted) ? 0 : plain(n.name).startsWith(wanted) ? 1 : 2)
                .thenComparing(n -> !n.area.equals(area)).thenComparingDouble(n -> n.at.away(x, y, z))).orElse(null);
    }

    private static String plain(String text) { return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\d]+", " ").strip(); }

    private static void load() {
        if (souls != null) return;
        try (var in = new InputStreamReader(Places.class.getResourceAsStream("/assets/paivapack/dados/lugares.json"), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            Map<String, List<Spot>> read = new HashMap<>();
            all.getAsJsonObject("almas").entrySet().forEach(e -> read.put(e.getKey(), spots(e.getValue().getAsJsonArray())));
            mirror = spots(all.getAsJsonArray("espelho"));
            relics = spots(all.getAsJsonArray("reliquias"));
            enigmas = spots(all.getAsJsonArray("enigma"));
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
