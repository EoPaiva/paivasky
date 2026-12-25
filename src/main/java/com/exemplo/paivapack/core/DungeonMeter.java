package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O medidor de sorte da dungeon: a pontuação das corridas vai somando até garantir o item escolhido. */
public final class DungeonMeter {
    /** @param now a pontuação já guardada @param need a que garante o item */
    public record Goal(String floor, String item, long now, long need) { }

    private static final Pattern FLOOR = Pattern.compile(".*Catacombs \\((.+)\\).*");
    private static final Pattern SCORE = Pattern.compile("(?:Dungeon Score: )?([\\d,.]+[kM]?)/([\\d,.]+[kM]?)");
    private static final List<String> ROMAN = List.of("I", "II", "III", "IV", "V", "VI", "VII");

    private DungeonMeter() { }

    /**
     * O item escolhido, de um menu do medidor, ou nulo.
     *
     * @param title o título do menu @param name o nome do item do menu
     */
    public static Goal read(String title, String name, List<String> lore) {
        String floor = floor(title);
        String item = lore.stream().anyMatch(l -> l.strip().equals("SELECTED")) ? name : null;
        long now = -1;
        long need = 0;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).strip();
            if (floor == null) floor = floor(line);
            if (item == null && line.startsWith("Selected Drop")) {
                String rest = line.substring("Selected Drop".length()).replaceFirst("^:", "").strip();
                item = !rest.isEmpty() ? rest : i + 1 < lore.size() ? lore.get(i + 1).strip() : null;
            }
            Matcher m = SCORE.matcher(line);
            if (m.find()) {
                now = Math.round(Digits.amount(m.group(1)));
                need = Math.round(Digits.amount(m.group(2)));
            }
        }
        return floor == null || item == null || item.isEmpty() || now < 0 || need <= 0 ? null : new Goal(floor, item, now, need);
    }

    /** "F7" ou "M7", de "Catacombs (Floor VII)", "Catacombs (M7)" ou "Master Mode Catacombs (Floor VII)"; ou nulo. */
    private static String floor(String text) {
        Matcher m = FLOOR.matcher(text);
        if (!m.matches()) return null;
        String in = m.group(1).strip();
        boolean master = text.contains("Master") || in.matches("M\\d");
        String last = in.replaceFirst(".*[ FM](?=[IV\\d]+$)", "");
        int n = ROMAN.indexOf(last) + 1;
        if (n == 0) n = Digits.whole(last);
        return n < 1 || n > 7 ? null : (master ? "M" : "F") + n;
    }

    /** Quanto uma corrida soma: tudo com S+, 70% com S, e nada abaixo disso. */
    public static long earned(int score) { return score >= 300 ? score : score >= 270 ? Math.round(score * 0.7) : 0; }

    /** Quantas corridas iguais a esta faltam, ou -1 se ela não soma nada. */
    public static long left(long now, long need, long each) { return now >= need ? 0 : each <= 0 ? -1 : (need - now + each - 1) / each; }
}
