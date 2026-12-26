package com.exemplo.paivapack.core;

/** Percebe quando a bolsa passa da reserva por um gasto. Guardar no banco não é gastar, e a mensagem do banco pode vir antes ou depois do placar. */
public final class PurseFloor {
    private static final long SETTLE = 2500;
    private static final long BANK = 5000;
    /** Quem comprou depois de ver o aviso no leilão já sabe. */
    private static final long WARNED = 60_000;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private double before;
    private long crossed = NEVER;
    private long banked = NEVER;
    private long warned = NEVER;

    /** @return verdadeiro uma vez, quando é hora de avisar */
    public boolean purse(double now, double reserve, long at) {
        if (reserve <= 0 || now >= reserve) crossed = NEVER;
        else if (before >= reserve && at - warned > WARNED) crossed = at;
        before = now;
        if (crossed == NEVER || at - crossed < SETTLE) return false;
        boolean spent = Math.abs(crossed - banked) > BANK;
        crossed = NEVER;
        return spent;
    }

    public void bank(long at) { banked = at; }

    public void warned(long at) { warned = at; }

    public void leave() {
        before = 0;
        crossed = NEVER;
    }
}
