package com.exemplo.paivapack.core;

/** A luneta: quanto a imagem está perto agora, andando sem pulo até onde a tecla manda. */
public final class Zoom {
    public static final double LEAST = 1.5;
    public static final double MOST = 20;
    public static final double USUAL = 4;
    private static final double SPEED = 14;
    /** Quanto cada passo da roda muda. */
    private static final double NOTCH = 1.2;
    /** Um quadro que demorou mais que isto não faz a imagem pular. */
    private static final double SLOW = 0.1;
    private static final double CLOSE = 0.005;
    private double shown = 1;
    private long at;

    /** @return por quanto dividir o campo de visão neste quadro; 1 é a imagem normal */
    public double step(boolean held, double times, long now) {
        if (!held && shown == 1) {
            at = 0; // parado: este tempo não conta quando a tecla voltar
            return 1;
        }
        double to = held ? times : 1;
        double gone = at == 0 ? 0 : Math.clamp((now - at) / 1000D, 0, SLOW);
        at = now;
        shown += (to - shown) * (1 - Math.exp(-SPEED * gone));
        if (Math.abs(to - shown) < CLOSE) shown = to;
        return shown;
    }

    public double shown() { return shown; }

    public static double wheel(double times, double turns) { return Math.clamp(times * Math.pow(NOTCH, turns), LEAST, MOST); }

    /** O ângulo que deixa tudo {@code times} vezes maior na tela. */
    public static double angle(double degrees, double times) {
        return times == 1 ? degrees : Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(degrees / 2)) / times));
    }
}
