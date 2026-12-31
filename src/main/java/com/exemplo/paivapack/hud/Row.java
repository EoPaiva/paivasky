package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.core.BriefNumbers;
import com.exemplo.paivapack.paint.Colors;

/**
 * Uma linha de painel.
 *
 * @param value vazio se a linha é só um texto
 * @param color cor do valor e da barra
 * @param bar   de 0 a 1, ou negativo se não há barra
 * @param big   o número principal do painel, em letra grande
 */
public record Row(String label, String value, int color, double bar, boolean big) {

    /** Com os números grandes curtos. */
    Row brief() {
        String shorter = BriefNumbers.of(value);
        return shorter.equals(value) ? this : new Row(label, shorter, color, bar, big);
    }

    public static Row text(String text) { return text(text, Colors.WHITE); }

    public static Row text(String text, int color) { return new Row(text, "", color, -1, false); }

    public static Row of(String label, String value) { return of(label, value, Colors.WHITE); }

    public static Row of(String label, String value, int color) { return new Row(label, value, color, -1, false); }

    public static Row bar(String label, String value, int color, double bar) { return new Row(label, value, color, bar, false); }

    public static Row big(String label, String value, int color) { return new Row(label, value, color, -1, true); }
}
