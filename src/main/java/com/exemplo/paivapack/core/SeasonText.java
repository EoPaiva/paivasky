package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o jogo escreve nos eventos do ano: caça aos coelhos, carnaval, Halloween, inverno. */
public final class SeasonText {
    /** @param fresh um coelho novo; os repetidos viram chocolate */
    public record Rabbit(boolean fresh, long chocolate) { }

    private static final Pattern FOUND = Pattern.compile("HOPPITY'S HUNT You found a Chocolate (\\S+) Egg .*");
    private static final Pattern BORN = Pattern.compile("HOPPITY'S HUNT A Chocolate (\\S+) Egg has appeared!");
    private static final Pattern TAKEN = Pattern.compile("You have already collected this Chocolate (\\S+) Egg!.*");
    private static final Pattern FRESH = Pattern.compile("NEW RABBIT! .*");
    private static final Pattern AGAIN = Pattern.compile("DUPLICATE RABBIT! \\+([\\d,]+) Chocolate");
    private static final Pattern FROZEN = Pattern.compile("FROZEN TREASURE! You found (?:an? )?(.+?)!?");
    private static final Pattern COUNT = Pattern.compile("(?:([\\d,]+)x (.+)|(.+) x([\\d,]+))");
    private static final Pattern ORB = Pattern.compile("SHINY! You received a Shiny Token(?:,| and) (.+) from the Shiny Pig's orb!");
    private static final Pattern FEAR = Pattern.compile("\\s*Fear: \\D*([\\d,]+).*");
    private static final Pattern BOTTLE = Pattern.compile("You consumed a Refined Bottle of Jyrre .* for (\\d+)m!");
    private static final Pattern DRAKE = Pattern.compile("WOAH! .+ summoned (?:a Reindrake|TWO Reindrakes) from the depths!");
    private static final Pattern TREASURE = Pattern.compile("TREASURE! There is an? (.+) nearby\\.");
    private static final Pattern ANCHOR = Pattern.compile("ANCHOR! There is an? (.+) nearby\\.");
    private static final Pattern NOTHING = Pattern.compile("(?:TREASURE|ANCHOR)! There are no fruits nearby!");
    private static final Pattern MINES = Pattern.compile("MINES! There (?:is|are) (\\d+) bombs? hidden nearby\\.");
    private static final Pattern SHOWN = Pattern.compile("([A-Za-z ]+?)(?: \\(\\+\\d+\\))?");
    private static final Pattern STEP = Pattern.compile("(.+?)(?: x([\\d,]+))?");

    private SeasonText() { }

    private static int meal(Pattern p, String chat) {
        Matcher m = p.matcher(chat);
        return m.matches() ? Eggs.of(m.group(1)) : -1;
    }

    /** @return a refeição do ovo achado, ou do que já tinha sido pego; -1 se não é isso */
    public static int found(String chat) { return Math.max(meal(FOUND, chat), meal(TAKEN, chat)); }

    public static int born(String chat) { return meal(BORN, chat); }

    public static Rabbit rabbit(String chat) {
        Matcher m = AGAIN.matcher(chat);
        if (m.matches()) return new Rabbit(false, Digits.large(m.group(1)));
        return FRESH.matcher(chat).matches() ? new Rabbit(true, 0) : null;
    }

    /** O que saiu de um bloco de gelo, em nome e quantidade. */
    public static Map.Entry<String, Integer> frozen(String chat) {
        if (chat.startsWith("COMPACT! You found an Enchanted Ice!")) return Map.entry("Enchanted Ice", 1);
        Matcher m = FROZEN.matcher(chat);
        return m.matches() ? amount(m.group(1)) : null;
    }

    /** "16x Enchanted Potato", "Ice Bait x16" ou só o nome. */
    public static Map.Entry<String, Integer> amount(String text) {
        Matcher m = COUNT.matcher(text.strip());
        if (!m.matches()) return Map.entry(text.strip(), 1);
        return m.group(2) != null ? Map.entry(m.group(2), Digits.whole(m.group(1))) : Map.entry(m.group(3), Digits.whole(m.group(4)));
    }

    /** O prêmio do porco brilhante, além da ficha. */
    public static String orb(String chat) {
        Matcher m = ORB.matcher(chat);
        return m.matches() ? m.group(1).replaceFirst("^and ", "") : null;
    }

    /** Baús que só alguns segundos ficam no chão. */
    public static String chest(String chat) {
        return chat.startsWith("SPOOKY! A Trick or Treat Chest has appeared") ? "Trick or Treat Chest"
                : chat.startsWith("PARTY! A Party Chest has appeared") ? "Party Chest" : null;
    }

    public static int fear(List<String> tab) {
        for (String line : tab) {
            Matcher m = FEAR.matcher(line);
            if (m.matches()) return Digits.whole(m.group(1));
        }
        return 0;
    }

    /** Quanto demora entre um Primal Fear e outro. */
    public static long fearRest(int fear) { return Math.max(0, 360_000L - 3000L * fear); }

    /** @return minutos do efeito, ou 0 */
    public static int bottle(String chat) {
        Matcher m = BOTTLE.matcher(chat);
        return m.matches() ? Digits.whole(m.group(1)) : 0;
    }

    public static boolean drake(String chat) { return DRAKE.matcher(chat).matches(); }

    // ---- frutas do carnaval

    /** Passa a pista do chat para o campo. @return se era uma pista */
    public static boolean clue(String chat, FruitDig field) {
        Matcher m = MINES.matcher(chat);
        if (m.matches()) {
            field.bombs(Digits.whole(m.group(1)));
            return true;
        }
        if (NOTHING.matcher(chat).matches()) {
            field.named(null, true);
            return true;
        }
        for (boolean most : new boolean[] {true, false}) {
            m = (most ? TREASURE : ANCHOR).matcher(chat);
            FruitDig.Thing thing = m.matches() ? FruitDig.Thing.of(m.group(1)) : null;
            if (thing == null) continue;
            field.named(thing, most);
            return true;
        }
        return false;
    }

    public static FruitDig.Thing shown(String name) {
        Matcher m = SHOWN.matcher(name.strip());
        return m.matches() ? FruitDig.Thing.of(m.group(1)) : null;
    }

    // ---- cozido das bruxas

    /** O ingrediente que um pedido quer, pela descrição; nulo se já foi feito. */
    public static Map.Entry<String, Integer> stew(List<String> lore) {
        for (int i = 0; i + 1 < lore.size(); i++) {
            if (!lore.get(i).strip().startsWith("Requires")) continue;
            if (lore.stream().anyMatch(l -> l.contains("already eaten this stew"))) return null;
            Matcher m = STEP.matcher(lore.get(i + 1).strip());
            if (m.matches()) return Map.entry(m.group(1), m.group(2) == null ? 1 : Digits.whole(m.group(2)));
        }
        return null;
    }
}
