package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Onde cada coisa foi vista pela última vez. O lugar é o daquela hora: depois que ela some, nada aqui a acompanha. */
public final class Sightings<K> {
    /** @param at quando foi vista, em milissegundos */
    public record Mark(double x, double y, double z, int color, long at) {
        /** De 1, recém-perdida, até 0. */
        public float left(long now) { return Math.clamp(1 - (now - at) / (float) KEEP, 0, 1); }
    }

    /** Um mob que passa atrás de uma coluna não merece marca. */
    static final long WAIT = 600;
    static final long KEEP = 8000;
    /** Quem chegou no lugar já sabe se ele está ali. */
    static final double REACHED = 3;

    private final Map<K, Mark> all = new LinkedHashMap<>();

    public void see(K key, Mark mark) { all.put(key, mark); }

    public void clear() { all.clear(); }

    public Iterable<K> keys() { return List.copyOf(all.keySet()); }

    public void forget(K key) { all.remove(key); }

    /** Tira as marcas velhas e as dos lugares em que o jogador já chegou. */
    public void clean(long now, double x, double y, double z) {
        all.values().removeIf(m -> now - m.at > KEEP || now - m.at >= WAIT
                && (m.x - x) * (m.x - x) + (m.y - y) * (m.y - y) + (m.z - z) * (m.z - z) < REACHED * REACHED);
    }

    /** As que sumiram há pouco. */
    public List<Mark> lost(long now) { return all.values().stream().filter(m -> now - m.at >= WAIT && now - m.at <= KEEP).toList(); }
}
