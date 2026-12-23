package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os pedidos da facção e dos NPCs da Crimson Isle. */
public final class CrimsonText {
    public record Quest(String name, int amount, boolean done) { }

    /** O que o NPC quer. @param id como o comando do sack chama */
    public record Wish(String who, String item, String id) { }

    private static final Pattern QUEST = Pattern.compile("([✖✔]) (.+?)(?: x(\\d+))?");
    private static final Pattern PABLO = Pattern.compile("\\[NPC] Pablo: (?:✆ )?(?:Are you available\\? I desperately need an? ([\\w ]+) today\\."
            + "|Bring me that ([\\w ]+) as soon as you can!|Could you bring me an? ([\\w ]+)\\?|I really need an? ([\\w ]+) today, do you have one you could spare\\?)");
    private static final Pattern SIRIH = Pattern.compile("\\[NPC] Sirih:(?: ✆)? Oink\\.");
    private static final Pattern AVORIUS = Pattern.compile("\\[NPC] Avorius: (?:I am quite thirsty all the time.*|There is no sunlight either.*|Why are you looking at me that way\\?.*)");

    private CrimsonText() { }

    /** @param section as linhas de "Faction Quests" no Tab */
    public static List<Quest> quests(List<String> section) {
        List<Quest> quests = new ArrayList<>();
        for (String line : section) {
            Matcher m = QUEST.matcher(line.strip());
            if (m.matches()) quests.add(new Quest(m.group(2), m.group(3) == null ? 1 : Digits.whole(m.group(3)), m.group(1).equals("✔")));
        }
        return quests;
    }

    public static Wish wish(String chat) {
        String text = chat.strip();
        Matcher m = PABLO.matcher(text);
        if (m.matches()) for (int i = 1; i <= m.groupCount(); i++) if (m.group(i) != null) return new Wish("Pablo", m.group(i), m.group(i));
        if (SIRIH.matcher(text).matches()) return new Wish("Sirih", "Sulphur", "SULPHUR_ORE");
        return AVORIUS.matcher(text).matches() ? new Wish("Avorius", "Cup of Blood", "CUP_OF_BLOOD") : null;
    }
}
