package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o chat e o Tab contam das lutas: marcos da dungeon, Arachne, fantasmas e terminais. */
public final class FightText {
    /** @param name quem fez @param done quantos já foram @param all de quantos */
    public record Step(String name, String what, int done, int all) { }

    public record Drop(String item, int find) { }

    private static final String MARKS = "❶❷❸❹❺❻❼❽❾";
    private static final Pattern MILESTONE = Pattern.compile("[^:]*Milestone ([❶-❾]): You have (?:tanked and )?(?:dealt|healed) .*so far! .*");
    private static final Pattern CALLING = Pattern.compile("☄ \\w{2,22} placed an Arachne's Calling! Something is awakening! \\(4/4\\)");
    private static final Pattern CRYSTAL = Pattern.compile("☄ \\w{2,22} placed an Arachne Crystal! Something is awakening!");
    private static final Pattern GHOST = Pattern.compile("Ghost (?:\\d+|[XVI]+): ([\\d,.]+[kKmM]?)/[\\d,.]+[kKmM]?");
    private static final Pattern DROP = Pattern.compile("RARE DROP! (.+?) \\(\\+(\\d+)%? ?\\S* Magic Find\\)");
    private static final Pattern COINS = Pattern.compile("The ghost's death materialized ([\\d,]+) coins from the mists!");
    private static final Pattern COMBO = Pattern.compile("\\+(\\d+) Kill Combo.*");
    private static final Pattern STEP = Pattern.compile("(\\w{2,16}) (?:activated|completed) a (terminal|device|lever)! \\((\\d)/(\\d)\\)");
    private static final Pattern BLESSING = Pattern.compile("Blessing of (\\w+) ([XVI]+|\\d+)");
    private static final Pattern ROMAN = Pattern.compile("[XVI]+");

    private FightText() { }

    /** O número do marco, ou 0. */
    public static int milestone(String chat) {
        Matcher m = MILESTONE.matcher(chat.strip());
        return m.matches() ? MARKS.indexOf(m.group(1)) + 1 : 0;
    }

    /** Em quanto tempo a Arachne nasce, em ms; -1 se depende do cristal, que se conta pelas partículas; 0 se não é o aviso. */
    public static long arachne(String chat) {
        String text = chat.strip();
        return CALLING.matcher(text).matches() ? 19_000 : CRYSTAL.matcher(text).matches() ? -1 : 0;
    }

    /** O total de fantasmas que o Tab mostra, ou -1. */
    public static long ghosts(String line) {
        Matcher m = GHOST.matcher(line.strip());
        return m.matches() ? Math.round(Digits.amount(m.group(1))) : -1;
    }

    public static Drop drop(String chat) {
        Matcher m = DROP.matcher(chat.strip());
        return m.matches() ? new Drop(m.group(1), Digits.whole(m.group(2))) : null;
    }

    public static long mist(String chat) {
        Matcher m = COINS.matcher(chat.strip());
        return m.matches() ? Digits.large(m.group(1)) : 0;
    }

    /** A sequência de mortes, ou 0. */
    public static int combo(String chat) {
        Matcher m = COMBO.matcher(chat.strip());
        return m.matches() ? Digits.whole(m.group(1)) : 0;
    }

    public static Step step(String chat) {
        Matcher m = STEP.matcher(chat.strip());
        return m.matches() ? new Step(m.group(1), m.group(2), Digits.whole(m.group(3)), Digits.whole(m.group(4))) : null;
    }

    /** "Power 12" para "Blessing of Power XII", ou nulo. */
    public static String[] blessing(String line) {
        Matcher m = BLESSING.matcher(line);
        if (!m.find()) return null;
        String level = m.group(2);
        return new String[] {m.group(1), "" + (ROMAN.matcher(level).matches() ? roman(level) : Digits.whole(level))};
    }

    static int roman(String text) {
        int total = 0;
        int last = 0;
        for (int i = text.length() - 1; i >= 0; i--) {
            int value = text.charAt(i) == 'X' ? 10 : text.charAt(i) == 'V' ? 5 : 1;
            total += value < last ? -value : value;
            last = value;
        }
        return total;
    }
}
