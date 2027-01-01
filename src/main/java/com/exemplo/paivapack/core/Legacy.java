package com.exemplo.paivapack.core;

/**
 * O que o Hypixel escreve de um jeito que só o jogo entende: os códigos de cor antigos, como "§a", dentro do placar, do chat e da barra de ação, e
 * os símbolos dos atributos, que hoje são letras do pacote de texturas dele. Aqui o texto volta a ser o de sempre.
 */
public final class Legacy {
    public static final char MARK = '§';

    /** O símbolo do pacote e, ao lado, o que o jogo usava antes. */
    private static final String SIGNS = "\uE001⚔\uE002๑\uE003✎\uE006❄\uE007☠\uE008❈\uE00B⫽\uE00C☂\uE00D❁\uE010❤\uE011❣\uE012♨\uE013♣\uE014☄"
            + "\uE015⸕\uE016▚\uE017ʬ\uE018ൠ\uE019ൠ\uE01A✯\uE01C✧\uE020ф\uE021α\uE022✦\uE023∮\uE025⛃\uE027❂\uE028♨\uE02C☣\uE050❁\uE051☘\uE053☘\uE054☘\uE067⏣\uE07Fൠ";
    private static final int FIRST = 0xE000;
    private static final char[] OLD = new char[0x100];

    static {
        for (int i = 0; i < SIGNS.length(); i += 2) OLD[SIGNS.charAt(i) - FIRST] = SIGNS.charAt(i + 1);
    }

    private Legacy() { }

    /** O texto sem os códigos e com os símbolos de antes. Sem isto, a cor gruda no número: "§61,067" vira 61.067. */
    public static String strip(String text) {
        int from = 0;
        while (from < text.length() && text.charAt(from) != MARK && sign(text.charAt(from)) == text.charAt(from)) from++;
        if (from == text.length()) return text;
        StringBuilder clean = new StringBuilder(text.length()).append(text, 0, from);
        for (int i = from; i < text.length(); i++) {
            if (text.charAt(i) == MARK) i++;
            else clean.append(sign(text.charAt(i)));
        }
        return clean.toString();
    }

    /** Só os símbolos; as cores ficam. */
    public static String signs(String text) {
        StringBuilder out = null;
        for (int i = 0; i < text.length(); i++) {
            char now = sign(text.charAt(i));
            if (now == text.charAt(i)) continue;
            if (out == null) out = new StringBuilder(text);
            out.setCharAt(i, now);
        }
        return out == null ? text : out.toString();
    }

    /** Sem os espaços das pontas, mesmo quando há uma cor antes deles. */
    public static String trim(String coded) {
        StringBuilder out = new StringBuilder(coded.length());
        int end = 0;
        boolean begun = false;
        for (int i = 0; i < coded.length(); i++) {
            char c = coded.charAt(i);
            if (c == MARK && i + 1 < coded.length()) {
                out.append(c).append(coded.charAt(++i));
                continue;
            }
            if (c == ' ' && !begun) continue;
            begun = true;
            out.append(c);
            if (c != ' ') end = out.length();
        }
        return out.substring(0, end);
    }

    private static char sign(char c) {
        if (c < FIRST || c >= FIRST + OLD.length || OLD[c - FIRST] == 0) return c;
        return OLD[c - FIRST];
    }
}
