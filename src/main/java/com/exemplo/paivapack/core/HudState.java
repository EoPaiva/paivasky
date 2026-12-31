package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Só o visual dos painéis: lugar, aparência, quem está oculto e quem está travado. */
public final class HudState {
    private static final Gson GSON = new Gson();

    Map<String, Place> places = new TreeMap<>();
    Map<String, PanelLook> looks = new TreeMap<>();
    Set<String> hidden = new TreeSet<>();
    Set<String> locked = new TreeSet<>();

    /** Uma cópia do que está em uso. */
    public static HudState take(Config c) { return read(of(c)); }

    /** O mesmo como texto: igual quer dizer que nada mudou. */
    public static String of(Config c) {
        HudState s = new HudState();
        s.places.putAll(c.panels);
        c.looks.forEach((id, look) -> { if (!look.plain()) s.looks.put(id, look); });
        s.hidden.addAll(c.hiddenPanels);
        s.locked.addAll(c.lockedPanels);
        return GSON.toJson(s);
    }

    public static void back(Config c, String state) { read(state).put(c); }

    static HudState read(String text) { return GSON.fromJson(text, HudState.class).fix(); }

    /**
     * Uma cópia para mandar a outra pessoa. O nome de uma linha pode ser o de um jogador, como no painel do grupo: só saem os que o mod escreve.
     *
     * @param rows os nomes de linha fixos de cada painel
     */
    public HudState shared(Map<String, Set<String>> rows) {
        HudState s = copy();
        s.looks.forEach((id, look) -> look.keep(rows.getOrDefault(id, Set.of())));
        return s;
    }

    HudState copy() { return read(GSON.toJson(this)); }

    /** Passa a valer. As opções ficam com uma cópia: mexer nelas não muda o que está guardado aqui. */
    public void put(Config c) {
        HudState s = copy();
        c.panels = new LinkedHashMap<>(s.places);
        c.looks = new LinkedHashMap<>(s.looks);
        c.hiddenPanels = new LinkedHashSet<>(s.hidden);
        c.lockedPanels = new LinkedHashSet<>(s.locked);
    }

    /** Um arquivo editado à mão ou de outra pessoa pode ter qualquer coisa. */
    HudState fix() {
        if (places == null) places = new TreeMap<>();
        if (looks == null) looks = new TreeMap<>();
        if (hidden == null) hidden = new TreeSet<>();
        if (locked == null) locked = new TreeSet<>();
        places.values().removeIf(Objects::isNull);
        looks.values().removeIf(Objects::isNull);
        places.values().forEach(Place::fix);
        looks.values().forEach(PanelLook::fix);
        return this;
    }

    /** Todos os painéis de que ele fala. */
    Set<String> panels() {
        Set<String> all = new TreeSet<>(places.keySet());
        all.addAll(looks.keySet());
        all.addAll(hidden);
        all.addAll(locked);
        return all;
    }

    /** Tudo sobre um painel, para comparar. */
    private String one(String id) { return GSON.toJson(new Object[] {places.get(id), looks.get(id), hidden.contains(id), locked.contains(id)}); }

    /** Quais painéis ficariam diferentes. */
    public Set<String> differs(HudState other) {
        Set<String> all = new TreeSet<>(panels());
        all.addAll(other.panels());
        all.removeIf(id -> one(id).equals(other.one(id)));
        return all;
    }
}
