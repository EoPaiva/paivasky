package com.exemplo.paivapack.chat;

import java.util.List;
import net.minecraft.client.multiplayer.chat.GuiMessage;

/** O chat do jogo: as mensagens guardadas e a que está embaixo do mouse. */
public interface ChatLines {
    /** Em pontos da interface. Nulo se não há mensagem ali. */
    String paivapack$at(double x, double y);

    /** Da mais nova para a mais antiga. */
    List<GuiMessage> paivapack$all();

    /** Tira a mais nova que é este texto, e não a que só o cita. */
    void paivapack$drop(String text);

    /** Falso para o que as configurações da conta do jogador não deixam aparecer. */
    boolean paivapack$allowed(GuiMessage message);

    /** As linhas já quebradas, da de baixo para a de cima. */
    List<GuiMessage.Line> paivapack$lines();

    int paivapack$scroll();

    void paivapack$scroll(int line);

    /** Quantas linhas cabem. */
    int paivapack$page();

    double paivapack$scale();

    int paivapack$lineHeight();
}
