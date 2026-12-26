package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As perguntas do Oruo e os três baús, respondidos pelo texto do chat. */
public final class Quiz {
    private static final Pattern CHOICE = Pattern.compile("([ⓐⓑⓒ])\\s*(.+)");
    private static final Pattern DONE = Pattern.compile("\\[STATUE] Oruo the Omniscient: (?:.* answered .+ correctly!|I am Oruo.*|.*chose the wrong answer!.*|I bestow upon you.*|Yikes.*)");
    private static final Pattern HONEST = Pattern.compile("\\[NPC] ([A-Z][a-z]+): (?:The reward is(?: not in my chest!|n't in any of our chests\\.?)"
            + "|My chest (?:doesn't have the reward\\. We are all telling the truth\\.?|has the reward and I'm telling the truth!)"
            + "|At least one of them is lying, and the reward is not in [A-Z][a-z]+'s chest[.!]?"
            + "|Both of them are telling the truth\\. Also, [A-Z][a-z]+ has the reward in their chest[.!]?)");
    /** As frases de quem não tem o prêmio. */
    private static final Pattern EMPTY = Pattern.compile("\\[NPC] ([A-Z][a-z]+): (?:One of us is telling the truth!"
            + "|They are both telling the truth[.,] [Tt]he reward (?:isn't|is) in [A-Z][a-z]+'s chest\\.?|We are all telling the truth!"
            + "|[A-Z][a-z]+ is telling the truth(?: and the reward is in his chest)?\\.?"
            + "|My chest doesn't have the reward\\. At least one of the others is telling the truth!|One of the others is lying\\.?"
            + "|They are both lying, the reward is in my chest!|The reward is in my chest[.!]?|The reward is not in my chest\\. They are both lying\\.?"
            + "|My chest has the reward[.!]?)");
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
            Map.entry("What is the name of the vendor in the Hub who sells stained", List.of("Wool Weaver")), // a pergunta quebra em duas linhas
            Map.entry("How many total Fairy Souls are there?", List.of("295 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Backwater Bayou?", List.of("5 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Spider's Den?", List.of("19 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Spiders Den?", List.of("19 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in The End?", List.of("12 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in The Farming Islands?", List.of("20 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Crimson Isle?", List.of("29 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in The Park?", List.of("12 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Deep Caverns?", List.of("22 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Jerry's Workshop?", List.of("5 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Hub?", List.of("81 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in The Hub?", List.of("81 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Dungeon Hub?", List.of("7 Fairy Souls")),
            Map.entry("How many Fairy Souls are there in Golemforge?", List.of("15 Fairy Souls")),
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
    private String answer = "";
    /** Quantas opções desta pergunta já passaram. */
    private int read;
    /** O ano esperado, só na pergunta do ano; e quanto a melhor opção até agora erra dele. */
    private int year;
    private int off;

    /** @param year o ano do SkyBlock */
    public void message(String line, int year) {
        String text = line.strip();
        if (DONE.matcher(text).matches()) {
            clear();
            return;
        }
        Matcher m = CHOICE.matcher(text);
        if (m.matches()) {
            if (right.isEmpty()) return;
            read++;
            String option = m.group(2).strip();
            int far = this.year == 0 ? 0 : Math.abs(Digits.whole(option.replaceAll("\\D", "")) - this.year);
            if (this.year == 0 ? right.stream().noneMatch(r -> plain(r).equals(plain(option))) : choice != 0 && far >= off) return;
            off = far;
            choice = m.group(1).charAt(0);
            answer = option;
            return;
        }
        List<String> found = text.equals("What SkyBlock year is it?") ? List.of("Year " + year) : null;
        for (var e : ANSWERS.entrySet()) if (found == null && plain(text).contains(plain(e.getKey()))) found = e.getValue();
        if (found == null) return;
        clear();
        right = found;
        this.year = text.equals("What SkyBlock year is it?") ? year : 0;
    }

    /** 'ⓐ', 'ⓑ', 'ⓒ' ou 0 se não sabe. */
    public char choice() { return choice; }

    /** As três opções desta pergunta já passaram. */
    public boolean complete() { return read >= 3; }

    /** A pergunta é conhecida, mas nenhuma das três opções é a resposta que se sabe: o jogo mudou. */
    public boolean lost() { return complete() && choice == 0; }

    /** O texto da resposta escolhida. */
    public String answer() { return answer; }

    /** O jogo ora escreve "Spider's", ora "Spiders". */
    private static String plain(String text) { return text.replaceAll("['’]", "").strip().toLowerCase(java.util.Locale.ROOT); }

    public void clear() {
        right = List.of();
        choice = 0;
        read = 0;
        year = 0;
    }

    /** O nome de quem tem o baú certo, se a frase entrega isso; senão nulo. */
    public static String rewardOwner(String line) {
        Matcher m = HONEST.matcher(line.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** O nome de quem com certeza não tem o prêmio, ou nulo. */
    public static String emptyOwner(String line) {
        Matcher m = EMPTY.matcher(line.strip());
        return m.matches() ? m.group(1) : null;
    }
}
