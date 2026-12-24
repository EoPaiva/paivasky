package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A resposta do {@code /pl}, lida linha por linha. */
public final class PartyList {
    /** O que fazer com uma linha do chat enquanto a resposta chega. */
    public enum Step { NOT_MINE, PART, DONE }

    private static final Pattern COUNT = Pattern.compile("Party Members \\((\\d+)\\)");
    private static final Pattern ROLE = Pattern.compile("Party (Leader|Moderators|Members): (.+)");
    private static final Pattern PERSON = Pattern.compile("(?:\\[[^]]+] )?(\\w{1,16})(?: [●•])?");
    private static final Pattern RULE = Pattern.compile("[-▬]{10,}");

    private String leader = "";
    private final List<String> others = new ArrayList<>();
    private int count;

    public String leader() { return leader; }

    /** Todos menos o líder. */
    public List<String> others() { return others; }

    /** A resposta já começou. */
    public boolean started() { return count > 0; }

    /** Todos os que a primeira linha contou já foram lidos. */
    public boolean complete() { return count > 0 && !leader.isEmpty() && 1 + others.size() == count; }

    public Step read(String line) {
        String text = line.strip();
        if (text.isEmpty()) return Step.PART;
        if (RULE.matcher(text).matches()) return count > 0 ? Step.DONE : Step.PART;
        Matcher m = COUNT.matcher(text);
        if (m.matches()) {
            count = Digits.whole(m.group(1));
            return Step.PART;
        }
        m = ROLE.matcher(text);
        if (count == 0 || !m.matches()) return Step.NOT_MINE;
        List<String> names = names(m.group(2));
        if (names.isEmpty()) return Step.NOT_MINE;
        if (m.group(1).equals("Leader")) leader = names.getFirst();
        else others.addAll(names);
        return Step.PART;
    }

    private static List<String> names(String text) {
        List<String> all = new ArrayList<>();
        Matcher m = PERSON.matcher(text);
        while (m.find()) all.add(m.group(1));
        return all;
    }
}
