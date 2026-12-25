package com.exemplo.paivapack.hud;

/** A placa aberta: ler e trocar o que está escrito nela. */
public interface SignText {
    String paivapack$line(int line);

    void paivapack$write(int line, String text);
}
