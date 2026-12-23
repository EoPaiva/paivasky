package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** De quem são os bosses de slayer à vista. Cada boss tem uma placa "Spawned by: nome". */
public final class BossOwners {
    private static final Pattern SIGN = Pattern.compile("Spawned by: (?:\\[[^]]+] )?(\\w{1,16})");
    /** Sem ver a placa por esse tempo, a próxima é de outro boss. */
    private static final long FORGET = 15_000;

    private final Map<String, Long> lastSeen = new HashMap<>();

    /** Nulo se não for a placa de um boss. */
    public static String owner(String sign) {
        Matcher m = SIGN.matcher(sign.replaceAll("§.", ""));
        return m.find() ? m.group(1) : null;
    }

    /** Anota que o boss está à vista e diz se ele é novo. */
    public boolean seen(String owner, long now) {
        Long before = lastSeen.put(owner, now);
        return before == null || now - before > FORGET;
    }

    public void reset() { lastSeen.clear(); }
}
