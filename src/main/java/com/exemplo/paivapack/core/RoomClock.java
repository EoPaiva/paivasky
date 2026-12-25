package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Quanto tempo o jogador ficou em cada sala da corrida. Voltar a uma sala soma ao tempo dela. */
public final class RoomClock {
    private static final class Stay {
        long time;
        int found;
        int total;
    }

    /** Menos que isto foi só passagem. */
    private static final long PASSING = 3000;
    private final Map<String, Stay> stays = new LinkedHashMap<>();
    private String here;
    private long since;

    /** @param room a sala de agora, ou nulo no corredor e no boss */
    public void at(String room, long now) {
        if (here != null) stays.get(here).time += now - since;
        here = room;
        since = now;
        if (room != null) stays.computeIfAbsent(room, r -> new Stay());
    }

    public void secrets(int found, int total) {
        if (here == null) return;
        Stay s = stays.get(here);
        s.found = Math.max(s.found, found);
        s.total = total;
    }

    /** Há quanto tempo ele está nesta sala, somando as outras passagens. */
    public long time() { return here == null ? 0 : stays.get(here).time; }

    public List<RunLog.Visit> visits() {
        List<RunLog.Visit> all = new ArrayList<>();
        stays.forEach((room, s) -> { if (s.time >= PASSING) all.add(new RunLog.Visit(room, s.time, s.found, s.total)); });
        return all;
    }

    public void clear() {
        stays.clear();
        here = null;
    }
}
