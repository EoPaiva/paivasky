package com.exemplo.paivapack.core;

import java.util.Arrays;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * O enigma dos blazes. Quando eles ficam acima da porta, morre primeiro o de menos vida; quando ficam no poço, o de mais. O nome da sala não serve
 * para saber: na lista de salas, "Low" é a de cima.
 */
public final class BlazeOrder {
    private static final Pattern NAME = Pattern.compile(".*Blaze.*?([\\d,.]+)/([\\d,.]+)❤.*");
    /** O chão da porta. */
    private static final double DOOR = 69;

    private BlazeOrder() { }

    /** A vida cheia que o nome mostra, ou -1 se não é um blaze vivo. */
    public static long health(String name) {
        Matcher m = NAME.matcher(name);
        return m.matches() && whole(m.group(1)) > 0 ? whole(m.group(2)) : -1;
    }

    private static long whole(String text) { return Digits.large(text.replaceAll("\\D", "")); }

    /** Verdadeiro se a maioria está no poço, abaixo da porta. */
    public static boolean below(double[] heights) { return Arrays.stream(heights).filter(y -> y < DOOR).count() * 2 > heights.length; }

    /** Os índices na ordem de matar. */
    public static int[] of(boolean below, long[] health) {
        Comparator<Integer> weakest = Comparator.comparingLong(i -> health[i]);
        return IntStream.range(0, health.length).boxed().sorted(below ? weakest.reversed() : weakest).mapToInt(i -> i).toArray();
    }
}
