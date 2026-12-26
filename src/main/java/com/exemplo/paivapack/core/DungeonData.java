package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Salas, rotas e secrets. Os dados são do projeto SecretRoutes (GPL-3.0); veja ferramentas/dados.py. */
public final class DungeonData {
    public record Room(String name, int[] cores, int secrets) { }

    /** Um trecho da rota, do secret anterior até {@code at}. As listas podem ser nulas. */
    public record Step(int[][] path, int[][] ether, int[][] mine, int[][] use, int[][] tnt, double[][] pearl, String type, int[] at) { }

    /** @param group um bit para cada número que o secret tem na lista da sala: a alavanca tem os mesmos do que ela abre */
    public record Secret(String kind, int x, int y, int z, int group) {
        public Secret(String kind, int x, int y, int z) { this(kind, x, y, z, 0); }
    }

    private record File(List<Room> rooms, Map<String, List<List<Step>>> routes, Map<String, List<List<Object>>> secrets) { }

    private final File file;
    private final Map<Integer, List<Room>> byCore = new HashMap<>();
    private final Map<String, Room> byName = new HashMap<>();

    private DungeonData(File file) {
        this.file = file;
        for (Room r : file.rooms) byName.put(r.name, r);
        for (Room r : file.rooms) for (int core : r.cores) byCore.computeIfAbsent(core, c -> new java.util.ArrayList<>()).add(r);
    }

    public static DungeonData load() {
        try (Reader in = new InputStreamReader(
                DungeonData.class.getResourceAsStream("/assets/paivapack/dados/dungeon.json"), StandardCharsets.UTF_8)) {
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static DungeonData load(Reader in) { return new DungeonData(new Gson().fromJson(in, File.class)); }

    public List<Room> rooms() { return file.rooms; }

    /** Quantos secrets tem a sala deste nome. */
    public int count(String name) {
        Room r = byName.get(name);
        return r == null ? 0 : r.secrets;
    }

    /** As salas que têm essa coluna no centro: quase sempre uma, ou nenhuma. */
    public List<Room> byCore(int core) { return byCore.getOrDefault(core, List.of()); }

    public List<List<Step>> routes(String room) { return file.routes.getOrDefault(room.toLowerCase(Locale.ROOT), List.of()); }

    public List<Secret> secrets(String room) {
        return file.secrets.getOrDefault(room.toLowerCase(Locale.ROOT), List.of()).stream()
                .map(s -> new Secret((String) s.get(0), number(s.get(1)), number(s.get(2)), number(s.get(3)), s.size() > 4 ? number(s.get(4)) : 0)).toList();
    }

    private static int number(Object value) { return ((Number) value).intValue(); }

    /** Algumas salas têm uma rota para cada porta. */
    public static List<Step> nearest(List<List<Step>> routes, double x, double y, double z) {
        List<Step> best = null;
        double least = Double.MAX_VALUE;
        for (List<Step> route : routes) {
            if (route.isEmpty()) continue;
            Step first = route.getFirst();
            int[] p = first.path == null || first.path.length == 0 ? first.at : first.path[0];
            double d = Math.pow(p[0] - x, 2) + Math.pow(p[1] - y, 2) + Math.pow(p[2] - z, 2);
            if (d < least) {
                least = d;
                best = route;
            }
        }
        return best;
    }
}
