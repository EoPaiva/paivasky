package com.exemplo.paivapack.core;

/**
 * Em que modo cada uma das duas adagas de blaze está. O número guardado no item só muda quando o servidor responde: até lá vale o clique que
 * o jogador deu, senão o mod mandaria clicar de novo e a adaga voltaria ao modo errado.
 */
public final class Daggers {
    /** Mais que isto sem resposta, o clique não contou. */
    private static final long ANSWER = 700;
    /** O mesmo clique pode chegar duas vezes, no ar e no mob. */
    private static final long SAME = 60;

    private static final class Side {
        String item;
        String title;
        boolean titled;
        String guess;
        long clicked = Long.MIN_VALUE / 2;

        String known() { return titled ? title : item; }
    }

    private final Side fire = new Side();
    private final Side maw = new Side();

    private Side side(String mode) { return SlayerSigns.needsFire(mode) ? fire : maw; }

    /** O modo de uma adaga vista agora. @param item o que está guardado nela */
    public String mode(String item, long now) {
        Side s = side(item);
        if (!item.equals(s.item)) {
            s.item = item;
            s.titled = false; // o item mudou depois do título: vale ele
        }
        if (s.guess != null && (now - s.clicked > ANSWER || s.guess.equals(s.known()))) s.guess = null;
        return s.guess != null ? s.guess : s.known();
    }

    public void clicked(String item, long now) {
        Side s = side(item);
        if (now - s.clicked < SAME) return;
        String next = SlayerSigns.other(mode(item, now));
        s.guess = next;
        s.clicked = now;
    }

    /** O título com o nome da sintonia nova. */
    public void titled(String mode) {
        Side s = side(mode);
        s.title = mode;
        s.titled = true;
        s.guess = null;
    }
}
