package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As linhas do placar do jogo, sem os enfeites, em pares de nome e valor. */
public final class BoardView {
    /** @param at a linha original, contando do alto */
    public record Line(String label, String value, int at) { }

    private static final Pattern PAIR = Pattern.compile("([^:]{2,24}): (.+)");
    private static final Pattern DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{2} .+");
    private static final Pattern ODD = Pattern.compile("[^\\p{L}\\p{N}\\p{P}\\p{Sc}+<>=|~^ ]");
    private static final Pattern CLOCK = Pattern.compile("\\d{1,2}:\\d{2}[ap]m");

    private BoardView() { }

    public static String clean(String text) { return ODD.matcher(text).replaceAll("").replaceAll(" {2,}", " ").strip(); }

    public static List<Line> of(List<String> board) {
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < board.size(); i++) {
            String text = clean(board.get(i));
            // O endereço do servidor e a data de fora do jogo não ajudam ninguém
            if (text.isEmpty() || text.contains("hypixel.net") || DATE.matcher(text).matches()) continue;
            Matcher m = PAIR.matcher(text);
            // A hora fica junto da data do SkyBlock, na mesma linha
            if (CLOCK.matcher(text).matches() && !lines.isEmpty() && lines.getLast().value.isEmpty()) lines.set(lines.size() - 1, new Line(lines.getLast().label, text, i));
            else if (m.matches()) lines.add(new Line(m.group(1), m.group(2), i));
            else lines.add(new Line(text, "", i));
        }
        return lines;
    }
}
