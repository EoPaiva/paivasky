package com.exemplo.paivapack.core;

import java.util.List;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O número que resume um item: nível do pet, da skill, da coleção, do minion, do livro, ano do bolo. */
public final class SlotText {
    /** @param max já não sobe mais */
    public record Tag(String text, boolean max) { }

    private static final Pattern BRACKET = Pattern.compile("(?:⭐ ?)?\\[Lvl (\\d+)] (.*)");
    private static final Pattern MINION = Pattern.compile(".* Minion ([IVXLCDM]+)");
    private static final Pattern PERK = Pattern.compile("Level (\\d+)(/\\d+)?.*");
    private static final Pattern ESSENCE = Pattern.compile("(?:You currently own|Your \\w+ Essence:) ([\\d,]+)");
    private static final Pattern TUNING = Pattern.compile("Stat has: (\\d+) points?");
    private static final Pattern BONUS = Pattern.compile("(?:Current Bonus|Strength Gain|Intelligence Bonus): \\+?([\\d.]+).*");
    private static final Pattern LEVELED_MENU = Pattern.compile("Your Skills|.*Collections?|.*Bestiary.*|Fishing ➜ .*|Crop Milestones|Community Shop|Dungeoneering");
    private static final List<String> MAXED = List.of("Max Skill level reached!", "MAXED OUT", "Max tier reached!", "Maxed out!", "Overall Progress: 100%");

    private SlotText() { }

    /**
     * @param item id do Minecraft, sem "minecraft:"
     * @param data um número guardado no item; zero se não há
     * @return nulo se não há nada a dizer
     */
    public static Tag of(String title, String item, String name, List<String> lore, ToIntFunction<String> data) {
        Matcher pet = BRACKET.matcher(name);
        if (pet.matches()) {
            // No máximo não há o que saber, e a tela fica limpa
            boolean full = pet.group(1).equals("200") || pet.group(1).equals("100") && !pet.group(2).contains("Golden Dragon") && !pet.group(2).contains("Jade Dragon");
            return full ? null : new Tag(pet.group(1), false);
        }
        if (data.applyAsInt("new_years_cake") > 0) return new Tag("" + data.applyAsInt("new_years_cake"), false);
        if (data.applyAsInt("potion_level") > 0) return new Tag("" + data.applyAsInt("potion_level"), false);
        Matcher minion = MINION.matcher(name);
        if (minion.matches()) return tag(Roman.of(minion.group(1)), false);
        if (item.equals("enchanted_book")) return tag(Roman.last(name.equals("Enchanted Book") && !lore.isEmpty() ? lore.getFirst().strip() : name), false);
        if (title.startsWith("Heart of the ")) {
            Matcher perk = PERK.matcher(lore.isEmpty() ? "" : lore.getFirst().strip());
            return perk.matches() ? new Tag(perk.group(1), perk.group(2) == null) : null;
        }
        if (LEVELED_MENU.matcher(title).matches()) return tag(Roman.last(name), lore.stream().anyMatch(l -> MAXED.stream().anyMatch(l::contains)));
        for (String line : lore) {
            String text = line.strip();
            Matcher m = ESSENCE.matcher(text);
            if (m.matches() && name.contains("Essence")) return new Tag(Prices.format(Digits.real(m.group(1))), false);
            m = TUNING.matcher(text);
            if (m.matches()) return new Tag(m.group(1), false);
            m = BONUS.matcher(text);
            if (m.matches()) return new Tag(m.group(1), false);
        }
        return null;
    }

    private static Tag tag(int level, boolean max) { return level > 0 ? new Tag("" + level, max) : null; }
}
