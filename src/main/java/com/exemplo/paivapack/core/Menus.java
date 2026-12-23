package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Textos do SkyBlock que dizem qual equipamento e qual pet estão em uso. */
public final class Menus {
    public enum Kind { EQUIPMENT, SETS, PETS }

    private static final String PAGE = "(?:\\(\\d+/\\d+\\) )?";
    private static final Pattern EQUIPMENT = Pattern.compile("Stats & Equipment.*|" + PAGE + "Loadouts");
    private static final Pattern SETS = Pattern.compile(PAGE + "Equipment Sets");
    private static final Pattern PETS = Pattern.compile(PAGE + "Pets");
    private static final Pattern PET = Pattern.compile("(?:⭐ )?\\[Lvl \\d+] (.+?)(?: ✦)?");
    private static final Pattern LEVEL = Pattern.compile("(?:⭐ )?\\[Lvl (\\d+)] .+");
    private static final Pattern SUMMONED = Pattern.compile("You summoned your (.+?)(?: ✦)?!");
    private static final Pattern AUTOPET = Pattern.compile("Autopet equipped your \\[Lvl \\d+] (.+?)(?: ✦)?! VIEW RULE");
    private static final Pattern DESPAWNED = Pattern.compile("You despawned your .+!");
    private static final Pattern PROFILE = Pattern.compile("Profile ID: ([0-9a-f-]{36})");

    private Menus() { }

    public static Kind kind(String title) {
        if (EQUIPMENT.matcher(title).matches()) return Kind.EQUIPMENT;
        if (SETS.matcher(title).matches()) return Kind.SETS;
        return PETS.matcher(title).matches() ? Kind.PETS : null;
    }

    /**
     * Posição das quatro peças em uma coluna do menu, de cima para baixo; -1 é lugar vazio.
     * Nulo se o menu ainda não chegou inteiro.
     */
    public static List<Integer> equipmentSlots(Map<Integer, String> names, int column) {
        List<Integer> found = new ArrayList<>();
        for (int slot = column; slot < 54 && found.size() < 4; slot += 9) {
            String name = names.getOrDefault(slot, "").strip().toLowerCase(Locale.ROOT);
            if (name.isEmpty()) continue;
            found.add(name.startsWith("empty") || name.startsWith("slot ") ? -1 : slot);
        }
        return found.size() == 4 ? found : null;
    }

    public static String petName(String itemName) { return first(PET, itemName); }

    public static String petLevel(String itemName) { return first(LEVEL, itemName); }

    public static String petSummoned(String chat) {
        String name = first(SUMMONED, chat);
        return name != null ? name : first(AUTOPET, chat);
    }

    public static boolean petDespawned(String chat) { return DESPAWNED.matcher(chat.strip()).matches(); }

    public static String profileId(String chat) { return first(PROFILE, chat); }

    private static String first(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }
}
