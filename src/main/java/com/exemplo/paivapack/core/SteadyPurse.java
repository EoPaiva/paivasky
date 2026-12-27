package com.exemplo.paivapack.core;

/** A bolsa que o placar mostra. Ao entrar em um lugar ele mostra zero por um instante, e isso não é bolsa vazia. */
public final class SteadyPurse {
    /** Um zero que dura isto é de verdade: o jogador guardou ou gastou tudo. */
    public static final long SURE = 5000;

    private long empty = -1;

    /** @param read o que o placar diz agora, ou -1 se ele não diz; @return as moedas, ou -1 enquanto não dá para saber */
    public double see(double read, long now) {
        if (read != 0) {
            empty = -1;
            return read > 0 ? read : -1;
        }
        if (empty < 0) empty = now;
        return now - empty >= SURE ? 0 : -1;
    }

    /** Trocou de mundo. */
    public void leave() { empty = -1; }
}
