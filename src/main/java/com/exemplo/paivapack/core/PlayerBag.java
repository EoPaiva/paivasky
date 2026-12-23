package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Um inventário de outro jogador: a bolsa, a armadura, uma mochila. */
public record PlayerBag(String id, String name, int size, Map<Integer, Thing> things) {
    /** Um item visto de longe: só o que a tela mostra. */
    public record Thing(int legacy, int damage, int count, String id, String name, List<String> lore) { }

    /** O nome de cada inventário na lista da esquerda. */
    public static String title(String id, String name) {
        return name.isEmpty() ? ItemNames.of(id.replaceAll("(?<=[a-z])(?=[A-Z0-9])", "_")) : name;
    }

    public static PlayerBag parse(Tree t) {
        Map<Integer, Thing> things = new TreeMap<>();
        t.children("items").forEach((key, i) -> {
            if (!key.matches("\\d{1,3}") || !i.exists()) return;
            things.put(Digits.whole(key), new Thing((int) i.whole("id"), (int) i.whole("damage"), (int) Math.max(1, i.whole("count")), i.text("skyblockId"),
                    i.text("name"), i.list("lore").stream().map(Tree::text).toList()));
        });
        int last = things.isEmpty() ? 0 : ((TreeMap<Integer, Thing>) things).lastKey() + 1;
        return new PlayerBag(t.text("id"), title(t.text("id"), t.text("name")), Math.max((int) t.whole("slotCount"), (last + 8) / 9 * 9), things);
    }
}
