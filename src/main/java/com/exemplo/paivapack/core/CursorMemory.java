package com.exemplo.paivapack.core;

/** Onde o mouse estava quando um menu fechou, para o próximo abrir com ele no mesmo lugar. Vale uma vez só. */
public final class CursorMemory {
    /** MENU é o que o servidor abre; BAG é o inventário do jogador; OTHER são as telas em que o lugar antigo não faz sentido. */
    public enum Kind { MENU, BAG, OTHER }

    /** Só de um menu para o próximo. */
    public static final int CHAINED = 0;
    /** Também quando o jogador abre o inventário de novo. */
    public static final int BAG_TOO = 1;
    /** Em milissegundos. */
    public static final long WAIT = 5000;

    private boolean kept;
    private double x;
    private double y;
    private long at;

    /** Um menu fechou. Fora da janela o mouse conta como na borda. @param now um relógio que nunca volta, em milissegundos */
    public void leave(Kind from, double x, double y, int width, int height, long now) {
        kept = from != Kind.OTHER && width > 0 && height > 0;
        this.x = Math.clamp(x / Math.max(1, width), 0, 1);
        this.y = Math.clamp(y / Math.max(1, height), 0, 1);
        at = now;
    }

    /** Outra tela abriu. Seja qual for a resposta, a posição guardada acaba aqui. @return onde pôr o mouse, ou nulo para deixar no meio */
    public double[] open(Kind to, int mode, boolean focused, int width, int height, long now) {
        boolean good = kept && focused && now - at <= WAIT && width > 0 && height > 0 && (to == Kind.MENU || to == Kind.BAG && mode == BAG_TOO);
        kept = false;
        return good ? new double[] {Math.min(x * width, width - 1), Math.min(y * height, height - 1)} : null;
    }

    /** Outro servidor, outra instância, ou o jogador foi para outra janela. */
    public void forget() { kept = false; }
}
