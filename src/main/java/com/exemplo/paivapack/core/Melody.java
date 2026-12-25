package com.exemplo.paivapack.core;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O terminal Melody: quanto já fiz do meu e o que alguém do grupo contou do dele. */
public final class Melody {
    public static final String TITLE = "Click the button on time!";
    public static final int ALL = 4;
    /** O botão da primeira linha; os outros ficam embaixo dele. Só o da linha da vez é verde. */
    private static final int FIRST = 16;
    private static final int ROW = 9;
    private static final Pattern PARTY = Pattern.compile("Party > (?:\\[[^]]+] )?(\\w{1,16})(?: \\S{1,3})?: (.+)");
    private static final Pattern PARTS = Pattern.compile("(?<!\\d)([0-4])/([34])(?!\\d)");
    private static final Pattern PERCENT = Pattern.compile("(?<!\\d)(\\d{1,3})%");

    /** @param done quantas linhas já foram @param all de quantas: há quem conte até 3 */
    public record Said(String who, int done, int all) { }

    private Melody() { }

    /** @return nulo se a mensagem não é de outra pessoa do grupo falando do Melody */
    public static Said read(String line, String me) {
        Matcher m = PARTY.matcher(line.strip());
        if (!m.matches() || m.group(1).equals(me) || !m.group(2).toLowerCase(Locale.ROOT).contains("melody")) return null;
        Matcher parts = PARTS.matcher(m.group(2));
        if (parts.find()) return new Said(m.group(1), Digits.whole(parts.group(1)), Digits.whole(parts.group(2)));
        Matcher percent = PERCENT.matcher(m.group(2));
        return new Said(m.group(1), percent.find() ? Math.min(ALL, Math.round(Digits.whole(percent.group(1)) / 30F)) : 0, ALL);
    }

    /** @param green os espaços com argila verde agora */
    public static int done(Set<Integer> green) {
        for (int i = ALL - 1; i > 0; i--) if (green.contains(FIRST + i * ROW)) return i;
        return 0;
    }
}
