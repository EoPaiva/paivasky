package com.exemplo.paivapack.core;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uma peça em uso e o que ela dá.
 *
 * @param group   "SWORD", "BOW", "ARMOR", "EQUIPMENT" ou vazio
 * @param type    a última palavra da descrição, como "BOOTS"
 * @param rarity  de 0, comum, a 6, divino
 * @param stats   o que ela dá fora da dungeon
 * @param dungeon o mesmo dentro da dungeon; igual a {@code stats} se a peça não é de lá
 * @param gems    encaixe e qualidade, como o jogo guarda
 * @param open    encaixes já abertos
 */
public record WornItem(String id, String name, String group, String type, int rarity, Map<Stat, Double> stats, Map<Stat, Double> dungeon, String reforge,
        Map<String, Integer> counts, Map<String, Integer> enchants, Map<String, String> gems, List<String> open) {
    /** Os atributos que entram nas contas, com o código das tabelas. */
    public enum Stat {
        HP("Health"), DEF("Defense"), STR("Strength"), CC("Crit Chance"), CD("Crit Damage"), INT("Intelligence"), DMG("Damage"), AD("Ability Damage");

        public final String label;

        Stat(String label) { this.label = label; }

        /** O nível de Catacombs não aumenta estes. */
        boolean flat() { return this == CC || this == AD; }

        static Stat named(String name) {
            for (Stat s : values()) if (s.label.equals(name)) return s;
            return null;
        }
    }

    private static final String NAMES = "(Health|Defense|Strength|Crit Chance|Crit Damage|Intelligence|Damage|Ability Damage)";
    private static final Pattern LORE = Pattern.compile("^" + NAMES + ": ([+-]?[\\d,.]+)%?(.*)$");
    private static final Pattern MENU = Pattern.compile("^[^\\p{L}\\d]*" + NAMES + ":? \\+?([\\d,.]+)%?(?: .*)?$");
    private static final Pattern EXTRA = Pattern.compile("\\(\\+([\\d,.]+)%?\\)");

    public static WornItem of(String id, String name, List<String> lore, String reforge, Map<String, Integer> counts, Map<String, Integer> enchants, Map<String, String> gems, List<String> open) {
        Map<Stat, Double> stats = new EnumMap<>(Stat.class);
        Map<Stat, Double> dungeon = new EnumMap<>(Stat.class);
        for (String line : lore) {
            Matcher m = LORE.matcher(line.strip());
            if (!m.matches()) continue;
            double value = number(m.group(2));
            double inside = value;
            // Batata, reforge e gema também vêm entre parênteses, mas já estão na soma: só o valor da dungeon passa dela
            for (Matcher e = EXTRA.matcher(m.group(3)); e.find(); ) if (value > 0) inside = Math.max(inside, number(e.group(1)));
            stats.put(Stat.named(m.group(1)), value);
            dungeon.put(Stat.named(m.group(1)), inside);
        }
        String kind = Reforges.kind(lore);
        String type = kind.substring(kind.lastIndexOf(' ') + 1);
        String group = Reforges.GROUPS.getOrDefault(type, "");
        return new WornItem(id, name, group, type, Reforges.rarity(lore), stats, dungeon, reforge, counts, enchants, gems, open);
    }

    /** Os atributos do menu /stats. "Health Regen" e "True Defense" são outros e ficam de fora. */
    public static Map<Stat, Double> menu(Collection<String> lines) {
        Map<Stat, Double> read = new EnumMap<>(Stat.class);
        for (String line : lines) {
            Matcher m = MENU.matcher(line.strip());
            if (m.matches()) read.putIfAbsent(Stat.named(m.group(1)), number(m.group(2)));
        }
        return read;
    }

    private static double number(String text) {
        String clean = text.replace(",", "").replaceAll("\\.$", "");
        try {
            return Double.parseDouble(clean);
        } catch (NumberFormatException wrong) {
            return 0;
        }
    }

    public boolean weapon() { return group.equals("SWORD") || group.equals("BOW"); }

    /** Quantas vezes o que a peça dá vale mais dentro da dungeon. */
    public double boost() {
        double most = 1;
        for (var e : stats.entrySet()) if (!e.getKey().flat() && e.getValue() > 0) most = Math.max(most, dungeon.get(e.getKey()) / e.getValue());
        return most;
    }
}
