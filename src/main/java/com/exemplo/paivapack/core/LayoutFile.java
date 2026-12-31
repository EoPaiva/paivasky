package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Um layout como texto, para passar a outra pessoa. Só tem o visual: o que não é visual é ignorado ao ler, e nada aqui liga função nem manda comando. */
public final class LayoutFile {
    static final int VERSION = 1;
    private static final int LIMIT = 256 * 1024;
    private static final int PANELS = 400;
    private static final Gson GSON = new Gson();
    private static final Set<String> TOP = Set.of("paivasky", "version", "name", "state");
    private static final Set<String> INSIDE = Set.of("places", "looks", "hidden", "locked");

    /** @param unknown painéis que esta edição não tem, já fora do estado; @param ignored campos que não são de layout */
    public record Read(String name, HudState state, List<String> unknown, List<String> ignored) { }

    private LayoutFile() { }

    public static String write(String name, HudState state) {
        JsonObject o = new JsonObject();
        o.addProperty("paivasky", "layout");
        o.addProperty("version", VERSION);
        o.addProperty("name", name);
        o.add("state", GSON.toJsonTree(state));
        return GSON.toJson(o);
    }

    /** @throws IllegalArgumentException com o motivo, já no idioma do jogador */
    public static Read read(String text, Collection<String> known) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(t("Não há nada copiado.", "Nothing is copied."));
        if (text.length() > LIMIT) throw new IllegalArgumentException(t("Grande demais para ser um layout.", "Too big to be a layout."));
        try {
            JsonObject o = JsonParser.parseString(text).getAsJsonObject();
            if (!o.has("paivasky") || !o.get("paivasky").getAsString().equals("layout")) throw notOne();
            int version = o.get("version").getAsInt();
            if (version > VERSION) throw new IllegalArgumentException(t("Este layout é de uma versão mais nova do PaivaSky.", "This layout is from a newer PaivaSky."));
            if (version < 1) throw notOne();
            JsonObject inside = o.getAsJsonObject("state");
            List<String> ignored = new ArrayList<>();
            for (String k : o.keySet()) if (!TOP.contains(k)) ignored.add(k);
            for (String k : inside.keySet()) if (!INSIDE.contains(k)) ignored.add(k);
            HudState state = HudState.read(inside.toString());
            Set<String> all = state.panels();
            if (all.size() > PANELS) throw new IllegalArgumentException(t("Grande demais para ser um layout.", "Too big to be a layout."));
            Set<String> unknown = new TreeSet<>(all);
            unknown.removeAll(known);
            state.places.keySet().removeAll(unknown);
            state.looks.keySet().removeAll(unknown);
            state.hidden.removeAll(unknown);
            state.locked.removeAll(unknown);
            return new Read(Layouts.clean(o.has("name") ? o.get("name").getAsString() : ""), state, List.copyOf(unknown), ignored);
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException | NullPointerException | ClassCastException | NumberFormatException e) {
            throw notOne();
        }
    }

    private static IllegalArgumentException notOne() { return new IllegalArgumentException(t("O que está copiado não é um layout do PaivaSky.", "What is copied is not a PaivaSky layout.")); }
}
