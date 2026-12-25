package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Percebe quando dois do time gastam tempo na mesma sala pequena, que um só daria conta. */
public final class SameRoom {
    /** Passar pela sala ou entrar junto não é dividir a sala. */
    static final long TOGETHER = 12_000;
    /** Nas salas maiores cada um faz um lado. */
    private static final int SMALL = 2;
    private static final byte FAIRY = 82;

    private final Set<Cell> told = new HashSet<>();
    private DungeonGrid.Room room;
    private String mate = "";
    private long since;

    /** @param where o quadrado de cada um, pelo nome  @return quem está na sala do jogador há tempo demais, uma vez por sala, ou nulo */
    public String look(DungeonGrid grid, Map<String, Cell> where, String me, long now) {
        Cell mine = where.get(me);
        DungeonGrid.Room here = mine == null ? null : grid.rooms().stream().filter(r -> r.cells().contains(mine)).findFirst().orElse(null);
        String who = here == null || !counts(here) ? "" : where.entrySet().stream()
                .filter(e -> !e.getKey().equals(me) && here.cells().contains(e.getValue())).map(Map.Entry::getKey).sorted().findFirst().orElse("");
        if (who.isEmpty() || room == null || !room.cells().equals(here.cells()) || !who.equals(mate)) {
            room = who.isEmpty() ? null : here;
            mate = who;
            since = now;
            return null;
        }
        if (now - since < TOGETHER || here.cells().stream().anyMatch(told::contains)) return null;
        told.addAll(here.cells());
        return who;
    }

    private static boolean counts(DungeonGrid.Room r) {
        return r.cells().size() <= SMALL && r.mark() == Mark.NONE && r.color() != DungeonGrid.ENTRANCE && r.color() != DungeonGrid.BLOOD && r.color() != FAIRY && r.color() != DungeonGrid.UNKNOWN;
    }
}
