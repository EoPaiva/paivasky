package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.Map;

/** O que sumiu do inventário ao morrer. Só vale depois de renascer e de o inventário parar de mudar: morrer nem sempre leva os itens. */
public final class DeathLoss {
    static final long STILL = 1_000;

    private Map<String, Integer> before = Map.of();
    private Map<String, Integer> death;
    /** Nulo até a primeira leitura depois de renascer: um inventário que ainda não chegou também é vazio. */
    private Map<String, Integer> last;
    private long since;

    /** @param bag quantos há de cada item @return o que se perdeu, uma vez por morte */
    public Map<String, Integer> read(boolean alive, Map<String, Integer> bag, long now) {
        if (!alive) {
            if (death == null) death = before;
            last = null;
            return Map.of();
        }
        if (death == null) {
            before = Map.copyOf(bag);
            return Map.of();
        }
        if (!bag.equals(last)) {
            last = Map.copyOf(bag);
            since = now;
            return Map.of();
        }
        if (now - since < STILL) return Map.of();
        Map<String, Integer> lost = new HashMap<>();
        death.forEach((name, n) -> { if (n > bag.getOrDefault(name, 0)) lost.put(name, n - bag.getOrDefault(name, 0)); });
        death = null;
        before = Map.copyOf(bag);
        return lost;
    }
}
