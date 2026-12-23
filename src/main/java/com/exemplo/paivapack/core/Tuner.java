package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O farol da Moonglade Marsh: igualar cor, velocidade e tom. Valores do Skyblocker e do SkyHanni (LGPL). */
public final class Tuner {
    /** Na ordem em que o botão troca. */
    public static final List<String> COLORS = List.of("white", "orange", "magenta", "light blue", "yellow", "lime", "pink", "cyan", "purple", "blue", "brown", "green", "red");
    private static final List<String> PITCHES = List.of("low", "normal", "high");
    private static final float[] TONES = {0.0952381F, 0.7936508F, 1.4920635F};
    private static final Pattern NOW = Pattern.compile("Current (color|speed|pitch): ([\\w ]+)");
    public static final int SPEEDS = 5;

    /** O que o botão mostra. */
    public record Now(String what, int value) { }

    private Tuner() { }

    public static Now now(List<String> lore) {
        for (String line : lore) {
            Matcher m = NOW.matcher(line);
            if (!m.find()) continue;
            String text = m.group(2).strip().toLowerCase(Locale.ROOT);
            int value = switch (m.group(1)) {
                case "color" -> COLORS.indexOf(text);
                case "pitch" -> PITCHES.indexOf(text);
                default -> Digits.whole(text) - 1;
            };
            if (value >= 0) return new Now(m.group(1), value);
        }
        return null;
    }

    public static int size(String what) { return what.equals("color") ? COLORS.size() : what.equals("pitch") ? PITCHES.size() : SPEEDS; }

    /** Quantos cliques faltam: para a frente, positivo; voltando, negativo. */
    public static int clicks(int from, int to, int size) {
        int forward = Math.floorMod(to - from, size);
        return forward <= size - forward ? forward : forward - size;
    }

    /** @return a velocidade, contada do zero, ou -1 */
    public static int speed(double ticks) {
        if (ticks < 7 || ticks > 65) return -1;
        return Math.clamp(5 - (int) Math.round((ticks - 2) / 10), 0, SPEEDS - 1);
    }

    /** @return o tom, contado do zero, ou -1 */
    public static int tone(float pitch) {
        for (int i = 0; i < TONES.length; i++) if (Math.abs(pitch - TONES[i]) < 0.01F) return i;
        return -1;
    }
}
