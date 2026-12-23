package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Um inventário de outro jogador: a bolsa, a armadura, uma mochila. */
public record PlayerBag(String id, String name, int size, Map<Integer, Thing> things) {
    /** Um item visto de longe: só o que a tela mostra. */
    public record Thing(int legacy, int damage, int count, String id, String name, List<String> lore) { }

    /** Os três dígitos que um lugar pode ter; nenhum inventário chega perto. */
    private static final int MOST = 1008;

    /** O nome de um lugar; o que o jogo só tem em inglês fica como no jogo. */
    public static String title(String id) {
        return switch (id) {
            case "inventory" -> t("Inventário", "Inventory");
            case "armor" -> t("Armadura", "Armor");
            case "equipment" -> t("Equipamento", "Equipment");
            case "accessories" -> t("Acessórios", "Accessories");
            case "wardrobe" -> t("Guarda-roupa", "Wardrobe");
            case "equipment_sets" -> t("Equipamentos guardados", "Equipment sets");
            case "backpacks" -> t("Mochilas", "Backpacks");
            case "sacks" -> t("Sacos", "Sacks");
            case "sacks_bag" -> t("Bolsa de sacos", "Bag of sacks");
            case "fishing_bag" -> t("Bolsa de pesca", "Fishing bag");
            case "potion_bag" -> t("Bolsa de poções", "Potion bag");
            case "personal_vault" -> t("Cofre pessoal", "Personal vault");
            case "quiver" -> t("Aljava", "Quiver");
            case "essence" -> t("Essências", "Essence");
            case "tools" -> t("Ferramentas", "Tools");
            default -> id.startsWith("backpack_") ? t("Mochila ", "Backpack ") + id.substring(9) : ItemNames.of(id);
        };
    }

    public static PlayerBag parse(Tree bag) {
        Map<Integer, Thing> things = new TreeMap<>();
        bag.children("items").forEach((key, i) -> {
            if (!key.matches("\\d{1,3}") || !i.exists()) return;
            things.put(Digits.whole(key), new Thing((int) i.whole("id"), (int) i.whole("damage"), (int) Math.max(1, i.whole("count")), i.text("skyblockId"),
                    i.text("name"), i.list("lore").stream().map(Tree::text).toList()));
        });
        int last = things.isEmpty() ? 0 : ((TreeMap<Integer, Thing>) things).lastKey() + 1;
        return new PlayerBag(bag.text("id"), title(bag.text("id")), Math.clamp(bag.whole("slotCount"), (last + 8) / 9 * 9, MOST), things);
    }
}
