package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O texto de um item como ele aparece no jogo, com as cores dele. Vem do NotEnoughUpdates-REPO (MIT). @param lines a primeira é o nome */
public record ItemPage(List<String> lines) {
    private static final Pattern SAFE = Pattern.compile("[A-Z0-9_]+(?:;\\d{1,3}|-\\d{1,3})?");
    private static final Pattern HOLE = Pattern.compile("([+-]?)\\{(\\w+)}");

    /** O arquivo deste item lá, ou vazio se ele não tem um. @param tier a raridade, para um pet */
    public static String file(String id, boolean pet, String tier) {
        String name = id.replace(':', '-');
        if (pet) name = id.replaceFirst("^PET-", "") + ";" + Kat.TIERS.indexOf(tier);
        else if (id.startsWith("ENCHANTMENT_")) name = id.substring(12).replaceFirst("_(\\d+)$", ";$1");
        return SAFE.matcher(name).matches() && !id.startsWith("SHARD_") ? name : "";
    }

    /** @param numbers o que cada pet dá, no arquivo de lá; nulo se não é um pet @param level o nível dele */
    public static ItemPage read(String json, String name, String numbers, int level) {
        JsonObject item = JsonParser.parseString(json).getAsJsonObject();
        List<String> lines = new ArrayList<>();
        lines.add(item.get("displayname").getAsString());
        for (JsonElement line : item.getAsJsonArray("lore")) lines.add(line.getAsString());
        while (lines.getLast().isBlank()) lines.removeLast();
        if (numbers == null) return new ItemPage(List.copyOf(lines));
        int split = name.lastIndexOf(';');
        JsonObject pet = JsonParser.parseString(numbers).getAsJsonObject().getAsJsonObject(name.substring(0, split));
        JsonObject gives = pet == null ? null : pet.getAsJsonObject(Kat.TIERS.get(Integer.parseInt(name.substring(split + 1))));
        lines.replaceAll(line -> HOLE.matcher(line).replaceAll(m -> Matcher.quoteReplacement(fill(m.group(1), m.group(2), gives, level))));
        return new ItemPage(List.copyOf(lines));
    }

    private static String fill(String sign, String what, JsonObject gives, int level) {
        if (what.equals("LVL")) return sign + level;
        Double low = at(gives, "1", what), high = at(gives, "100", what);
        if (low == null || high == null) return sign + "?";
        double part = (Math.clamp(level, 1, 100) - 1) / 99.0;
        if (gives.has("stats_levelling_curve")) { // os dragões só começam a crescer em um nível mais alto
            String[] curve = gives.get("stats_levelling_curve").getAsString().split(":");
            int from = Integer.parseInt(curve[0]), to = Integer.parseInt(curve[1]);
            part = Math.clamp((level - from) / (double) (to - from), 0, 1);
        }
        double n = Math.round((low + (high - low) * part) * 10) / 10.0;
        return (n < 0 && sign.equals("+") ? "" : sign) + (n == Math.rint(n) ? String.format(Locale.ROOT, "%,d", (long) n) : String.format(Locale.ROOT, "%,.1f", n));
    }

    private static Double at(JsonObject gives, String end, String what) {
        if (gives == null || !gives.has(end)) return null;
        JsonObject all = gives.getAsJsonObject(end);
        if (!Character.isDigit(what.charAt(0))) return all.getAsJsonObject("statNums").has(what) ? all.getAsJsonObject("statNums").get(what).getAsDouble() : null;
        int i = Integer.parseInt(what);
        return i < all.getAsJsonArray("otherNums").size() ? all.getAsJsonArray("otherNums").get(i).getAsDouble() : null;
    }

    /** @param gives o que o atributo dá no nível I */
    public static ItemPage shard(String name, Attributes.Shard shard, String gives) {
        String color = Rarity.code(shard.rarity());
        List<String> lines = new ArrayList<>(List.of(color + name, "§6" + shard.ability()));
        StringBuilder line = new StringBuilder();
        for (String word : gives.split(" ")) {
            if (!line.isEmpty() && line.length() + word.length() > 42) {
                lines.add("§7" + line);
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        if (!line.isEmpty()) lines.add("§7" + line);
        lines.add(color + "§l" + shard.rarity() + " SHARD");
        return new ItemPage(List.copyOf(lines));
    }

    /** O que a lista oficial conta, enquanto o texto inteiro não chega ou quando não há um. */
    public static ItemPage plain(String name, String color, Catalog.Entry e) {
        List<String> lines = new ArrayList<>();
        lines.add(color + name);
        if (e == null) return new ItemPage(lines);
        for (String stat : e.stats().split(";")) {
            int split = stat.indexOf('=');
            if (split <= 0) continue;
            String n = stat.substring(split + 1);
            lines.add("§7" + ItemNames.of(stat.substring(0, split)) + ": §a" + (n.startsWith("-") ? "" : "+") + n);
        }
        String needs = Needs.label(e.needs());
        if (!needs.isEmpty()) lines.add("§c" + t("Precisa de ", "Requires ") + needs);
        String kind = (e.tier() + " " + e.category()).strip().replace('_', ' ');
        if (!kind.isEmpty()) lines.add(color + "§l" + kind);
        return new ItemPage(List.copyOf(lines));
    }
}
