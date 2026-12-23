package com.exemplo.paivapack.chat;

/** O chat do jogo, para perguntar que mensagem está embaixo do mouse. */
public interface ChatLines {
    /** Em pontos da interface. Nulo se não há mensagem ali. */
    String paivapack$at(double x, double y);
}
