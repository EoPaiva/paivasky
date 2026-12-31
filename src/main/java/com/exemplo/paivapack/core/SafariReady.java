package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Avisa quando um recurso fica completo, uma vez por partida. O que já estava pronto ao chegar no bioma não avisa. */
public final class SafariReady {
    public enum Thing {
        FOOD(Biome.FOREST), GEMS(Biome.CAVERN), LAKE(Biome.ICY), COINS(Biome.HAUNTED), INCENSE(Biome.HAUNTED);

        final Biome biome;

        Thing(Biome biome) { this.biome = biome; }
    }

    private final Map<Thing, Boolean> before = new EnumMap<>(Thing.class);
    private final Set<Thing> told = EnumSet.noneOf(Thing.class);
    private Biome where;

    public List<Thing> read(Biome here, Set<Thing> ready) {
        List<Thing> now = ready.stream().filter(t -> t.biome == here && where == here && Boolean.FALSE.equals(before.get(t)) && !told.contains(t)).sorted().toList();
        told.addAll(ready);
        for (Thing t : Thing.values()) before.put(t, ready.contains(t));
        where = here;
        return now;
    }

    public void clear() {
        before.clear();
        told.clear();
        where = null;
    }
}
