package com.exemplo.paivapack.hud;

/** A placa aberta: ler e trocar o que está escrito nela. */
public interface SignText {
    String paivapack$line(int line);

    void paivapack$write(int line, String text);

    /** Escreve na primeira linha, já selecionado: digitar troca. Só uma vez por placa, e nunca por cima do que já está escrito. */
    void paivapack$suggest(String text);
}
