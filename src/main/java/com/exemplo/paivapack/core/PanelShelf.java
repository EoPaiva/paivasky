package com.exemplo.paivapack.core;

/** A lista de todos os painéis no editor: em que pé está cada um e o que cada filtro mostra. */
public final class PanelShelf {
    /** @param on a função dele está ligada; @param away o jogador o ocultou; @param full tem o que mostrar agora */
    public record Panel(boolean on, boolean away, boolean full, boolean locked) {
        /** Está na tela agora. */
        public boolean seen() { return on && !away && full; }
    }

    public enum Filter {
        ALL, SEEN, AWAY, EMPTY, OFF, LOCKED;

        public boolean has(Panel p) {
            return switch (this) {
                case ALL -> true;
                case SEEN -> p.seen();
                case AWAY -> p.away();
                case EMPTY -> p.on() && !p.away() && !p.full();
                case OFF -> !p.on();
                case LOCKED -> p.locked();
            };
        }
    }

    private PanelShelf() { }
}
