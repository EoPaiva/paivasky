package com.exemplo.paivapack.core;

/** Decide quando o jogo congelou, pelo último instante em que ele andou. Tempos em milissegundos. */
public final class Stall {
    /** Quantas fotos de um mesmo congelamento: se forem iguais, ele está preso; se mudarem, está rodando em círculo. */
    public static final int PHOTOS = 5;
    private static final long FROZEN = 5000;
    private static final long BETWEEN = 1500;
    /** O vigia acorda a cada meio segundo; se demorou isto, o processo inteiro parou. */
    private static final long ASLEEP = 3000;

    private long looked = -1;
    private long woke = Long.MIN_VALUE;
    private long slept;
    private long since;
    private long photo;
    private int photos;

    /** @param beat quando o jogo andou pela última vez. @return verdadeiro se é hora de tirar uma foto */
    public boolean due(long now, long beat) {
        slept = looked >= 0 && now - looked >= ASLEEP ? now - looked : 0;
        looked = now;
        if (slept > 0) woke = now;
        if (now - Math.max(beat, woke) < FROZEN || photos == PHOTOS || photos > 0 && now - photo < BETWEEN) return false;
        if (photos++ == 0) since = beat;
        photo = now;
        return true;
    }

    /** Quanto tempo o processo inteiro ficou parado antes da última olhada, ou zero. */
    public long slept() { return slept; }

    /** @return quanto durou o congelamento que acabou agora, ou zero */
    public long ended(long beat) {
        if (photos == 0 || beat <= since) return 0;
        photos = 0;
        return beat - since;
    }
}
