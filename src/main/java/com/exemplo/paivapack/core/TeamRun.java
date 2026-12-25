package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Quem fez cada sala: quem estava nela quando o sinal apareceu no mapa. */
public final class TeamRun {
    /** O que uma pessoa fez em uma corrida. */
    public static final class Part {
        public String name = "";
        public int color;
        /** Salas em que não havia mais ninguém. */
        public int alone;
        /** Salas feitas junto com outros. */
        public int shared;
        /** Menos que zero é não saber. */
        public int secrets = -1;
        /** O número é uma estimativa pelo mapa, não o do Hypixel. */
        public boolean guess;

        public int rooms() { return alone + shared; }

        /** "12 secrets", "~12 secrets" quando é estimativa, ou vazio. */
        public String found() { return secrets < 0 ? "" : (guess ? "~" : "") + secrets + (secrets == 1 ? " secret" : " secrets"); }

        /** "6 salas, 4 sem ajuda, 12 secrets". */
        public String story() {
            String text = rooms() + (rooms() == 1 ? t(" sala", " room") : t(" salas", " rooms"));
            if (alone > 0 && shared > 0) text += ", " + alone + t(" sem ajuda", " alone");
            if (secrets >= 0) text += ", " + found();
            return text;
        }
    }

    /** O sinal chega ao mapa um pouco depois do último mob, e quem fez já pode ter saído. */
    private static final long LEFT = 4000;
    private static final byte FAIRY = 82;

    private final Map<String, Part> parts = new LinkedHashMap<>();
    private final Map<String, Map<Cell, Long>> visits = new HashMap<>();
    private final Set<Cell> done = new HashSet<>();
    private boolean begun;

    /** @param where o quadrado de cada um, pelo nome */
    public void update(DungeonGrid grid, Map<String, Cell> where, long now) {
        where.forEach((name, cell) -> {
            part(name);
            visits.computeIfAbsent(name, k -> new HashMap<>()).put(cell, now);
        });
        for (DungeonGrid.Room r : grid.rooms()) {
            if (r.mark() != Mark.DONE && r.mark() != Mark.PERFECT || r.color() == DungeonGrid.ENTRANCE || r.color() == DungeonGrid.BLOOD || r.color() == FAIRY) continue;
            boolean known = r.cells().stream().anyMatch(done::contains);
            done.addAll(r.cells());
            if (!known && begun) credit(r, now); // o que já estava pronto na primeira olhada não se sabe de quem é
        }
        begun = true;
    }

    private void credit(DungeonGrid.Room r, long now) {
        List<String> here = new ArrayList<>();
        String last = null;
        long latest = -1;
        for (Map.Entry<String, Map<Cell, Long>> e : visits.entrySet()) {
            long at = r.cells().stream().mapToLong(c -> e.getValue().getOrDefault(c, -1L)).max().orElse(-1);
            if (at >= 0 && now - at <= LEFT) here.add(e.getKey());
            if (at > latest) {
                latest = at;
                last = e.getKey();
            }
        }
        if (here.isEmpty() && last != null) here.add(last);
        for (String name : here) {
            if (here.size() == 1) part(name).alone++;
            else part(name).shared++;
        }
    }

    public Part part(String name) {
        return parts.computeIfAbsent(name, k -> {
            Part p = new Part();
            p.name = name;
            return p;
        });
    }

    public List<Part> parts() { return List.copyOf(parts.values()); }

    /** Em uma linha, para o chat da party. */
    public static String line(List<Part> team) {
        return String.join(" | ", team.stream().map(p -> p.name + ": " + p.rooms() + t(" salas", " rooms") + (p.secrets < 0 ? "" : ", " + p.found())).toList());
    }
}
