package com.exemplo.paivapack.core;

/** A saída do Doomspiral, contada em batidas do servidor: se ele trava, a conta trava junto. Tempos conferidos no Sparkling Mutuals (LGPL-2.1). */
public final class DoomClock {
    public static final String STIRS = "Something stirs in the Haunted Biome...";
    public static final String CANDLE = "You used the Soothing Incense to light the candle! The ground beneath your feet starts to shift...";
    public static final int EMERGES = 98;
    public static final int LEAD = 4;
    /** Por quanto tempo o "jogue agora" fica. */
    static final int NOW = 40;

    private long from = -1;
    private boolean used;

    /** Uma vez por partida: a frase repetida não recomeça a conta. */
    public boolean start(String text, long beat) {
        if (used || !text.equals(STIRS)) return false;
        used = true;
        from = beat;
        return true;
    }

    /** @param after em quantas batidas ele sai @param lead quanto antes jogar @return quantas faltam para jogar, zero é agora, ou -1 sem conta */
    public int left(long beat, int after, int lead) {
        if (from < 0) return -1;
        long at = Math.max(0, after - lead), gone = beat - from;
        return gone >= at + NOW ? -1 : (int) Math.max(0, at - gone);
    }

    public void stop() { from = -1; }

    public void clear() {
        stop();
        used = false;
    }
}
