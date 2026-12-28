package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Placas e mensagens de slayer, End, Crimson Isle, Kuudra e Diana. */
public final class CombatText {
    /** @param max zero se a placa só diz a vida de agora */
    public record Health(String name, double now, double max) { }

    public enum Kuudra { NONE, SUPPLIES, FIGHT, LAIR }

    private static final Pattern PILLAR = Pattern.compile("(\\d+)s \\d+ hits");
    private static final Map<String, Integer> ATTUNEMENT = Map.of("ASHEN", 0x9A9A9A, "SPIRIT", 0xFFFFFF, "CRYSTAL", 0x5FD0E6,
            "AURIC", 0xFFD58A, "IMMUNE", 0xFF8A8A);
    private static final List<String> MINIBOSSES = List.of("Revenant Sycophant", "Revenant Champion", "Deformed Revenant",
            "Atoned Champion", "Atoned Revenant", "Tarantula Vermin", "Tarantula Beast", "Mutant Tarantula", "Primordial Jockey",
            "Primordial Viscount", "Pack Enforcer", "Sven Follower", "Sven Alpha", "Follower Soul", "Primal Soul", "Voidling Devotee", "Voidling Radical",
            "Voidcrazed Maniac", "Flare Demon", "Kindleheart Demon", "Burningsoul Demon");
    public static final List<String> SLAYERS = List.of("Revenant Horror", "Atoned Horror", "Tarantula Broodfather", "Primordial Broodfather", "Conjoined Brood",
            "Sven Packmaster", "Packmaster Soul", "Voidgloom Seraph", "Inferno Demonlord", "Bloodfiend");
    private static final List<String> BOSSES = List.of("Arachne", "Bladesoul", "Mage Outlaw", "Barbarian Duke X", "Ashfang", "Magma Boss",
            "Kuudra", "Vanquisher", "Endstone Protector", "End Stone Protector", "Headless Horseman", "Magma Cube Boss");
    private static final List<String> RARE = List.of("Minos Inquisitor", "King Minos", "Manticore", "Sphinx");
    private static final Pattern HEALTH = Pattern.compile("([\\d,.]+[kMBT]?)(?:/([\\d,.]+[kMBT]?))?❤");
    private static final Pattern PROGRESS = Pattern.compile("\\(?([\\d,.]+k?)/([\\d,.]+k?)\\)? (?:Combat XP|Kills)");
    private static final Pattern QUEST = Pattern.compile("(?:" + String.join("|", SLAYERS) + ") [IVX]+");
    private static final Pattern RISING = Pattern.compile("BEWARE - (.+) Is Spawning\\.");
    private static final Pattern DOWN = Pattern.compile("(.+) DOWN!");
    private static final Pattern CALLING = Pattern.compile("placed an? Arachne's (?:Calling|Crystal)!.*?(?:\\((\\d)/4\\))?$");
    private static final Pattern DOJO = Pattern.compile("Test of (\\w+) OBJECTIVES");
    private static final Pattern DUG = Pattern.compile("(?:You dug out a Griffin Burrow!|You finished the Griffin burrow chain!) \\((\\d+)/(\\d+)\\)");
    private static final Pattern CREATURE = Pattern.compile("\\w[\\w ]*! You dug out an? (.+)!");

    private CombatText() { }

    /** Segundos para o pilar de fogo explodir, ou -1. */
    public static int pillar(String sign) {
        Matcher m = PILLAR.matcher(sign.strip());
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** A sintonia que a placa pede, ou nulo. */
    public static String attunement(String sign) {
        for (String name : ATTUNEMENT.keySet()) if (sign.contains(name)) return name;
        return null;
    }

    public static int color(String attunement) { return ATTUNEMENT.get(attunement); }

    public static String miniboss(String sign) { return first(MINIBOSSES, sign); }

    public static String rareCreature(String sign) { return first(RARE, sign); }

    private static String first(List<String> names, String sign) {
        for (String name : names) if (sign.contains(name)) return name;
        return null;
    }

    /** A vida de um boss conhecido, ou nulo. */
    public static Health health(String sign) {
        String name = first(SLAYERS, sign);
        if (name == null) name = first(BOSSES, sign);
        if (name == null || sign.contains(name + " ") && first(List.of("Follower", "Underling", "Acolyte", "Keeper", "Brood"), sign) != null
                && !SLAYERS.contains(name)) return null;
        Matcher m = HEALTH.matcher(sign);
        if (!m.find()) return null;
        return new Health(name, amount(m.group(1)), m.group(2) == null ? 0 : amount(m.group(2)));
    }

    static double amount(String text) {
        String digits = text.replace(",", "");
        double times = switch (digits.charAt(digits.length() - 1)) {
            case 'k' -> 1e3;
            case 'M' -> 1e6;
            case 'B' -> 1e9;
            case 'T' -> 1e12;
            default -> 1;
        };
        try {
            return Digits.real(times == 1 ? digits : digits.substring(0, digits.length() - 1)) * times;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** O boss escolhido e o nível, como no placar. Nulo sem missão. */
    public static String quest(List<String> board) {
        for (String line : board) {
            Matcher m = QUEST.matcher(line); // a linha do placar pode trazer sobras no fim
            if (m.find()) return m.group();
        }
        return null;
    }

    /** De 0 a 1, ou -1 se o placar não mostra. */
    public static double progress(List<String> board) {
        for (String line : board) {
            Matcher m = PROGRESS.matcher(line.strip());
            if (m.lookingAt() && amount(m.group(2)) > 0) return amount(m.group(1)) / amount(m.group(2));
        }
        return -1;
    }

    public static String rising(String chat) {
        Matcher m = RISING.matcher(chat.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** O miniboss da Crimson Isle que morreu, ou nulo. A mensagem dele vem em maiúsculas. */
    public static String down(String chat) {
        Matcher m = DOWN.matcher(chat.strip());
        if (!m.matches()) return null;
        for (String name : List.of("Bladesoul", "Mage Outlaw", "Barbarian Duke X", "Ashfang", "Magma Boss")) {
            if (name.equalsIgnoreCase(m.group(1))) return name;
        }
        return null;
    }

    /** Quantos chamados da Arachne já foram postos, 4 para o cristal, ou zero. */
    public static int arachne(String chat) {
        Matcher m = CALLING.matcher(chat.strip());
        return !m.find() ? 0 : m.group(1) == null ? 4 : Digits.whole(m.group(1));
    }

    /** O teste do dojo que vai começar, ou nulo. */
    public static String dojo(String chat) {
        Matcher m = DOJO.matcher(chat.strip());
        return m.matches() ? m.group(1) : null;
    }

    public static boolean dojoOver(String chat) { return chat.strip().matches("CHALLENGE (?:COMPLETED|FAILED)"); }

    /** Nulo se a mensagem não muda a fase. */
    public static Kuudra kuudra(String chat) {
        if (!chat.startsWith("[NPC] Elle: ")) return null;
        if (chat.contains("All of the supplies fell into the lava!")) return Kuudra.SUPPLIES;
        if (chat.contains("The Ballista is finally ready!")) return Kuudra.FIGHT;
        if (chat.contains("SURELY THAT'S IT!")) return Kuudra.NONE;
        return chat.contains("Is this Kuudra's real lair?") ? Kuudra.LAIR : null;
    }

    /** Qual buraco da corrente foi cavado e quantos são, ou nulo. */
    public static int[] burrow(String chat) {
        Matcher m = DUG.matcher(chat.strip());
        return m.matches() ? new int[] {Digits.whole(m.group(1)), Digits.whole(m.group(2))} : null;
    }

    /** O mob que saiu do buraco, ou nulo. */
    public static String creature(String chat) {
        Matcher m = CREATURE.matcher(chat.strip());
        return m.matches() && !m.group(1).startsWith("Griffin") ? m.group(1) : null;
    }
}
