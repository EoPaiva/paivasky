package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Estima quantos secrets cada um achou, sem perguntar a ninguém. O Tab só diz o total do time; o contador da sala diz se foi onde o jogador
 * está; o mapa diz quem estava em sala que ainda tinha secret. Quando pode ter sido mais de um, a conta é dividida entre eles.
 */
public final class SecretShare {
    private static final byte FAIRY = 82;
    /** Ao trocar de sala, o contador da anterior ainda fica um pouco na tela. */
    private static final long STALE = 2500;
    /** O total do time e o contador da sala não mudam juntos: espera um pelo outro. */
    private static final long SETTLE = 4000;

    /** Secrets que o time achou e ainda não têm dono. */
    private static final class Rise {
        private int count;
        private final long at;
        /** Quem pode ter sido, e em que quadrado estava. */
        private final Map<String, Cell> maybe;

        private Rise(int count, long at, Map<String, Cell> maybe) {
            this.count = count;
            this.at = at;
            this.maybe = maybe;
        }
    }

    private final Map<String, Double> found = new LinkedHashMap<>();
    private final Map<Cell, Long> perfect = new HashMap<>();
    /** Salas completas cujo último secret já tem dono. */
    private final Set<Cell> closed = new HashSet<>();
    private final List<Rise> open = new ArrayList<>();
    private int total = -1;
    /** Achados na sala do jogador que o total do time ainda não mostrou. */
    private int ahead;
    private Cell room;
    private long since;
    private String stale = "";
    private int shown = -1;
    /** Alguma vez havia mais gente na sala: o número de quem joga deixa de ser certo. */
    private boolean doubt;
    private boolean counted;

    /**
     * @param where o quadrado de cada um, pelo nome, com o jogador
     * @param bar   o contador da sala do jogador, como "3/5", ou vazio
     * @param team  o total do time que o Tab mostra, ou -1 se ele não mostra
     */
    public void update(DungeonGrid grid, Map<String, Cell> where, String me, String bar, int team, long now) {
        for (String name : where.keySet()) found.putIfAbsent(name, 0.0);
        for (DungeonGrid.Room r : grid.rooms()) if (r.mark() == Mark.PERFECT) for (Cell c : r.cells()) perfect.putIfAbsent(c, now);
        DungeonGrid.Room mine = room(grid, where.get(me));
        if (team >= 0) {
            if (total < 0) ahead = 0;
            if (total >= 0 && team > total) rise(team - total, grid, where, me, mine, now);
            total = Math.max(total, team);
        }
        here(mine, where, bar, now);
        for (Iterator<Rise> i = open.iterator(); i.hasNext();) {
            Rise r = i.next();
            if (r.count > 0 && now - r.at < SETTLE) continue;
            settle(r);
            i.remove();
        }
    }

    private void rise(int count, DungeonGrid grid, Map<String, Cell> where, String me, DungeonGrid.Room mine, long now) {
        int known = Math.min(count, ahead);
        ahead -= known;
        if (count == known) return;
        Map<String, Cell> maybe = new LinkedHashMap<>();
        Map<String, Cell> away = new LinkedHashMap<>();
        for (Map.Entry<String, Cell> e : where.entrySet()) {
            DungeonGrid.Room r = room(grid, e.getValue());
            if (e.getKey().equals(me) || r != null && r == mine) continue; // o contador da sala diria
            away.put(e.getKey(), e.getValue());
            if (r != null && hides(r, now)) maybe.put(e.getKey(), e.getValue());
        }
        if (away.isEmpty() && where.size() > 1) doubt = true;
        open.add(new Rise(count - known, now, maybe.isEmpty() ? away.isEmpty() ? new LinkedHashMap<>(where) : away : maybe));
    }

    /** Se uma sala ficou completa nessa hora, o último secret dela é de quem estava lá. */
    private void settle(Rise r) {
        if (r.count == 0) return;
        Map<String, Cell> last = new LinkedHashMap<>();
        r.maybe.forEach((name, cell) -> {
            Long when = perfect.get(cell);
            if (when != null && Math.abs(when - r.at) <= SETTLE && !closed.contains(cell)) last.put(name, cell);
        });
        int sure = last.isEmpty() ? 0 : 1;
        split(last.keySet(), sure);
        closed.addAll(last.values());
        split(r.maybe.keySet(), r.count - sure);
    }

    /** O contador da sala do jogador: quando sobe, foi alguém que está nela. */
    private void here(DungeonGrid.Room mine, Map<String, Cell> where, String bar, long now) {
        if (mine == null) return;
        if (room == null || !mine.cells().contains(room)) {
            room = mine.cells().getFirst();
            since = now;
            stale = bar;
            shown = -1;
        }
        if (!bar.equals(stale)) stale = "";
        else if (now - since < STALE) return;
        int cut = bar.indexOf('/');
        if (cut < 1) return;
        int count = (int) Digits.whole(bar.substring(0, cut));
        counted = true;
        int more = shown < 0 ? 0 : count - shown;
        shown = count;
        if (more <= 0) return;
        Set<String> with = new LinkedHashSet<>();
        where.forEach((name, cell) -> { if (mine.cells().contains(cell)) with.add(name); });
        if (with.size() > 1) doubt = true;
        split(with, more);
        for (Rise r : open) {
            int same = Math.min(more, r.count);
            r.count -= same;
            more -= same;
        }
        ahead += more;
    }

    /** Ainda podia ter secret nela. */
    private boolean hides(DungeonGrid.Room r, long now) {
        if (r.color() == DungeonGrid.ENTRANCE || r.color() == DungeonGrid.BLOOD || r.color() == FAIRY) return false;
        return r.cells().stream().noneMatch(c -> perfect.getOrDefault(c, now) < now - SETTLE);
    }

    private static DungeonGrid.Room room(DungeonGrid grid, Cell at) {
        for (DungeonGrid.Room r : grid.rooms()) if (r.cells().contains(at)) return r;
        return null;
    }

    private void split(Set<String> names, int count) { if (count > 0) for (String name : names) found.merge(name, (double) count / names.size(), Double::sum); }

    /** Quantos quem joga já achou, ou -1 se ainda não se sabe. */
    public int mine(String me) { return total < 0 && !counted ? -1 : (int) Math.round(found.getOrDefault(me, 0.0)); }

    /** O número de quem joga veio só do contador da sala, sem ninguém junto. */
    public boolean sure() { return counted && !doubt; }

    /** @param me quem joga: sem o total do time, só o dele se sabe. A soma bate com o que foi visto. */
    public Map<String, Integer> result(String me) {
        open.forEach(this::settle);
        open.clear();
        if (total < 0) return counted ? Map.of(me, (int) Math.round(found.getOrDefault(me, 0.0))) : Map.of();
        Map<String, Integer> all = new LinkedHashMap<>();
        found.forEach((name, n) -> all.put(name, (int) (n + 1e-6)));
        int left = (int) Math.round(found.values().stream().mapToDouble(n -> n).sum()) - all.values().stream().mapToInt(n -> n).sum();
        found.entrySet().stream().sorted(Comparator.comparingDouble(e -> all.get(e.getKey()) - e.getValue())).limit(left).forEach(e -> all.merge(e.getKey(), 1, Integer::sum));
        return all;
    }
}
