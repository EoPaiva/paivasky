package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** O que falta para voltar a ter o normal de uma dungeon, para pegar dos sacks. */
public final class Refill {
    public record Need(String id, long have, long missing) {
        public String command() { return "gfs " + id + " " + missing; }
    }

    private static final Map<String, Integer> USUAL = new LinkedHashMap<>();

    static {
        USUAL.put("ENDER_PEARL", 16);
        USUAL.put("SPIRIT_LEAP", 16);
        USUAL.put("SUPERBOOM_TNT", 64);
    }

    private Refill() { }

    /** Nulo se já tem o bastante. */
    public static Need need(String id, Map<String, Long> have) {
        long now = have.getOrDefault(id, 0L);
        long missing = USUAL.get(id) - now;
        return missing > 0 ? new Need(id, now, missing) : null;
    }

    public static List<Need> needs(Map<String, Long> have) { return USUAL.keySet().stream().map(id -> need(id, have)).filter(Objects::nonNull).toList(); }
}
