package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Um recado preso a um bloco de uma sala. Vale para qualquer lado em que a sala esteja virada. */
public record RoomNote(int x, int y, int z, String text) {
    /** Um lote de notas que um amigo mandou. */
    private record Pack(String room, List<RoomNote> notes) { }

    public static final int LONGEST = 60;
    private static final int MOST = 40;
    private static final int LARGEST = 20_000;
    private static final String MARK = "PSN1:";
    private static final Gson GSON = new Gson();

    /** Troca a que já estava no mesmo bloco. */
    public static void put(Map<String, List<RoomNote>> all, String room, RoomNote note) {
        List<RoomNote> here = new ArrayList<>(all.getOrDefault(room, List.of()));
        here.removeIf(n -> n.x == note.x && n.y == note.y && n.z == note.z);
        if (here.size() < MOST) here.add(note);
        all.put(room, here);
    }

    /** Um texto para colar em qualquer conversa. */
    public static String share(String room, List<RoomNote> notes) {
        return MARK + Base64.getEncoder().encodeToString(GSON.toJson(new Pack(room, notes)).getBytes(StandardCharsets.UTF_8));
    }

    /** @return a sala e as notas dela, ou vazio se o texto não é um código nosso */
    public static Map<String, List<RoomNote>> read(String code) {
        String text = code.strip();
        if (!text.startsWith(MARK) || text.length() > LARGEST) return Map.of();
        try {
            Pack p = GSON.fromJson(new String(Base64.getDecoder().decode(text.substring(MARK.length())), StandardCharsets.UTF_8), Pack.class);
            if (p == null || p.room == null || p.notes == null || p.room.length() > LONGEST) return Map.of();
            Map<String, List<RoomNote>> all = new LinkedHashMap<>();
            for (RoomNote n : p.notes) if (n != null && n.valid()) put(all, p.room, n);
            return all;
        } catch (JsonParseException | IllegalArgumentException e) {
            return Map.of();
        }
    }

    public boolean valid() { return text != null && !text.isBlank() && text.length() <= LONGEST && text.chars().noneMatch(c -> c < ' ' || c == '§'); }
}
