package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o nome em cima de um Skeleton Master diz. */
public final class Grind {
    public static final String NAME = "Skeleton Master";
    private static final Pattern HEALTH = Pattern.compile("([\\d.,]+[kKMB]?)(?:/[\\d.,]+[kKMB]?)?❤");

    private Grind() { }

    /** Com ou sem estrela, de qualquer nível. Um "Skeleton" comum ou o nome dentro de outra palavra não serve. */
    public static boolean is(String name) {
        int at = name.indexOf(NAME);
        return at >= 0 && (at == 0 || !Character.isLetter(name.charAt(at - 1))) && (at + NAME.length() == name.length() || !Character.isLetter(name.charAt(at + NAME.length())));
    }

    /** A vida que o jogo já mostra no nome, ou vazio. */
    public static String health(String name) {
        Matcher m = HEALTH.matcher(name);
        return m.find() ? m.group(1) + "❤" : "";
    }

    /** O que se escreve em cima dele; vazio não desenha nada. */
    public static String label(boolean name, boolean health, String life) {
        String text = name ? NAME : "";
        return !health || life.isEmpty() ? text : text.isEmpty() ? life : text + "  " + life;
    }

    public static boolean floor(String floor, boolean onlyM7) { return !onlyM7 || floor.equals("M7"); }
}
