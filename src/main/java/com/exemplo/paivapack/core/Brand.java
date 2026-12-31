package com.exemplo.paivapack.core;

/**
 * A marca no começo do que o mod escreve no chat. Nunca passa por aqui o que o jogador digitou, nem o que o jogo
 * ou outros mods leem palavra por palavra: a resposta de uma conta, a frase de um evento, o "No Triangle!" do Kuudra.
 */
public final class Brand {
    public static final String MARK = "[PaivaSky] ";
    /** O chat do jogo corta o que passa disto, contando o comando. */
    static final int MOST = 256;
    private static final String PARTY = "pc ";

    private Brand() { }

    /** O texto com a marca uma vez só. */
    public static String marked(String text) {
        String own = text.strip();
        while (own.startsWith(MARK.strip())) own = own.substring(MARK.strip().length()).strip();
        return MARK + own;
    }

    /** Quantas letras de um texto do mod cabem em uma mensagem da party. */
    static final int ROOM = MOST - PARTY.length() - MARK.length();

    /** @return o comando que manda este texto do mod no chat da party, já no tamanho que o jogo aceita */
    public static String party(String text) {
        String all = PARTY + marked(text);
        return all.length() <= MOST ? all : all.substring(0, MOST - 1).stripTrailing() + "…";
    }
}
