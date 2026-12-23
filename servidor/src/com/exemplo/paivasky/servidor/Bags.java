package com.exemplo.paivasky.servidor;

import static com.exemplo.paivasky.servidor.Shape.map;

import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.ItemTag;
import com.exemplo.paivapack.core.Tree;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Os inventários de um perfil: onde ficam, o que têm e o que cada item vale somar. */
final class Bags {
    /** Nossos nomes e o lugar na resposta do Hypixel, na ordem em que a tela mostra. */
    private static final Map<String, String> PLACES = new LinkedHashMap<>();
    private static final String[] ARMOR = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
    private static final String[] EQUIPMENT = {"EQUIPMENT_SLOT_1", "EQUIPMENT_SLOT_2", "EQUIPMENT_SLOT_3", "EQUIPMENT_SLOT_4"};

    static {
        String[] pairs = {"inventory", "inventory.inv_contents", "armor", "inventory.inv_armor", "equipment", "inventory.equipment_contents",
                "ender_chest", "inventory.ender_chest_contents", "accessories", "inventory.bag_contents.talisman_bag",
                "personal_vault", "inventory.personal_vault_contents", "fishing_bag", "inventory.bag_contents.fishing_bag",
                "potion_bag", "inventory.bag_contents.potion_bag", "quiver", "inventory.bag_contents.quiver", "sacks_bag", "inventory.bag_contents.sacks_bag",
                "rift_inventory", "rift.inventory.inv_contents", "rift_armor", "rift.inventory.inv_armor", "rift_ender_chest", "rift.inventory.ender_chest_contents",
                "candy_bag", "shared_inventory.candy_inventory_contents", "carnival_masks", "shared_inventory.carnival_mask_inventory_contents"};
        for (int i = 0; i < pairs.length; i += 2) PLACES.put(pairs[i], pairs[i + 1]);
    }

    /** O pedaço guardado de cada inventário, ainda fechado; o guarda-roupa tem um pedaço por peça. */
    private final Map<String, Map<Integer, String>> packed = new LinkedHashMap<>();
    /** Ferramentas da fazenda e da caça guardadas fora dos inventários: só os dados do item, sem nome nem descrição. */
    private final List<String> tools = new ArrayList<>();

    Bags(Tree member) {
        PLACES.forEach((id, path) -> {
            String data = member.text(path + ".data");
            if (!data.isEmpty()) packed.put(id, Map.of(-1, data));
        });
        Map<Integer, Map<Integer, String>> packs = new TreeMap<>();
        member.children("inventory.backpack_contents").forEach((n, pack) -> packs.put(Digits.whole(n) + 1, Map.of(-1, pack.text("data"))));
        packs.forEach((n, data) -> packed.put("backpack_" + n, data));
        sets("wardrobe", member.at("loadout.armor"), ARMOR);
        sets("equipment_sets", member.at("loadout.equipment"), EQUIPMENT);
        tools(member.at("garden_player_data.farming_toolkit"));
        tools(member.at("foraging.hunting_toolkit"));
    }

    /** Conjuntos guardados: um por coluna, nove por página, como no menu do jogo. */
    private void sets(String id, Tree all, String[] pieces) {
        Map<Integer, String> slots = new TreeMap<>();
        all.children("").forEach((n, set) -> {
            int at = Digits.whole(n) - 1;
            if (at < 0) return;
            for (int row = 0; row < pieces.length; row++) {
                String data = set.text(pieces[row] + ".data");
                if (!data.isEmpty()) slots.put(at / 9 * 36 + row * 9 + at % 9, data);
            }
        });
        if (!slots.isEmpty()) packed.put(id, slots);
    }

    private void tools(Tree kit) {
        kit.children("").forEach((kind, slots) -> {
            if (kind.equals("IS_UNLOCKED") || kind.equals("IN_USE")) return;
            List<Tree> all = slots.list("");
            for (int i = 0; i < all.size(); i++) {
                // A que está em uso também aparece em um inventário
                if (!all.get(i).text("data").isEmpty() && !kit.yes("IN_USE." + kind + "." + i)) tools.add(all.get(i).text("data"));
            }
        });
    }

    boolean open() { return packed.containsKey("inventory"); }

    boolean has(String id) { return packed.containsKey(id); }

    long size() { return packed.values().stream().flatMap(m -> m.values().stream()).mapToLong(String::length).sum(); }

    /** @return o lugar e o item; os lugares vazios ficam de fora, menos na conta do tamanho */
    private static int items(Map<Integer, String> from, Map<Integer, Map<String, Object>> to) {
        int size = 0;
        for (var e : from.entrySet()) {
            List<?> all = Nbt.list(Nbt.read(e.getValue()).get("i"));
            for (int i = 0; i < all.size(); i++) {
                int slot = Math.max(e.getKey(), 0) + i;
                Map<String, Object> item = Nbt.map(all.get(i));
                if (Nbt.whole(item.get("id")) != 0) to.put(slot, item);
                size = Math.max(size, slot + 1);
            }
        }
        return from.containsKey(-1) ? size : (size + 8) / 9 * 9;
    }

    /** Um inventário como a tela lê. */
    Map<String, Object> view(String id) {
        Map<Integer, Map<String, Object>> all = new TreeMap<>();
        int size = items(packed.get(id), all);
        Map<String, Object> slots = new LinkedHashMap<>();
        all.forEach((slot, item) -> {
            Map<String, Object> tag = Nbt.map(item.get("tag"));
            Map<String, Object> display = Nbt.map(tag.get("display"));
            slots.put(String.valueOf(slot), map("id", Nbt.whole(item.get("id")), "damage", Nbt.whole(item.get("Damage")), "count", Nbt.whole(item.get("Count")),
                    "skyblockId", Nbt.text(Nbt.map(tag.get("ExtraAttributes")).get("id")), "name", Nbt.text(display.get("Name")),
                    "lore", Nbt.list(display.get("Lore"))));
        });
        return map("id", id, "slotCount", size, "items", slots);
    }

    /** A lista de inventários, os acessórios e o que somar no patrimônio, tudo em uma passada. */
    Map<String, Object> summary() {
        List<Object> places = new ArrayList<>();
        List<Object> goods = new ArrayList<>();
        TreeSet<String> accessories = new TreeSet<>();
        packed.forEach((id, data) -> {
            Map<Integer, Map<String, Object>> all = new TreeMap<>();
            places.add(map("id", id, "slotCount", items(data, all)));
            goods(id, all.values(), goods);
            if (!id.equals("accessories") && !id.equals("inventory")) return;
            for (var item : all.values()) {
                if (lore(item).stream().anyMatch(l -> l.contains("ACCESSORY") || l.contains("HATCESSORY"))) {
                    accessories.add(Nbt.text(Nbt.map(Nbt.map(item.get("tag")).get("ExtraAttributes")).get("id")));
                }
            }
        });
        for (String tool : tools) {
            Map<String, Object> tag = Nbt.read(tool);
            ItemTag item = ItemTag.of(new Stored(tag));
            if (item.key() != null) goods.add(good("tools", item, 1, "", Nbt.whole(tag.get("donated_museum")) > 0, false));
        }
        return map("inventories", places, "goods", goods, "accessories", List.copyOf(accessories));
    }

    private static void goods(String place, Iterable<Map<String, Object>> items, List<Object> to) {
        Map<String, Integer> stacks = new LinkedHashMap<>();
        Set<String> looks = new HashSet<>();
        for (var item : items) {
            Map<String, Object> tag = Nbt.map(Nbt.map(item.get("tag")).get("ExtraAttributes"));
            ItemTag read = ItemTag.of(new Stored(tag));
            if (read.key() == null) continue;
            int count = Math.max(1, Nbt.whole(item.get("Count")));
            boolean bound = Nbt.whole(tag.get("donated_museum")) > 0 || lore(item).stream().anyMatch(l -> l.contains("Soulbound"));
            boolean cosmetic = lore(item).stream().anyMatch(l -> l.replaceAll("§.", "").matches("[A-Z ]*\\bCOSMETIC\\b[A-Z ]*"));
            if (cosmetic) looks.add(read.key());
            if (read.plain() && !bound) stacks.merge(read.key(), count, Integer::sum);
            else to.add(good(place, read, count, Nbt.text(Nbt.map(Nbt.map(item.get("tag")).get("display")).get("Name")), bound, cosmetic));
        }
        stacks.forEach((key, n) -> to.add(good(place, new ItemTag(key, Map.of(), Map.of(), List.of()), n, "", false, looks.contains(key))));
    }

    /** Nomes curtos: são centenas de linhas por perfil. */
    private static Map<String, Object> good(String place, ItemTag item, int count, String name, boolean bound, boolean cosmetic) {
        return map("p", place, "k", item.key(), "n", count == 1 ? null : count, "t", name.isEmpty() ? null : name, "c", item.counts().isEmpty() ? null : item.counts(),
                "e", item.enchants().isEmpty() ? null : item.enchants(), "x", item.extras().isEmpty() ? null : item.extras(), "b", bound ? true : null, "z", cosmetic ? true : null);
    }

    private static List<String> lore(Map<String, Object> item) {
        return Nbt.list(Nbt.map(Nbt.map(item.get("tag")).get("display")).get("Lore")).stream().map(Nbt::text).toList();
    }

    private record Stored(Map<String, Object> tag) implements ItemTag.Source {
        @Override
        public String text(String name) { return Nbt.text(tag.get(name)); }

        @Override
        public int count(String name) { return Nbt.whole(tag.get(name)); }

        @Override
        public Map<String, Integer> levels(String name) {
            Map<String, Integer> levels = new HashMap<>();
            Nbt.map(tag.get(name)).forEach((key, n) -> levels.put(key, Nbt.whole(n)));
            return levels;
        }

        @Override
        public List<String> list(String name) { return Nbt.list(tag.get(name)).stream().map(Nbt::text).filter(s -> !s.isEmpty()).toList(); }

        @Override
        public Map<String, String> gems() {
            Map<String, String> slots = new HashMap<>();
            Nbt.map(tag.get("gems")).forEach((name, gem) -> {
                String quality = gem instanceof String s ? s : Nbt.text(Nbt.map(gem).get("quality"));
                if (!quality.isEmpty()) slots.put(name, quality);
            });
            return slots;
        }
    }
}
