package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.Random;
import java.util.function.DoubleUnaryOperator;

/** Os sons do próprio mod, calculados na hora: não há arquivo no pacote nem áudio de mais ninguém. */
public enum Synth {
    WHISTLE, ALARM, HORN, SIREN, TROMBONE, COIN, LASER, SPRING, DRUMS, LOSE, WIN, DUCK;

    public static final int RATE = 44_100;
    private static final String PREFIX = "paivasky:";
    private static final double PEAK = 0.8;

    private interface Wave { double at(double phase); }

    private static final Wave SINE = p -> Math.sin(2 * Math.PI * p);
    private static final Wave SQUARE = p -> p % 1 < 0.5 ? 1 : -1;
    /** Um dente de serra sem a parte mais áspera. */
    private static final Wave BRASS = p -> {
        double all = 0;
        for (int n = 1; n <= 7; n++) all += Math.sin(2 * Math.PI * p * n) / n;
        return all * 0.6;
    };

    public String id() { return PREFIX + name().toLowerCase(java.util.Locale.ROOT); }

    /** Nulo se não é um dos sons daqui. */
    public static Synth of(String id) {
        for (Synth s : values()) if (s.id().equals(id)) return s;
        return null;
    }

    public String label() {
        return switch (this) {
            case WHISTLE -> t("Apito de juiz", "Referee whistle");
            case ALARM -> t("Despertador", "Alarm clock");
            case HORN -> t("Buzina", "Air horn");
            case SIREN -> t("Sirene", "Siren");
            case TROMBONE -> t("Trombone triste", "Sad trombone");
            case COIN -> t("Moeda", "Coin");
            case LASER -> "Laser";
            case SPRING -> t("Mola", "Boing");
            case DRUMS -> "Ba dum tss";
            case LOSE -> t("Fim de jogo", "Game over");
            case WIN -> t("Vitória", "Victory");
            case DUCK -> t("Pato", "Duck");
        };
    }

    /** O som pronto, em um canal. */
    public short[] make() {
        double[] out = new double[(int) (RATE * length())];
        switch (this) {
            case WHISTLE -> {
                for (double[] blow : new double[][] {{0, 0.16}, {0.24, 0.6}}) {
                    tone(out, blow[0], blow[1], k -> 2150 + 90 * Math.sin(k * blow[1] * 2 * Math.PI * 32), SINE, 0.7);
                    tone(out, blow[0], blow[1], k -> 2620 + 110 * Math.sin(k * blow[1] * 2 * Math.PI * 32), SINE, 0.35);
                    noise(out, blow[0], blow[1], 0.06, 0);
                }
            }
            case ALARM -> { for (int g = 0; g < 3; g++) for (int i = 0; i < 4; i++) tone(out, g * 0.5 + i * 0.09, 0.06, k -> 1046, SQUARE, 0.5); }
            case HORN -> {
                for (double[] blow : new double[][] {{0, 0.12}, {0.17, 0.12}, {0.34, 0.75}})
                    for (double f : new double[] {440, 554, 659}) tone(out, blow[0], blow[1], k -> f * (1 + 0.03 * Math.min(1, k * 8) - 0.02 * k), BRASS, 0.4);
            }
            case SIREN -> tone(out, 0, 1.9, k -> 900 + 380 * Math.sin(k * 1.9 * 2 * Math.PI * 1.1), BRASS, 0.5);
            case TROMBONE -> {
                double[] notes = {293.66, 277.18, 261.63, 246.94};
                for (int i = 0; i < 4; i++) {
                    double f = notes[i], lasts = i == 3 ? 1.1 : 0.34, wide = i == 3 ? 0.03 : 0.006;
                    tone(out, i * 0.4, lasts, k -> f * (1 + wide * Math.sin(k * lasts * 2 * Math.PI * 5.5)), BRASS, 0.6);
                }
            }
            case COIN -> {
                tone(out, 0, 0.08, k -> 1174.66, SQUARE, 0.4);
                fading(out, 0.08, 0.5, k -> 1760, SQUARE, 0.4);
            }
            case LASER -> { for (int i = 0; i < 3; i++) fading(out, i * 0.2, 0.18, k -> 2200 * Math.pow(0.1, k), SQUARE, 0.45); }
            case SPRING -> fading(out, 0, 0.9, k -> 190 + 150 * (1 - k) * Math.sin(k * 0.9 * 2 * Math.PI * (9 + 8 * k)), BRASS, 0.7);
            case DRUMS -> {
                fading(out, 0, 0.22, k -> 190 - 70 * k, SINE, 0.9);
                fading(out, 0.2, 0.26, k -> 130 - 50 * k, SINE, 0.9);
                noise(out, 0.46, 1.0, 0.5, 4);
            }
            case LOSE -> {
                double[] notes = {523.25, 493.88, 440, 349.23, 261.63};
                for (int i = 0; i < 5; i++) { double f = notes[i]; fading(out, i * 0.19, i == 4 ? 0.6 : 0.2, k -> f, SQUARE, 0.4); }
            }
            case WIN -> {
                double[] notes = {523.25, 523.25, 659.25, 783.99, 1046.5};
                for (int i = 0; i < 5; i++) { double f = notes[i]; fading(out, i * 0.13, i == 4 ? 0.6 : 0.14, k -> f, SQUARE, 0.4); }
            }
            case DUCK -> { for (int i = 0; i < 2; i++) tone(out, i * 0.24, 0.17, k -> 470 - 190 * k, p -> BRASS.at(p) * (0.6 + 0.4 * SQUARE.at(p * 0.25)), 0.7); }
        }
        double most = 0;
        for (double v : out) most = Math.max(most, Math.abs(v));
        short[] all = new short[out.length];
        for (int i = 0; i < all.length; i++) all[i] = (short) Math.round(out[i] / most * PEAK * Short.MAX_VALUE);
        return all;
    }

    /** Em segundos. */
    private double length() {
        return switch (this) {
            case WHISTLE -> 0.9;
            case ALARM -> 1.45;
            case HORN -> 1.15;
            case SIREN -> 1.95;
            case TROMBONE -> 2.4;
            case COIN -> 0.65;
            case LASER -> 0.65;
            case SPRING -> 0.95;
            case DRUMS -> 1.5;
            case LOSE -> 1.45;
            case WIN -> 1.2;
            case DUCK -> 0.5;
        };
    }

    private static void tone(double[] out, double from, double lasts, DoubleUnaryOperator pitch, Wave wave, double loud) { add(out, from, lasts, pitch, wave, loud, 0); }

    private static void fading(double[] out, double from, double lasts, DoubleUnaryOperator pitch, Wave wave, double loud) { add(out, from, lasts, pitch, wave, loud, 4); }

    /** @param pitch a frequência em cada ponto, de 0 a 1 */
    private static void add(double[] out, double from, double lasts, DoubleUnaryOperator pitch, Wave wave, double loud, double fall) {
        int start = (int) (from * RATE), n = (int) (lasts * RATE);
        double phase = 0;
        for (int i = 0; i < n && start + i < out.length; i++) {
            double k = (double) i / n;
            phase += pitch.applyAsDouble(k) / RATE;
            out[start + i] += wave.at(phase) * loud * edge(i, n) * Math.exp(-fall * k);
        }
    }

    private static void noise(double[] out, double from, double lasts, double loud, double fall) {
        Random r = new Random(7); // sempre o mesmo som
        int start = (int) (from * RATE), n = (int) (lasts * RATE);
        for (int i = 0; i < n && start + i < out.length; i++) out[start + i] += (r.nextDouble() * 2 - 1) * loud * edge(i, n) * Math.exp(-fall * i / n);
    }

    /** Começar ou parar de repente dá um estalo. */
    private static double edge(int i, int n) { return Math.min(1, Math.min(i / (RATE * 0.004), (n - i) / (RATE * 0.02))); }
}
