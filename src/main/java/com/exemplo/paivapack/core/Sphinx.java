package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As perguntas da Esfinge da Diana. As respostas são do SBO (Apache-2.0). Modificado por uPaiva desde 2026-12-23: reescrito em Java e reduzido. */
public final class Sphinx {
    /** @param letter 0, 1 ou 2, como o comando pede */
    public record Answer(int letter, String text) { }

    private static final Pattern OPTION = Pattern.compile("\\s*([ABC])\\) (.+?)\\s*");
    private static final long LIFE = 20_000;
    private static final List<String[]> ANSWERS = List.of(new String[][] {{"not a pet", "Slime"}, {"exclusive to the fishing festival", "Shark"}, {"trevor the trapper", "Mushroom Desert"}, {"rod parts", "Roddy"},
            {"breaking power", "Ruby"}, {"after mythic", "Divine"}, {"dark purple dye", "Dark Auction"}, {"chocolate factory", "Hoppity"}, {"catacombs", "7"}, {"maddox", "Zombie"}, {"kill pests", "Vacuum"},
            {"gold essence shop", "Marigold"}, {"not a gemstone", "Prismite"}, {"junker joel", "Junk"}, {"titanoboa", "Backwater Bayou"}});
    private String answer;
    private long at;

    /** @return a opção certa quando ela passa no chat; nulo nas outras linhas */
    public Answer hear(String line, long now) {
        Matcher m = OPTION.matcher(line);
        if (m.matches()) {
            if (answer == null || now - at > LIFE || !m.group(2).equalsIgnoreCase(answer)) return null;
            answer = null;
            return new Answer(m.group(1).charAt(0) - 'A', m.group(2));
        }
        String low = line.toLowerCase(java.util.Locale.ROOT);
        if (!low.contains("?")) return null;
        for (String[] a : ANSWERS) {
            if (!low.contains(a[0])) continue;
            answer = a[1];
            at = now;
            break;
        }
        return null;
    }
}
