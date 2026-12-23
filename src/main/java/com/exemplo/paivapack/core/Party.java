package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Um grupo da lista "Party Finder". @param open o jogador pode entrar */
public record Party(int members, boolean open, List<String> missing) {
    private static final List<String> CLASSES = List.of("Archer", "Berserk", "Healer", "Mage", "Tank");
    private static final Pattern MEMBER = Pattern.compile(" \\w{1,16}: (\\w+) \\(\\d+\\)");
    private static final Pattern IN_TAB = Pattern.compile("\\[\\d+] (?:\\[[^]]+] )?(\\w{1,16})(?: \\W+)? \\((\\w+)(?: [IVXL0]+)?\\)");

    public static Party read(List<String> lore) {
        List<String> missing = new ArrayList<>(CLASSES);
        int members = 0;
        boolean open = false;
        for (String line : lore) {
            Matcher m = MEMBER.matcher(line);
            if (m.matches()) {
                members++;
                missing.remove(m.group(1));
            }
            open |= line.strip().equals("Click to join!");
        }
        return new Party(members, open, missing);
    }

    static boolean isClass(String name) { return CLASSES.contains(name); }

    /** A classe de cada jogador da corrida, pela lista do Tab. */
    public static Map<String, String> classes(List<String> tab) {
        Map<String, String> all = new HashMap<>();
        for (String line : tab) {
            Matcher m = IN_TAB.matcher(line);
            if (m.matches() && CLASSES.contains(m.group(2))) all.put(m.group(1), m.group(2));
        }
        return all;
    }
}
