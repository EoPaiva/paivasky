package com.exemplo.paivapack.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Preços do Bazaar (venda na hora) e, para o resto, o menor preço do leilão. */
public final class Prices {
    /** Por quanto se vende na hora. */
    private final Map<String, Double> sell = new HashMap<>();
    /** Por quanto se compra na hora; no leilão é o mesmo preço. */
    private final Map<String, Double> buy = new HashMap<>();
    private final Set<String> bazaar = new HashSet<>();
    private final Map<String, Integer> levels = new HashMap<>();

    private Prices() { }

    public static Prices parse(String bazaar, String auctions) {
        Prices all = new Prices();
        JsonParser.parseString(auctions).getAsJsonObject().entrySet().forEach(e -> {
            all.sell.put(e.getKey(), e.getValue().getAsDouble());
            all.buy.put(e.getKey(), e.getValue().getAsDouble());
        });
        JsonParser.parseString(bazaar).getAsJsonObject().getAsJsonObject("products").entrySet().forEach(e -> {
            JsonObject now = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
            double sell = now.get("sellPrice").getAsDouble();
            double buy = now.has("buyPrice") ? now.get("buyPrice").getAsDouble() : 0;
            String key = e.getKey();
            if (sell > 0 || buy > 0) all.bazaar.add(key);
            if (sell > 0) all.sell.put(key, sell);
            if (sell > 0 || buy > 0) all.buy.put(key, buy > 0 ? buy : sell);
            int level = key.lastIndexOf('_');
            if (key.startsWith("ENCHANTMENT_") && key.substring(level + 1).matches("\\d{1,2}")) {
                all.levels.merge(key.substring("ENCHANTMENT_".length(), level), Digits.whole(key.substring(level + 1)), Math::max);
            }
        });
        return all;
    }

    /** Por quanto se vende na hora. Zero se não houver preço. */
    public double of(String key) { return find(sell, key); }

    /** Por quanto se compra na hora. Zero se não houver preço. */
    public double buy(String key) { return find(buy, key); }

    public boolean bazaar(String key) { return bazaar.contains(key); }

    /** O maior nível que existe desse encantamento; zero se não é conhecido. */
    public int highest(String enchant) { return levels.getOrDefault(enchant.toUpperCase(Locale.ROOT), 0); }

    private static double find(Map<String, Double> values, String key) {
        if (key == null) return 0;
        Double value = values.get(key);
        if (value == null && key.startsWith("ENCHANTMENT_")) {
            int level = key.lastIndexOf('_');
            value = values.get("ENCHANTED_BOOK-" + key.substring("ENCHANTMENT_".length(), level) + "-" + key.substring(level + 1));
        }
        return value == null ? 0 : value;
    }

    /** O nome do item na lista de preços. Pets e livros usam o mesmo id para todos, então entram os detalhes. */
    public static String key(String id, String petInfo, Map<String, Integer> enchants) {
        if (id.isEmpty()) return null;
        if (id.equals("PET")) {
            try {
                JsonObject pet = JsonParser.parseString(petInfo).getAsJsonObject();
                return "PET-" + pet.get("type").getAsString() + "-" + pet.get("tier").getAsString();
            } catch (JsonParseException | IllegalStateException | NullPointerException e) {
                return null;
            }
        }
        if (id.equals("ENCHANTED_BOOK") && enchants.size() == 1) {
            var e = enchants.entrySet().iterator().next();
            return "ENCHANTMENT_" + e.getKey().toUpperCase(Locale.ROOT) + "_" + e.getValue();
        }
        return id;
    }

    public static String format(double coins) {
        if (coins >= 999_950_000) return shorten(coins / 1e9) + "B";
        if (coins >= 999_950) return shorten(coins / 1e6) + "M";
        if (coins >= 1000) return shorten(coins / 1e3) + "k";
        return String.valueOf(Math.round(coins));
    }

    private static String shorten(double n) { return String.format(Locale.ROOT, "%.1f", n).replace(".0", ""); }
}
