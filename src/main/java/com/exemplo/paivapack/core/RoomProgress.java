package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Percebe quando a sala em que o jogador está fica limpa, e quando todos os secrets dela foram achados. */
public final class RoomProgress {
    public enum News { CLEARED, SECRETS }

    /** O mapa demora a mudar: quem acabou de sair da sala ainda quer saber. */
    private static final long LATE = 6000;
    private final Map<Cell, Long> visited = new HashMap<>();
    private final Map<Cell, Mark> marks = new HashMap<>();
    private final Set<Cell> told = new HashSet<>();

    public void clear() {
        visited.clear();
        marks.clear();
        told.clear();
    }

    /** @param here o quadrado em que o jogador está */
    public News map(DungeonGrid grid, Cell here, long now) {
        visited.put(here, now);
        News news = null;
        for (DungeonGrid.Room r : grid.rooms()) {
            for (Cell c : r.cells()) {
                Mark before = marks.put(c, r.mark());
                if (before == null || before == r.mark() || now - visited.getOrDefault(c, -LATE - 1) > LATE) continue;
                if (r.mark() == Mark.PERFECT) news = tell(r) ? News.SECRETS : news;
                else if (r.mark() == Mark.DONE && news == null) news = News.CLEARED;
            }
        }
        return news;
    }

    /** @param secrets o texto da tela, como "3/5" @return SECRETS na hora em que o último é achado */
    public News secrets(DungeonGrid grid, Cell here, String secrets) {
        int cut = secrets.indexOf('/');
        if (cut < 1 || secrets.startsWith("0/") || !secrets.substring(0, cut).equals(secrets.substring(cut + 1))) return null;
        for (DungeonGrid.Room r : grid.rooms()) {
            if (r.cells().contains(here)) return r.mark() != Mark.PERFECT && tell(r) ? News.SECRETS : null;
        }
        return null;
    }

    /** Uma vez por sala, seja pelo texto ou pelo sinal verde do mapa. */
    private boolean tell(DungeonGrid.Room r) {
        boolean fresh = r.cells().stream().noneMatch(told::contains);
        told.addAll(r.cells());
        return fresh;
    }
}
