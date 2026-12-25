package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Percebe quando a sala em que o jogador está fica limpa, e quando todos os secrets dela foram achados.
 * O sinal do mapa demora: antes dele valem o texto dos secrets e a soma de salas limpas junto com o fim dos mobs com estrela.
 */
public final class RoomProgress {
    public enum News { CLEARED, SECRETS }

    /** @param room a sala de que se fala, que pode não ser mais a do jogador */
    public record Told(News news, DungeonGrid.Room room) { }

    /** O mapa demora a mudar: quem acabou de sair da sala ainda quer saber. */
    private static final long LATE = 6000;
    /** Ao trocar de sala, o texto da anterior ainda fica um pouco na barra. */
    private static final long STALE = 2500;
    /** A soma de salas limpas muda logo depois do último mob com estrela cair. */
    private static final long NEAR = 3000;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private final Map<Cell, Long> visited = new HashMap<>();
    private final Map<Cell, Mark> marks = new HashMap<>();
    private final Set<Cell> found = new HashSet<>();
    private final Set<Cell> cleared = new HashSet<>();
    private Cell room;
    private long since;
    private String stale = "";
    private int percent = -1;
    private long rose = NEVER;
    private boolean stars;
    private long fell = NEVER;

    public void clear() {
        visited.clear();
        marks.clear();
        found.clear();
        cleared.clear();
        room = null;
        stale = "";
        percent = -1;
        rose = fell = NEVER;
        stars = false;
    }

    private static DungeonGrid.Room room(DungeonGrid grid, Cell here) {
        for (DungeonGrid.Room r : grid.rooms()) if (r.cells().contains(here)) return r;
        return null;
    }

    private void enter(DungeonGrid.Room r, String secrets, long now) {
        Cell id = r.cells().getFirst();
        if (id.equals(room)) return;
        // A mesma sala, que o mapa mostrou maior: não é uma entrada
        boolean same = room != null && r.cells().contains(room);
        room = id;
        if (same) return;
        since = now;
        stale = secrets;
        stars = false;
        fell = NEVER;
    }

    /** @param here o quadrado em que o jogador está */
    public Told map(DungeonGrid grid, Cell here, long now) {
        visited.put(here, now);
        Told news = null;
        for (DungeonGrid.Room r : grid.rooms()) {
            for (Cell c : r.cells()) {
                Mark before = marks.put(c, r.mark());
                if (before == null || before == r.mark() || now - visited.getOrDefault(c, -LATE - 1) > LATE) continue;
                if (r.mark() == Mark.PERFECT) news = once(found, r) ? new Told(News.SECRETS, r) : news;
                else if (r.mark() == Mark.DONE && once(cleared, r) && news == null) news = new Told(News.CLEARED, r);
            }
        }
        return news;
    }

    /**
     * @param secrets o texto da tela, como "3/5", ou vazio
     * @param total   quantos a sala tem, ou zero se ela não foi reconhecida
     * @return SECRETS na hora em que o último é achado
     */
    public Told secrets(DungeonGrid grid, Cell here, String secrets, int total, long now) {
        DungeonGrid.Room r = room(grid, here);
        if (r == null) return null;
        enter(r, secrets, now);
        if (!secrets.equals(stale)) stale = "";
        else if (now - since < STALE) return null;
        int cut = secrets.indexOf('/');
        if (cut < 1 || secrets.startsWith("0/") || !secrets.substring(0, cut).equals(secrets.substring(cut + 1))) return null;
        if (total > 0 && !secrets.endsWith("/" + total)) return null;
        return r.mark() != Mark.PERFECT && once(found, r) ? new Told(News.SECRETS, r) : null;
    }

    /**
     * @param done  a porcentagem de salas limpas do placar, ou -1
     * @param alive quantos mobs com estrela estão vivos nesta sala
     * @return CLEARED se a soma subiu na hora em que o último deles caiu
     */
    public Told stars(DungeonGrid grid, Cell here, int done, int alive, long now) {
        if (percent >= 0 && done > percent) rose = now;
        if (done >= 0) percent = done;
        DungeonGrid.Room r = room(grid, here);
        if (r == null) return null;
        enter(r, "", now);
        if (alive > 0) {
            stars = true;
            fell = NEVER;
        } else if (stars && fell == NEVER) {
            fell = now;
        }
        if (r.mark() != Mark.NONE || fell == NEVER || rose == NEVER || Math.abs(rose - fell) > NEAR || !once(cleared, r)) return null;
        return new Told(News.CLEARED, r);
    }

    /** Todos os secrets desta sala já foram achados. */
    public boolean complete(DungeonGrid.Room r) { return r.mark() == Mark.PERFECT || r.cells().stream().anyMatch(found::contains); }

    public boolean clean(DungeonGrid.Room r) { return r.mark() == Mark.PERFECT || r.mark() == Mark.DONE || r.cells().stream().anyMatch(cleared::contains); }

    /** Uma vez por sala, seja qual for o sinal que chegou antes. */
    private static boolean once(Set<Cell> told, DungeonGrid.Room r) {
        boolean fresh = r.cells().stream().noneMatch(told::contains);
        told.addAll(r.cells());
        return fresh;
    }
}
