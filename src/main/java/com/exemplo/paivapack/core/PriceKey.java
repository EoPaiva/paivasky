package com.exemplo.paivapack.core;

import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O nome de um item na lista de preços. Shards, runas, poções e outros usam o mesmo id para todos, e os ícones dos menus não têm id nenhum. */
public final class PriceKey {
    private static final Pattern ORDER = Pattern.compile("^(?:BUY|SELL) ");
    private static final Pattern AMOUNT = Pattern.compile(" x[\\d,]+$");
    private static final Pattern ESSENCE = Pattern.compile("(\\w+) Essence");

    /** Nomes que são de dois itens: aqui o que está à venda no Bazar. */
    private static final Map<String, String> TWICE = Map.of("Melon", "MELON_BLOCK", "Nether Star", "CORRUPTED_NETHER_STAR");

    private PriceKey() { }

    /** Pelos dados guardados no item; nulo se ele não é do SkyBlock. */
    public static String of(ItemTag.Source from) {
        String id = from.text("id");
        return switch (id) {
            case "ATTRIBUTE_SHARD" -> {
                Attributes.Shard shard = from.levels("attributes").keySet().stream().findFirst().map(Attributes::ability).orElse(null);
                yield shard == null ? id : shard.id();
            }
            case "RUNE", "UNIQUE_RUNE" -> from.levels("runes").entrySet().stream().findFirst().map(e -> "RUNE-" + upper(e.getKey()) + "-" + e.getValue()).orElse(id);
            case "POTION" -> from.text("potion").isEmpty() ? id
                    : "POTION-" + upper(from.text("potion")) + "-" + from.count("potion_level") + (from.count("enhanced") > 0 ? "-ENHANCED" : "");
            case "NEW_YEAR_CAKE" -> from.count("new_years_cake") > 0 ? id + "-" + from.count("new_years_cake") : id;
            case "FACTION_RABBIT" -> from.text("faction_rabbit_id").isEmpty() ? id : id + "_" + upper(from.text("faction_rabbit_id"));
            default -> Prices.key(id, from.text("petInfo"), from.levels("enchantments"));
        };
    }

    /**
     * Pelo nome escrito, como nos ícones do Bazar. Nulo se nada com esse nome tem preço.
     * @param book o ícone é um livro encantado, e o nome é o do encantamento
     * @param ids  o código de um item pelo nome dele
     */
    public static String named(String name, boolean book, Function<String, String> ids, Prices prices) {
        String text = AMOUNT.matcher(ORDER.matcher(name.strip()).replaceFirst("")).replaceFirst("");
        text = text.replaceAll("[^\\p{ASCII}]", "").strip();
        if (text.isEmpty()) return null;
        if (book) return priced(Enchants.book(text, prices), prices);
        Matcher essence = ESSENCE.matcher(text);
        String key = essence.matches() ? priced("ESSENCE_" + upper(essence.group(1)), prices) : null;
        if (key == null && text.endsWith(" Shard")) {
            Attributes.Shard shard = Attributes.named(text);
            key = shard == null ? null : priced(shard.id(), prices);
        }
        if (key == null) key = priced(TWICE.containsKey(text) ? TWICE.get(text) : ids.apply(text), prices);
        if (key != null) return key;
        key = DungeonChest.key(text, prices);
        return own(key, ids.apply(text), prices) ? priced(key, prices) : null;
    }

    /**
     * Se o código adivinhado pelo nome é mesmo deste item. "Carrot" é CARROT_ITEM: o CARROT do leilão é outra coisa, que ninguém compra.
     * @param id o código na lista do jogo, ou nulo se o nome não está nela
     */
    public static boolean own(String guess, String id, Prices prices) { return id == null || id.equals(guess) || prices.bazaar(guess) || prices.average(guess) > 0; }

    private static String priced(String key, Prices prices) { return prices.buy(key) > 0 || prices.average(key) > 0 ? key : null; }

    private static String upper(String text) { return text.toUpperCase(Locale.ROOT); }
}
