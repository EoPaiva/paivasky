package com.exemplo.paivapack.core;

/** A distância da câmera no F5 quando pode haver outro mod mexendo nela, como o Camera Helper do OdinClient. */
public final class CameraDistance {
    /** Quantos blocos o jogo usa. */
    public static final double NORMAL = 4;

    private CameraDistance() { }

    /**
     * Um só escolhe. Montado em um bicho grande o jogo já afasta mais, e a escolha do jogador vale na mesma proporção.
     *
     * @param given  o que chegou até aqui
     * @param game   o que o jogo daria sem nenhum mod
     * @param wanted o que o jogador escolheu no PaivaSky
     */
    public static double of(double given, double game, double wanted) { return given != game || wanted == NORMAL ? given : game * wanted / NORMAL; }
}
