package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As perguntas do Oruo e os três baús, respondidos pelo texto do chat. */
public final class Quiz {
    private static final Pattern CHOICE = Pattern.compile("([ⓐⓑⓒ]) (.+)");
    private static final Pattern DONE = Pattern.compile("\\[STATUE] Oruo the Omniscient: (?:.* answered Question #\\d correctly!|I bestow upon you.*|Yikes.*)");
    private static final Pattern HONEST = Pattern.compile("\\[NPC] ([A-Z][a-z]+): (?:The reward is(?: not in my chest!|n't in any of our chests\\.)"
            + "|My chest (?:doesn't have the reward\\. We are all telling the truth\\.|has the reward and I'm telling the truth!)"
            + "|At least one of them is lying, and the reward is not in [A-Z][a-z]+'s chest!"
            + "|Both of them are telling the truth\\. Also, [A-Z][a-z]+ has the reward in their chest!)");
    private static final Map<String, List<String>> ANSWERS = Map.ofEntries(
            Map.entry("What is the status of The Watcher?", List.of("Stalker")),
            Map.entry("What is the status of Bonzo?", List.of("New Necromancer")),
            Map.entry("What is the status of Scarf?", List.of("Apprentice Necromancer")),
            Map.entry("What is the status of The Professor?", List.of("Professor")),
            Map.entry("What is the status of Thorn?", List.of("Shaman Necromancer")),
            Map.entry("What is the status of Livid?", List.of("Master Necromancer")),
            Map.entry("What is the status of Sadan?", List.of("Necromancer Lord")),
            Map.entry("What is the status of Maxor?", List.of("The Wither Lords")),
            Map.entry("What is the status of Goldor?", List.of("The Wither Lords")),
            Map.entry("What is the status of Storm?", List.of("The Wither Lords")),
            Map.entry("What is the status of Necron?", List.of("The Wither Lords")),
            Map.entry("What is the status of Maxor, Storm, Goldor, and Necron?", List.of("The Wither Lords")),
            Map.entry("Which brother is on the Spider's Den?", List.of("Rick")),
            Map.entry("What is the name of Rick's brother?", List.of("Pat")),
            Map.entry("glass?", List.of("Wool Weaver")), // a pergunta quebra em duas linhas
            Map.entry("What is the name of the person that upgrades pets?", List.of("Kat")),
            Map.entry("What is the name of the lady of the Nether?", List.of("Elle")),
            Map.entry("Which villager in the Village gives you a Rogue Sword?", List.of("Jamie")),
            Map.entry("How many unique minions are there?", List.of("69 Minions")),
            Map.entry("Which of these enemies does not spawn in the Spider's Den?", List.of("Zombie Spider", "Cave Spider", "Wither Skeleton",
                    "Dashing Spooder", "Broodfather", "Night Spider")),
            Map.entry("Which of these monsters only spawns at night?", List.of("Zombie Villager", "Ghast")),
            Map.entry("Which of these is not a dragon in The End?", List.of("Zoomer Dragon", "Weak Dragon", "Stonk Dragon", "Holy Dragon",
                    "Boomer Dragon", "Booger Dragon", "Older Dragon", "Elder Dragon", "Stable Dragon", "Professor Dragon")));

    private List<String> right = List.of();
    private char choice;

    /** @param year o ano do SkyBlock */
    public void message(String line, int year) {
        String text = line.strip();
        if (DONE.matcher(text).matches()) {
            clear();
            return;
        }
        Matcher m = CHOICE.matcher(text);
        if (m.matches()) {
            if (right.contains(m.group(2).strip())) choice = m.group(1).charAt(0);
            return;
        }
        if (!text.endsWith("?")) return;
        List<String> found = text.equals("What SkyBlock year is it?") ? List.of("Year " + year) : ANSWERS.get(text);
        if (found == null) return;
        right = found;
        choice = 0;
    }

    /** 'ⓐ', 'ⓑ', 'ⓒ' ou 0 se não sabe. */
    public char choice() { return choice; }

    public void clear() {
        right = List.of();
        choice = 0;
    }

    /** O nome de quem tem o baú certo, se a frase entrega isso; senão nulo. */
    public static String rewardOwner(String line) {
        Matcher m = HONEST.matcher(line.strip());
        return m.matches() ? m.group(1) : null;
    }
}
