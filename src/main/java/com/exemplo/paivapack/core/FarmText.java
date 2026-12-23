package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que a fazenda, o celeiro e o Trapper dizem. */
public final class FarmText {
    /** @param plot o número do lote, ou "The Barn" */
    public record Pests(String plot, int count) {
        /** O que vai depois de /plottp. */
        public String warp() { return plot.equals("The Barn") ? "barn" : plot; }
    }

    public record Animal(String kind, String place) { }

    private static final Pattern PEST = Pattern.compile("\\w+! (A|\\d) \\S+ Pests? ha(?:s|ve) (?:appeared|spawned) in (?:Plot - )?(.+)!");
    private static final Pattern VISITOR = Pattern.compile("(.+) has arrived on your Garden!");
    private static final Pattern ANIMAL = Pattern.compile("\\[NPC] Trevor: You can find your (.+) animal near the (.+)\\.");
    private static final Pattern NEED = Pattern.compile("(.+?)(?: x([\\d,]+))?");
    private static final Pattern HUNTER = Pattern.compile("\\[NPC] Treasure Hunter: (.+)");
    private static final Pattern HIKER = Pattern.compile("\\[NPC] Hungry Hiker: (?:The food I want is|I asked for food that is) (.+)\\.");
    private static final Pattern TRACKED = Pattern.compile("\\b(?:Trackable|Untrackable|Undetected|Endangered|Elusive) (?:Cow|Pig|Sheep|Rabbit|Chicken|Horse)\\b", Pattern.CASE_INSENSITIVE);
    /** Ferramenta e o que ela colhe. */
    private static final String[][] TOOLS = {{"HOE_WHEAT", "WHEAT"}, {"HOE_CARROT", "CARROT_ITEM"}, {"HOE_POTATO", "POTATO_ITEM"},
            {"HOE_CANE", "SUGAR_CANE"}, {"HOE_WARTS", "NETHER_STALK"}, {"HOE_SUNFLOWER", "DOUBLE_PLANT"}, {"HOE_WILD_ROSE", "WILD_ROSE"},
            {"FUNGI_CUTTER", "RED_MUSHROOM"}, {"CACTUS_KNIFE", "CACTUS"}, {"MELON_DICER", "MELON"}, {"PUMPKIN_DICER", "PUMPKIN"},
            {"COCO_CHOPPER", "INK_SACK:3"}};
    private static final Map<String, String> FOODS = Map.of("from a cow", "Cooked Beef", "meat from a fowl", "Cooked Chicken",
            "red on the inside, green on the outside", "Melon Slice", "a cooked potato", "Baked Potato", "a stew", "Rabbit Stew",
            "a grilled meat", "Cooked Porkchop", "red and crunchy", "Apple", "made of wheat", "Bread");
    private static final Map<String, int[]> TREASURES = Map.ofEntries(
            at("There's a treasure chest somewhere in a small cave in the gorge.", 258, 70, -492),
            at("I was in the desert earlier, and I saw something near a red sand rock.", 357, 82, -319),
            at("There's this guy who collects animals to experiment on, I think I saw something near his house.", 259, 184, -564),
            at("There's a small house in the gorge, I saw some treasure near there.", 297, 87, -562),
            at("There's this guy who says he has the best sheep in the world. I think I saw something around his hut.", 392, 85, -372),
            at("I spotted something by an odd looking mushroom on one of the ledges in the Mushroom Gorge, you should check it out.", 305, 73, -557),
            at("There are some small ruins out in the desert, might want to check them out.", 320, 102, -471),
            at("Some dirt was kicked up by the water pool in the overgrown Mushroom Cave. Have a look over there.", 234, 56, -410),
            at("There are some old stone structures in the Mushroom Gorge, give them a look.", 223, 54, -503),
            at("In the Mushroom Gorge where blue meets the ceiling and floor, you will find what you are looking for.", 205, 42, -527),
            at("There was a haystack with a crop greener than usual around it, I think there is something near there.", 334, 82, -389),
            at("There's a single piece of tall grass growing in the desert, I saw something there.", 283, 76, -363),
            at("I saw some treasure by a cow skull near the village.", 141, 77, -397),
            at("Near a melon patch inside a tunnel in the mountain I spotted something.", 257, 100, -569),
            at("I saw something near a farmer's cart, you should check it out.", 155, 90, -591),
            at("I remember there was a stone pillar made only of cobblestone in the oasis, could be something there.", 122, 66, -409),
            at("I thought I saw something near the smallest stone pillar in the oasis.", 94, 65, -455),
            at("I found something by a mossy stone pillar in the oasis, you should take a look.", 179, 93, -537),
            at("Down in the glowing Mushroom Cave, there was a weird looking mushroom, check it out.", 182, 44, -451),
            at("Something caught my eye by the red sand near the bridge over the gorge.", 306, 105, -489),
            at("I seem to recall seeing something near the well in the village.", 170, 77, -375),
            at("I was down near the lower oasis yesterday, I think I saw something under the bridge.", 142, 69, -448),
            at("I was at the upper oasis today, I recall seeing something on the cobblestone stepping stones.", 188, 77, -459));

    private FarmText() { }

    private static Map.Entry<String, int[]> at(String hint, int x, int y, int z) { return Map.entry(hint, new int[] {x, y, z}); }

    public static Pests pests(String message) {
        Matcher m = PEST.matcher(message.strip());
        return m.matches() ? new Pests(m.group(2), m.group(1).equals("A") ? 1 : Digits.whole(m.group(1))) : null;
    }

    public static String visitor(String message) { return first(VISITOR, message); }

    public static Animal animal(String message) {
        Matcher m = ANIMAL.matcher(message.strip());
        return m.matches() ? new Animal(m.group(1), m.group(2)) : null;
    }

    public static boolean tracked(String sign) { return TRACKED.matcher(sign).find(); }

    /** Onde está o tesouro da dica, ou nulo. */
    public static int[] treasure(String message) {
        String hint = first(HUNTER, message);
        return hint == null ? null : TREASURES.get(hint);
    }

    public static String food(String message) {
        String hint = first(HIKER, message);
        return hint == null ? null : FOODS.get(hint);
    }

    /** O código do que a ferramenta colhe, ou nulo. */
    public static String crop(String tool) {
        for (String[] t : TOOLS) if (tool.contains(t[0])) return t[1];
        return null;
    }

    /** O que o visitante pede, lido do botão de aceitar. */
    public static Map<String, Integer> needs(List<String> lore) {
        Map<String, Integer> all = new LinkedHashMap<>();
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Items Required")) inside = true;
            else if (inside && text.isEmpty()) break;
            else if (inside) {
                Matcher m = NEED.matcher(text);
                if (m.matches()) all.merge(m.group(1), m.group(2) == null ? 1 : Digits.whole(m.group(2)), Integer::sum);
            }
        }
        return all;
    }

    public static String kind(String kind) {
        return switch (kind.toUpperCase()) {
            case "TRACKABLE" -> t("Rastreável", "Trackable");
            case "UNTRACKABLE" -> t("Difícil de rastrear", "Untrackable");
            case "UNDETECTED" -> t("Não detectado", "Undetected");
            case "ENDANGERED" -> t("Ameaçado", "Endangered");
            case "ELUSIVE" -> t("Esquivo", "Elusive");
            default -> kind;
        };
    }

    private static String first(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }
}
