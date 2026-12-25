package com.exemplo.paivapack.core;

/** Se o Simon Says quebrou: as luzes pararam e os botões não voltaram. */
public final class SimonWatch {
    public enum News { NONE, BROKE, AGAIN }

    /** Ticks sem nenhuma luz até valer como quebrado: entre uma luz e outra há uma pausa. */
    private static final int WAIT = 12;

    private boolean running;
    private boolean broken;
    private long lit;

    public News look(boolean light, boolean buttons, long now) {
        if (light) {
            lit = now;
            running = true;
            boolean again = broken;
            broken = false;
            return again ? News.AGAIN : News.NONE;
        }
        if (buttons) lit = now;
        if (!running || now - lit < WAIT) return News.NONE;
        running = false;
        broken = true;
        return News.BROKE;
    }

    /** O aparelho ficou pronto: os botões somem, e está certo. */
    public void done() { running = broken = false; }
}
