package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonData.Step;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** As rotas que o jogador gravou ou recebeu de um amigo. Elas valem no lugar das que vêm com o mod. */
public final class MyRoutes {
    public record Shared(String room, List<Step> steps) { }

    private static final Gson GSON = new Gson();
    private static final String START = "PaivaSky-rota:";
    /** Um código maior do que isto não é uma rota. */
    private static final int MOST_BYTES = 200_000;
    private static final int MOST_POINTS = 400;
    private static final Set<String> TYPES = Set.of("interact", "item", "bat", "exit");
    private final Map<String, List<Step>> all = new TreeMap<>();

    public static MyRoutes load(Path path) throws IOException {
        MyRoutes routes = new MyRoutes();
        if (!Files.exists(path)) return routes;
        try {
            Map<String, List<Step>> saved = GSON.fromJson(Files.readString(path), new TypeToken<Map<String, List<Step>>>() { }.getType());
            if (saved != null) saved.forEach((room, steps) -> { if (good(steps)) routes.all.put(room, steps); });
        } catch (JsonParseException e) {
            throw new IOException(e);
        }
        return routes;
    }

    public void save(Path path) throws IOException { SafeFile.write(path, GSON.toJson(all)); }

    /** Nulo se o jogador não tem uma rota dele nesta sala. */
    public List<Step> get(String room) { return all.get(room.toLowerCase(Locale.ROOT)); }

    public void put(String room, List<Step> steps) { all.put(room.toLowerCase(Locale.ROOT), List.copyOf(steps)); }

    public boolean remove(String room) { return all.remove(room.toLowerCase(Locale.ROOT)) != null; }

    /** Um texto para mandar a um amigo. */
    public static String share(String room, List<Step> steps) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream zip = new GZIPOutputStream(out)) {
            zip.write(GSON.toJson(new Shared(room, steps)).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e); // na memória não há o que falhar
        }
        return START + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Nulo se o texto não é uma rota inteira e bem formada: ele vem de fora. */
    public static Shared read(String text) {
        String code = text == null ? "" : text.strip();
        if (!code.startsWith(START) || code.length() > MOST_BYTES) return null;
        try (GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(START.length()))))) {
            byte[] plain = zip.readNBytes(MOST_BYTES + 1);
            if (plain.length > MOST_BYTES) return null;
            Shared shared = GSON.fromJson(new String(plain, StandardCharsets.UTF_8), Shared.class);
            return shared == null || shared.room == null || shared.room.length() > 60 || !good(shared.steps) ? null : shared;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static boolean good(List<Step> steps) {
        if (steps == null || steps.isEmpty() || steps.size() > RouteTape.MOST + 1) return false;
        for (Step s : steps) {
            if (s == null || s.type() == null || !TYPES.contains(s.type()) || !inside(s.at()) || s.pearl() != null) return false;
            for (int[][] list : new int[][][] {s.path(), s.ether(), s.mine(), s.use(), s.tnt()}) {
                if (list == null) continue;
                if (list.length == 0 || list.length > MOST_POINTS) return false;
                for (int[] p : list) if (!inside(p)) return false;
            }
        }
        return true;
    }

    private static boolean inside(int[] p) { return p != null && p.length == 3 && p[0] >= -8 && p[0] <= 136 && p[2] >= -8 && p[2] <= 136 && p[1] >= 0 && p[1] <= 256; }
}
