package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** As linhas do placar do jogo como o mod as mostra: as mesmas, na mesma ordem e com as mesmas cores, sem o que só ocupa lugar. */
public final class BoardView {
    private static final Pattern DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{2} .+");
    private static final Pattern ODD = Pattern.compile("[^\\p{L}\\p{N}\\p{P}\\p{Sc}+<>=|~^ ]");

    private BoardView() { }

    public static String clean(String text) { return ODD.matcher(text).replaceAll("").replaceAll(" {2,}", " ").strip(); }

    /** O endereço do Hypixel, que ele repete no placar e em volta do Tab. */
    public static boolean address(String text) { return clean(Legacy.strip(text)).toLowerCase(java.util.Locale.ROOT).contains("hypixel.net"); }

    /**
     * @param lines  de cima para baixo, com os códigos de cor
     * @param server a linha com a data de fora do jogo e o servidor
     * @return uma linha vazia é um respiro; nunca há dois seguidos, nem nas pontas
     */
    public static List<String> of(List<String> lines, boolean server, boolean address) {
        List<String> all = new ArrayList<>();
        for (String line : lines) {
            String text = clean(Legacy.strip(line));
            boolean blank = Legacy.strip(line).isBlank();
            if (!blank && (!server && DATE.matcher(text).matches() || !address && address(line))) continue;
            if (!blank) all.add(Legacy.trim(line));
            else if (!all.isEmpty() && !all.getLast().isEmpty()) all.add("");
        }
        if (!all.isEmpty() && all.getLast().isEmpty()) all.removeLast();
        return all;
    }
}
