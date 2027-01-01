package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O tempo da ilha, como o Tab mostra: o que está caindo agora e o que vem. Os nomes dos climas são os que o feesh (Apache-2.0) reconhece. */
public final class Weather {
    /** UNKNOWN: o jogo mostra um tempo, mas não diz se é o fim ou o começo. */
    public enum When { NOW, SOON, NONE, UNKNOWN }

    /** @param left milésimos, ou -1 @param text como o jogo escreveu */
    public record State(String name, When when, long left, String text) { }

    /** NOW começou, SOON vem em um minuto, NONE acabou. */
    public record News(String name, When what) { }

    private static final Pattern LINE = Pattern.compile("(Acid Rain|Ashfall|Blizzard|Blooming|Blossoming|Breeze|Hellstorm|Mist|Moonfall|Rain|Rockfall|Smog|Snowstorm|Thunder"
            + "|Thunderstorm|Tropical Rain|Voidstorm|Wispfall): (.+)");
    private static final Pattern TIME = Pattern.compile("(in |for )?((?:\\d+[dhms] ?)+?)( left)?");
    private static final Pattern PIECE = Pattern.compile("(\\d+)([dhms])");
    private static final long NEAR = 60_000;

    private final Map<String, When> known = new HashMap<>();
    private final Set<String> warned = new HashSet<>();

    public static List<State> read(List<String> tab) {
        List<State> all = new ArrayList<>();
        for (String line : tab) {
            Matcher m = LINE.matcher(line.strip());
            if (!m.matches()) continue;
            String text = m.group(2).strip();
            Matcher t = TIME.matcher(text);
            if (!t.matches()) {
                all.add(new State(m.group(1), When.NONE, -1, text));
                continue;
            }
            When when = "in ".equals(t.group(1)) ? When.SOON : t.group(1) != null || t.group(3) != null ? When.NOW : When.UNKNOWN;
            all.add(new State(m.group(1), when, millis(t.group(2)), text));
        }
        return all;
    }

    private static long millis(String text) {
        long sum = 0;
        Matcher m = PIECE.matcher(text);
        while (m.find()) {
            sum += Digits.large(m.group(1)) * switch (m.group(2)) {
                case "d" -> 86_400_000L;
                case "h" -> 3_600_000L;
                case "m" -> 60_000L;
                default -> 1000L;
            };
        }
        return sum;
    }

    /** O que mudou desde a última leitura. Ao chegar à ilha, o que já estava acontecendo não é novidade. */
    public List<News> look(List<State> now) {
        List<News> news = new ArrayList<>();
        for (State s : now) {
            if (s.when == When.UNKNOWN) continue;
            When before = known.put(s.name, s.when);
            if (s.when == When.NOW) {
                warned.remove(s.name);
                if (before != null && before != When.NOW) news.add(new News(s.name, When.NOW));
                continue;
            }
            if (before == When.NOW) news.add(new News(s.name, When.NONE));
            if (s.when == When.SOON && s.left <= NEAR && warned.add(s.name)) news.add(new News(s.name, When.SOON));
        }
        return news;
    }

    public void clear() {
        known.clear();
        warned.clear();
    }
}
