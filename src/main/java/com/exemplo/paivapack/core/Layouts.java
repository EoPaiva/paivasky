package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Os layouts de painéis que o jogador guardou. O que está em uso mora nas opções de sempre; os outros esperam aqui. O Geral nunca some. */
public final class Layouts {
    public static final String GENERAL = "geral";
    public static final int MOST = 20;
    public static final int LONGEST = 24;

    /** Do mais específico para o mais amplo: o Safari vence a caçada, e a caçada vence a ilha. */
    public enum Activity {
        DUNGEON("Dungeons", "Dungeons"), KUUDRA("Kuudra", "Kuudra"), SAFARI("Critter Safari", "Critter Safari"), RIFT("Rift", "Rift"), SLAYER("Slayer", "Slayer"), HUNTING("Caçada", "Hunting"),
        FISHING("Pesca", "Fishing"), MINING("Mineração", "Mining"), FARMING("Fazenda", "Farming"), FORAGING("Florestas", "Foraging"), COMBAT("Combate", "Combat");

        private final String portuguese;
        private final String english;

        Activity(String portuguese, String english) {
            this.portuguese = portuguese;
            this.english = english;
        }

        public String label() { return t(portuguese, english); }
    }

    public static final class Layout {
        public String name = "";
        public Set<Activity> where = EnumSet.noneOf(Activity.class);
        /** Nulo só no Geral que nunca deixou de ser usado. */
        public HudState state;

        Layout() { }

        Layout(String name, HudState state) {
            this.name = clean(name);
            this.state = state;
        }

        public String label() { return name.isEmpty() ? t("Geral", "General") : name; }
    }

    private Layouts() { }

    static String clean(String name) {
        String s = name == null ? "" : name.replaceAll("[\\p{Cntrl}§]", "").strip();
        return s.length() > LONGEST ? s.substring(0, s.offsetByCodePoints(0, s.codePointCount(0, LONGEST))).strip() : s;
    }

    /** Deixa as opções sempre com o Geral e com um layout em uso que existe. */
    static void fix(Config c) {
        Map<String, Layout> all = new LinkedHashMap<>();
        Layout general = c.layouts == null ? null : c.layouts.get(GENERAL);
        all.put(GENERAL, general == null ? new Layout() : general);
        if (c.layouts != null) c.layouts.forEach((id, l) -> { if (id != null && l != null && (l.state != null || id.equals(c.layoutNow)) && all.size() < MOST) all.putIfAbsent(id, l); });
        Set<Activity> used = EnumSet.noneOf(Activity.class);
        all.forEach((id, l) -> {
            boolean first = id.equals(GENERAL);
            l.name = first ? "" : clean(l.name);
            if (!first && l.name.isEmpty()) l.name = "Layout " + id;
            Set<Activity> where = EnumSet.noneOf(Activity.class);
            if (l.where != null) l.where.stream().filter(Objects::nonNull).filter(a -> !first && used.add(a)).forEach(where::add);
            l.where = where;
            if (l.state != null) l.state.fix();
        });
        c.layouts = all;
        if (c.layoutNow == null || !all.containsKey(c.layoutNow)) c.layoutNow = GENERAL;
    }

    /** Guarda o que está em uso e põe outro no lugar. @return se mudou */
    public static boolean go(Config c, String id) {
        Layout next = c.layouts.get(id);
        if (next == null || id.equals(c.layoutNow)) return false;
        c.layouts.get(c.layoutNow).state = HudState.take(c);
        if (next.state != null) next.state.put(c);
        c.layoutNow = id;
        return true;
    }

    public static HudState state(Config c, String id) {
        Layout l = c.layouts.get(id);
        return id.equals(c.layoutNow) || l.state == null ? HudState.take(c) : l.state.copy();
    }

    /** @return o id do novo, ou nulo se já há muitos */
    public static String add(Config c, String name, HudState state) {
        if (c.layouts.size() >= MOST) return null;
        int n = 1;
        while (c.layouts.containsKey("l" + n)) n++;
        String wanted = clean(name).isEmpty() ? "Layout " + n : clean(name), free = wanted;
        for (int i = 2; taken(c, free); i++) free = clean(wanted.substring(0, Math.min(wanted.length(), LONGEST - 3)) + " " + i);
        c.layouts.put("l" + n, new Layout(free, state.copy()));
        return "l" + n;
    }

    private static boolean taken(Config c, String name) { return c.layouts.values().stream().anyMatch(l -> l.label().equalsIgnoreCase(name)); }

    public static void rename(Config c, String id, String name) {
        if (!id.equals(GENERAL) && !clean(name).isEmpty()) c.layouts.get(id).name = clean(name);
    }

    /** O Geral fica; apagar o que está em uso volta para ele. */
    public static void remove(Config c, String id) {
        if (id.equals(GENERAL)) return;
        if (id.equals(c.layoutNow)) go(c, GENERAL);
        c.layouts.remove(id);
    }

    /** Cada atividade usa um layout só. */
    public static void use(Config c, String id, Activity a, boolean on) {
        c.layouts.values().forEach(l -> l.where.remove(a));
        if (on && !id.equals(GENERAL)) c.layouts.get(id).where.add(a);
    }

    /** @param chosen o que o jogador fixou neste perfil, ou vazio para seguir a atividade */
    public static String pick(Config c, String chosen, List<Activity> now) {
        if (chosen != null && c.layouts.containsKey(chosen)) return chosen;
        for (Activity a : now) for (var e : c.layouts.entrySet()) if (e.getValue().where.contains(a)) return e.getKey();
        return GENERAL;
    }

    /** O que se faz agora, do mais específico para o mais amplo. */
    public static List<Activity> doing(String area, boolean slayer, boolean hunting, boolean fishing) {
        Set<Activity> all = EnumSet.noneOf(Activity.class);
        switch (area) {
            case "Catacombs" -> all.add(Activity.DUNGEON);
            case "Kuudra" -> all.add(Activity.KUUDRA);
            case "Critter Safari" -> {
                all.add(Activity.SAFARI);
                all.add(Activity.HUNTING);
            }
            case "The Rift" -> all.add(Activity.RIFT);
            case "Dwarven Mines", "Crystal Hollows", "Mineshaft", "Gold Mine", "Deep Caverns" -> all.add(Activity.MINING);
            case "Garden", "The Farming Islands", "The Barn", "Mushroom Desert" -> all.add(Activity.FARMING);
            case "The Park", "Galatea", "Moonglade Marsh", "Torrhus Canyon" -> all.add(Activity.FORAGING);
            case "Backwater Bayou", "Lotus Atoll" -> all.add(Activity.FISHING);
            case "Crimson Isle", "Spider's Den", "The End" -> all.add(Activity.COMBAT);
            default -> { }
        }
        if (slayer) all.add(Activity.SLAYER);
        if (hunting) all.add(Activity.HUNTING);
        if (fishing) all.add(Activity.FISHING);
        return new ArrayList<>(all);
    }
}
