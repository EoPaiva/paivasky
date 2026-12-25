package com.exemplo.paivapack.chat;

import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Style;

/** A tela de digitar do jogo, para o chat novo desenhar por cima sem refazer o que ela já faz bem. */
public interface ChatTyping {
    EditBox paivapack$input();

    CommandSuggestions paivapack$suggestions();

    /** Clicar em um trecho com ação. */
    boolean paivapack$use(Style style, boolean insert);
}
