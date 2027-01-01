package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.core.BriefNumbers;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;

/**
 * Uma linha de painel.
 *
 * @param value vazio se a linha é só um texto
 * @param color cor do valor e da barra
 * @param bar   de 0 a 1, ou negativo se não há barra
 * @param big   o número principal do painel, em letra grande
 * @param name  cor do nome, ou -1 para a de sempre
 * @param mark  o sinal que toma o lugar do item: {@link #NONE}, {@link #DONE}, {@link #LEFT} ou {@link #UNSURE}
 * @param bits  o que vai à direita no lugar do valor: um item com a conta dele, ou só uma pedra colorida
 */
public record Row(String label, String value, int color, double bar, boolean big, int name, int mark, List<Bit> bits) {
    public static final int NONE = 0, DONE = 1, LEFT = 2, UNSURE = 3;

    /** @param icon nome do item, ou vazio para uma pedra da cor {@code color} */
    public record Bit(String icon, String text, int color) { }

    public Row(String label, String value, int color, double bar, boolean big) { this(label, value, color, bar, big, -1, NONE, List.of()); }

    public Row named(int rgb) { return new Row(label, value, color, bar, big, rgb, mark, bits); }

    public Row marked(int sign) { return new Row(label, value, color, bar, big, name, sign, bits); }

    public static Row bits(String label, List<Bit> bits) { return new Row(label, "", Colors.WHITE, -1, false, -1, NONE, List.copyOf(bits)); }

    /** Com os números grandes curtos. */
    Row brief() {
        String shorter = BriefNumbers.of(value);
        return shorter.equals(value) ? this : new Row(label, shorter, color, bar, big, name, mark, bits);
    }

    public static Row text(String text) { return text(text, Colors.WHITE); }

    public static Row text(String text, int color) { return new Row(text, "", color, -1, false); }

    public static Row of(String label, String value) { return of(label, value, Colors.WHITE); }

    public static Row of(String label, String value, int color) { return new Row(label, value, color, -1, false); }

    public static Row bar(String label, String value, int color, double bar) { return new Row(label, value, color, bar, false); }

    public static Row big(String label, String value, int color) { return new Row(label, value, color, -1, true); }
}
