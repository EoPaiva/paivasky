package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Os pedidos de todos os visitantes do Garden juntos em uma lista de compras. */
public final class Orders {
    /** @param by quanto cada visitante quer, na ordem em que foram vistos */
    public record Want(String item, int count, Map<String, Integer> by) {
        public int left(int have) { return Math.max(0, count - have); }
    }

    private Orders() { }

    /** @param visitors o que cada um pede, item por quantidade */
    public static List<Want> of(Map<String, Map<String, Integer>> visitors) {
        Map<String, Map<String, Integer>> all = new LinkedHashMap<>();
        visitors.forEach((who, needs) -> needs.forEach((item, count) -> all.computeIfAbsent(item, k -> new LinkedHashMap<>()).merge(who, count, Integer::sum)));
        List<Want> list = new ArrayList<>();
        all.forEach((item, by) -> list.add(new Want(item, by.values().stream().mapToInt(Integer::intValue).sum(), by)));
        return list;
    }

    /** Onde comprar: o nome sem os símbolos, que a busca do jogo não entende. */
    public static String buy(String item, boolean auction) { return (auction ? "ahs " : "bz ") + item.replaceAll("[^\\p{ASCII}]", "").strip(); }

    /** O Bazar e as páginas dele, onde a lista continua à vista entre uma compra e outra. */
    public static boolean shop(String title) { return title.startsWith("Bazaar") || title.contains("➜") || title.equals("How many do you want?") || title.startsWith("Confirm Instant Buy") || title.startsWith("Confirm Buy Order"); }
}
