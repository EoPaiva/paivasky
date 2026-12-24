package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Um grupo da lista "Party Finder".
 *
 * @param open  o jogador pode entrar
 * @param floor como "F7" ou "M7"; vazio se não é de dungeon
 */
public record Party(boolean open, List<String> missing, String floor, List<Person> people) {
    public record Person(String name, String role, int level) { }

    private static final List<String> CLASSES = List.of("Archer", "Berserk", "Healer", "Mage", "Tank");
    private static final Pattern MEMBER = Pattern.compile(" (\\w{1,16}): (\\w+) \\((\\d+)\\)");
    private static final Pattern FLOOR = Pattern.compile("Floor: (?:Floor )?(\\w+)");
    private static final List<String> ROMAN = List.of("I", "II", "III", "IV", "V", "VI", "VII");
    private static final Pattern IN_TAB = Pattern.compile("\\[\\d+] (?:\\[[^]]+] )?(\\w{1,16})(?: \\W+)? \\((\\w+)(?: [IVXL0]+)?\\)");

    public static Party read(List<String> lore) {
        List<String> missing = new ArrayList<>(CLASSES);
        List<Person> people = new ArrayList<>();
        boolean master = false;
        String floor = "";
        boolean open = false;
        for (String line : lore) {
            Matcher m = MEMBER.matcher(line);
            if (m.matches()) {
                people.add(new Person(m.group(1), m.group(2), Digits.whole(m.group(3))));
                missing.remove(m.group(2));
            }
            master |= line.startsWith("Dungeon: Master Mode");
            Matcher f = FLOOR.matcher(line.strip());
            if (f.matches()) floor = f.group(1).equals("Entrance") ? "E" : "" + (ROMAN.contains(f.group(1)) ? ROMAN.indexOf(f.group(1)) + 1 : Digits.whole(f.group(1)));
            open |= line.strip().equals("Click to join!");
        }
        return new Party(open, missing, floor.isEmpty() || floor.equals("E") ? floor : (master ? "M" : "F") + floor, people);
    }

    public int members() { return people.size(); }

    static boolean isClass(String name) { return CLASSES.contains(name); }

    /** A classe de cada jogador vivo da corrida, na ordem da lista do Tab. */
    public static Map<String, String> classes(List<String> tab) {
        Map<String, String> all = new LinkedHashMap<>();
        for (String line : tab) {
            Matcher m = IN_TAB.matcher(line);
            if (m.matches() && CLASSES.contains(m.group(2))) all.put(m.group(1), m.group(2));
        }
        return all;
    }
}
