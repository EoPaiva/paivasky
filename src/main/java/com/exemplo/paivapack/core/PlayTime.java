package com.exemplo.paivapack.core;

/** Quanto tempo o jogador passou no SkyBlock em cada dia. */
public final class PlayTime {
    static final String KEY = "tempo.";
    /** Mais que isto sem leitura: o jogador estava fora, ou o computador dormiu. */
    private static final long GAP = 60_000;
    /** Só anota de minuto em minuto, para não mexer no arquivo à toa. */
    private static final long STEP = 60_000;

    private long last = -1;
    private long waiting;

    /** O jogador está no SkyBlock agora. */
    public void seen(Notebook book, long day, long now) {
        if (last >= 0 && now > last && now - last <= GAP) waiting += now - last;
        last = now;
        if (waiting < STEP) return;
        book.add(KEY + day, waiting / STEP);
        waiting %= STEP;
    }

    public void leave() { last = -1; }

    public static long minutes(Notebook book, long day) { return book.get(KEY + day); }

    /** Tira os dias que a retrospectiva já não mostra. */
    public static void prune(Notebook book, long today) {
        for (String day : book.under(KEY).keySet()) if (Long.parseLong(day) <= today - MonthRecap.KEPT) book.remove(KEY + day);
    }
}
