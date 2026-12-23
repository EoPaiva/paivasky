package com.exemplo.paivapack.hud;

/** Tela que cobre o jogo inteiro. Atrás dela, vida, itens e chat só atrapalham a leitura. */
public interface Curtain {
    /** Verdadeiro se os painéis do pacote também devem sumir. */
    boolean closed();
}
