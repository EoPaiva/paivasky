package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * O que conta como tentativa de cada item, e a chance dela quando é pública.
 * Uma origem é escrita como "slayer/zombie/5", "chest/F7/Bedrock", "fish", "shaft" ou "corpse/Vanguard".
 */
public final class LuckRules {
    /** De 0 a 1. @param high a chance com todos os bônus que a regra conhece; igual a {@code low} quando ela não muda */
    public record Chance(double low, double high) { }

    public static final String SOURCE = "hypixelskyblock.minecraft.wiki";
    private static final Map<String, String> FAMILIES = Map.of("Revenant Horror", "zombie", "Atoned Horror", "zombie", "Tarantula Broodfather", "spider", "Primordial Broodfather", "spider",
            "Sven Packmaster", "wolf", "Packmaster Soul", "wolf", "Voidgloom Seraph", "enderman", "Inferno Demonlord", "blaze", "Riftstalker Bloodfiend", "vampire", "Bloodfiend", "vampire");
    private static final List<String> ROMAN = List.of("I", "II", "III", "IV", "V");
    private static final Map<String, Map<String, Chance>> RULES = new LinkedHashMap<>();
    private static String version = "";

    static {
        try (var in = new BufferedReader(new InputStreamReader(LuckRules.class.getResourceAsStream("/assets/paivapack/dados/chances.txt"), StandardCharsets.UTF_8))) {
            String kind = "";
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (line.startsWith("! ")) {
                    version = line.substring(2).strip();
                    continue;
                }
                int cut = line.indexOf('|');
                if (line.startsWith("= ")) {
                    kind = line.substring(cut + 1).strip();
                    continue;
                }
                Map<String, Chance> each = new LinkedHashMap<>();
                for (String part : line.substring(cut + 1).strip().split(" ")) {
                    int at = part.indexOf(':');
                    String[] range = part.substring(at + 1).split("-");
                    double low = Double.parseDouble(range[0]) / 100;
                    each.put(kind.equals("chest") ? "chest/" + part.substring(0, at) : "slayer/" + kind + "/" + part.substring(0, at), new Chance(low, range.length > 1 ? Double.parseDouble(range[1]) / 100 : low));
                }
                RULES.put(line.substring(0, cut), each);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private LuckRules() { }

    /** O dia em que os números foram conferidos. */
    public static String version() { return version; }

    /** As origens em que este item sai, com a chance de cada uma; vazio quando ela não é conhecida. */
    public static Map<String, Chance> of(String item) { return RULES.getOrDefault(item, Map.of()); }

    public static java.util.Set<String> items() { return RULES.keySet(); }

    private static final java.util.regex.Pattern COUNT = java.util.regex.Pattern.compile(" x\\d+$");

    /** O nome com que um item entra no caderno: o mesmo, venha do baú, do chat ou da lista de drops. */
    public static String name(String raw, String tier) {
        String bare = COUNT.matcher(raw.replaceAll("[^\\p{ASCII}]", "").strip()).replaceFirst("").replaceFirst("^Shiny ", "");
        DropList.Thing t = DropList.find(bare, tier);
        return t != null ? label(t) : tier.isEmpty() ? bare : label(bare, tier);
    }

    public static String label(DropList.Thing t) { return label(t.name(), t.tier()); }

    private static String label(String name, String tier) { return tier.isEmpty() ? name : tier.charAt(0) + tier.substring(1).toLowerCase(Locale.ROOT) + " " + name; }

    /** Se este item sai desse boss. Um drop de outro mob, na mesma hora, não é a recompensa dele. */
    public static boolean from(String name, String pool) {
        if (of(name).containsKey(pool)) return true;
        String family = pool.split("/")[1];
        return DropList.sections().stream().filter(s -> s.english().toLowerCase(Locale.ROOT).startsWith(family + " slayer")).flatMap(s -> s.things().stream()).anyMatch(t -> label(t).equals(name));
    }

    /** @param quest como "Revenant Horror V"; nulo se não é um slayer */
    public static String slayer(String quest) {
        int cut = quest.lastIndexOf(' ');
        String family = cut < 0 ? null : FAMILIES.get(quest.substring(0, cut));
        int tier = cut < 0 ? 0 : ROMAN.indexOf(quest.substring(cut + 1)) + 1;
        return family == null || tier == 0 ? null : "slayer/" + family + "/" + tier;
    }

    public static String chest(String floor, String chest) { return "chest/" + floor + "/" + chest.replace(" Chest", ""); }

    /** Como a origem aparece na tela. */
    public static String title(String pool) {
        String[] p = pool.split("/");
        return switch (p[0]) {
            case "slayer" -> switch (p[1]) {
                case "zombie" -> Words.t("Zumbi", "Zombie");
                case "spider" -> Words.t("Aranha", "Spider");
                case "wolf" -> Words.t("Lobo", "Wolf");
                case "vampire" -> Words.t("Vampiro", "Vampire");
                default -> p[1].substring(0, 1).toUpperCase(Locale.ROOT) + p[1].substring(1);
            } + " T" + p[2];
            case "chest" -> p[1] + " " + p[2];
            case "corpse" -> Words.t("Corpo ", "") + p[1] + Words.t("", " corpse");
            case "shaft" -> "Mineshafts";
            case "fish" -> Words.t("Criaturas do mar", "Sea creatures");
            default -> pool;
        };
    }
}
