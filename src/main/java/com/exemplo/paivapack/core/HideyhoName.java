package com.exemplo.paivapack.core;

/** O que escrever em cima do Hideyho: o da entrada começa a brincadeira, e o escondido é quem se captura. Conferido no Sparkling Mutuals (LGPL-2.1). */
public final class HideyhoName {
    private enum Phase { START, COUNTING, HIDDEN, DONE }

    private Phase phase = Phase.START;
    private long start;
    private boolean known;

    /** @param at o bloco em que ele está, ou nulo se não está à vista */
    public void heard(String text, Long at) {
        switch (text) {
            case "[MOB] Hideyho: Hehe, ok!" -> {
                if (phase != Phase.START) return;
                phase = Phase.COUNTING;
                remember(at);
            }
            case "[MOB] Hideyho: No peeking!" -> {
                if (phase != Phase.START && phase != Phase.COUNTING) return;
                if (!known) remember(at);
                phase = Phase.HIDDEN;
            }
            case "[MOB] Hideyho: Aah! You found me!" -> phase = Phase.DONE;
            default -> { }
        }
    }

    private void remember(Long at) {
        known = at != null;
        if (known) start = at;
    }

    /** @return o que vem depois do nome, ou nulo se ele não deve ter nome agora */
    public String suffix(long at) { return phase == Phase.START ? " (START)" : phase == Phase.HIDDEN && !(known && at == start) ? " (END)" : null; }

    public void clear() {
        phase = Phase.START;
        known = false;
    }
}
