package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o jogador já viu em cada página do Ender Chest e em cada mochila. */
public final class Storage {
    public record Hit(String page, int count) { }

    private static final Pattern ENDER = Pattern.compile("Ender Chest.*\\((\\d+)/(\\d+)\\)");
    private static final Pattern BACKPACK = Pattern.compile(".*Backpack.*\\(Slot #(\\d+)\\)");
    private static final Pattern BUTTON = Pattern.compile("(Ender Chest Page|Backpack Slot) (\\d+)");
    private static final Pattern PAGE = Pattern.compile("(?:Ender Chest|Backpack) \\d{1,3}|Island -?\\d{1,6} -?\\d{1,4} -?\\d{1,6}");
    private static final String ISLAND = "Island ";
    private static final Gson GSON = new Gson();

    private final Map<String, Map<String, Integer>> pages = new TreeMap<>(
            (a, b) -> order(a) != order(b) ? Integer.compare(order(a), order(b)) : a.compareTo(b));

    private static int order(String page) {
        if (page.startsWith(ISLAND)) return Integer.MAX_VALUE; // os da ilha por último, depois do que se abre de longe
        return (page.startsWith("Ender") ? 0 : 1000) + Digits.whole(page.substring(page.lastIndexOf(' ') + 1));
    }

    private static final Pattern STORED = Pattern.compile("Stored: ([\\d,]+)/.+");

    /** Um saco de materiais aberto; a lista de sacos não conta. */
    public static boolean sack(String title) { return title.endsWith(" Sack"); }

    /** Quanto há guardado no saco, segundo a descrição do item. */
    public static long stored(List<String> lore) {
        for (String line : lore) {
            Matcher m = STORED.matcher(line.strip());
            if (m.matches()) return Digits.large(m.group(1));
        }
        return 0;
    }

    /** Nulo se o título não for de uma página guardada. */
    public static String page(String title) {
        Matcher m = ENDER.matcher(title);
        if (m.matches()) return "Ender Chest " + Digits.whole(m.group(1));
        m = BACKPACK.matcher(title);
        return m.matches() ? "Backpack " + Digits.whole(m.group(1)) : null;
    }

    /** Quantas páginas de Ender Chest estão liberadas, pelo título de qualquer uma delas: "(2/4)" são quatro. Zero se não diz. */
    public static int enderPages(String title) {
        Matcher m = ENDER.matcher(title);
        return m.matches() ? Digits.whole(m.group(2)) : 0;
    }

    /** Um baú posto na ilha, pelo lugar dele. */
    public static String island(int x, int y, int z) { return ISLAND + x + " " + y + " " + z; }

    /** Onde fica o baú da ilha; nulo se a página não é de um. */
    public static int[] spot(String page) {
        if (!page.startsWith(ISLAND)) return null;
        String[] at = page.substring(ISLAND.length()).split(" ");
        return new int[] {Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2])};
    }

    /** Os baús da ilha que já foram abertos. */
    public List<String> chests() { return pages.keySet().stream().filter(p -> p.startsWith(ISLAND)).toList(); }

    /** O baú saiu dali. Verdadeiro se ele era lembrado. */
    public boolean forget(String page) { return pages.remove(page) != null; }

    /** O mesmo, pelo nome do botão no menu Storage. */
    public static String button(String name) {
        Matcher m = BUTTON.matcher(name.strip());
        return !m.matches() ? null : (m.group(1).startsWith("Ender") ? "Ender Chest " : "Backpack ") + Digits.whole(m.group(2));
    }

    public static String command(String page) {
        return (page.startsWith("Ender") ? "/echest " : "/backpack ") + page.substring(page.lastIndexOf(' ') + 1);
    }

    /** Verdadeiro se mudou alguma coisa. */
    public boolean put(String page, Map<String, Integer> items) { return !items.equals(pages.put(page, Map.copyOf(items))); }

    public List<Hit> find(String query, String except) {
        List<Hit> hits = new ArrayList<>();
        if (Search.isEmpty(query)) return hits;
        pages.forEach((page, items) -> {
            if (page.equals(except)) return;
            int count = 0;
            for (var e : items.entrySet()) if (Search.matches(e.getKey(), query)) count += e.getValue();
            if (count > 0) hits.add(new Hit(page, count));
        });
        return hits;
    }

    /** A primeira página que guarda este item, com ou sem reforja e estrelas; nulo se nenhuma. */
    public String holding(String name) {
        for (var page : pages.entrySet()) for (String item : page.getValue().keySet()) if (item.contains(name)) return page.getKey();
        return null;
    }

    public String toJson() { return GSON.toJson(pages); }

    public static Storage fromJson(String json) {
        Storage storage = new Storage();
        try {
            Map<String, Map<String, Integer>> saved =
                    GSON.fromJson(json, new TypeToken<Map<String, Map<String, Integer>>>() { }.getType());
            if (saved != null) {
                saved.forEach((page, items) -> {
                    if (items != null && !items.containsValue(null) && PAGE.matcher(page).matches()) storage.put(page, items);
                });
            }
        } catch (JsonParseException e) {
            // Só uma lembrança: abrir os baús de novo refaz tudo
        }
        return storage;
    }
}
