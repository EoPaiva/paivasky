package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Para quem dá para pular, sempre na mesma ordem durante a corrida: por classe e depois por nome. */
public final class LeapList {
    public record Head(int slot, String title) { }

    /** @param role vazio para quem morreu, que o Tab mostra sem classe */
    public record Mate(int slot, String name, String role) {
        public boolean dead() { return role.isEmpty(); }
    }

    public static final int MOST = 4;

    private LeapList() { }

    /** @param classes a classe de cada jogador vivo; vazio quando o Tab ainda não chegou */
    public static List<Mate> of(List<Head> heads, Map<String, String> classes) {
        List<Mate> all = new ArrayList<>();
        for (Head h : heads) {
            String name = h.title.strip().replaceFirst("^\\[[^]]*] ", "");
            if (!name.matches("\\w{1,16}")) continue;
            all.add(new Mate(h.slot, name, classes.isEmpty() ? "?" : classes.getOrDefault(name, "")));
        }
        all.sort(Comparator.comparing((Mate m) -> m.dead() ? "~" : m.role).thenComparing(Mate::name));
        return List.copyOf(all.subList(0, Math.min(MOST, all.size())));
    }
}
