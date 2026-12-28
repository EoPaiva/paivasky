package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.ItemTag;
import com.exemplo.paivapack.core.PriceKey;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** Os dados que o SkyBlock guarda dentro de cada item. */
public final class SkyBlockItem {
    private static final Map<Integer, String> TIERS = Map.of(0xFFFFFF, "COMMON", 0x55FF55, "UNCOMMON", 0x5555FF, "RARE", 0xAA00AA, "EPIC", 0xFFAA00, "LEGENDARY", 0xFF55FF, "MYTHIC");
    private static final Map<Character, String> OLD_TIERS = Map.of('f', "COMMON", 'a', "UNCOMMON", '9', "RARE", '5', "EPIC", '6', "LEGENDARY", 'd', "MYTHIC");

    private SkyBlockItem() { }

    public static String id(ItemStack item) { return tag(item).getStringOr("id", ""); }

    /** O modo da adaga de blaze: 0 Ashen, 1 Auric, 2 Spirit, 3 Crystal; -1 se o item não diz. */
    public static int attuned(ItemStack item) { return tag(item).getIntOr("td_attune_mode", -1); }

    /** Botões de menu não têm id; itens de verdade têm. */
    public static boolean isReal(ItemStack item) { return !id(item).isEmpty(); }

    /** Coisas que ninguém quer desmontar: com estrela, recombinado ou melhorado. */
    static boolean precious(ItemStack item) {
        CompoundTag tag = tag(item);
        return tag.getIntOr("rarity_upgrades", 0) > 0 || tag.getIntOr("upgrade_level", 0) > 0 || tag.getIntOr("donated_museum", 0) > 0
                || tag.contains("dungeon_item_level");
    }

    /** O nome deste item na lista de preços, ou nulo se ele não é do SkyBlock. */
    public static String price(ItemStack item) { return priceKey(item); }

    static String priceKey(ItemStack item) {
        return PriceKey.of(new Stored(tag(item)));
    }

    /** O mesmo para os ícones dos menus, que só têm o nome. Nulo se nada com esse nome tem preço. */
    static String menuKey(ItemStack item) {
        String key = priceKey(item);
        Prices now = key != null || item.isEmpty() ? null : Market.prices();
        if (now == null) return key;
        String name = Texts.plain(item.getHoverName()).strip();
        Attributes.Held held = Attributes.held(name, lore(item)); // o menu de atributos escreve o do atributo, não o do shard
        if (held != null && (held.owned() > 0 || held.next() > 0)) return held.shard().id();
        return PriceKey.named(name, item.is(Items.ENCHANTED_BOOK), ItemDrawer::id, now);
    }

    /** O que o jogo guarda no item, para quem precisa de mais do que o preço. */
    static ItemTag.Source source(ItemStack item) { return new Stored(tag(item)); }

    private record Stored(CompoundTag tag) implements ItemTag.Source {
        @Override
        public String text(String name) { return tag.getStringOr(name, ""); }

        @Override
        public int count(String name) { return tag.getIntOr(name, 0); }

        @Override
        public Map<String, Integer> levels(String name) {
            CompoundTag from = tag.getCompoundOrEmpty(name);
            Map<String, Integer> levels = new HashMap<>();
            for (String key : from.keySet()) levels.put(key, from.getIntOr(key, 1));
            return levels;
        }

        @Override
        public List<String> list(String name) {
            List<String> all = new ArrayList<>();
            tag.getListOrEmpty(name).forEach(s -> s.asString().ifPresent(all::add));
            return all;
        }

        @Override
        public Map<String, String> gems() {
            CompoundTag gems = tag.getCompoundOrEmpty("gems");
            Map<String, String> slots = new HashMap<>();
            for (String name : gems.keySet()) {
                // Encaixes novos guardam a qualidade dentro de outro grupo
                String quality = gems.getStringOr(name, gems.getCompoundOrEmpty(name).getStringOr("quality", ""));
                if (!quality.isEmpty()) slots.put(name, quality);
            }
            return slots;
        }

        @Override
        public List<String> open() { return tag.getCompoundOrEmpty("gems").getListOrEmpty("unlocked_slots").stream().map(s -> s.asString().orElse("")).toList(); }

        @Override
        public String inside(String group, String name) { return tag.getCompoundOrEmpty(group).getStringOr(name, ""); }
    }

    /** A raridade de um texto da descrição, pela última cor dele; vazio se não é cor de raridade. */
    static String tier(ItemStack item, String line) {
        ItemLore lore = item.get(DataComponents.LORE);
        if (lore == null) return "";
        String[] tier = {""};
        for (Component l : lore.lines()) {
            if (!l.getString().equals(line)) continue;
            l.visit((style, text) -> {
                if (!text.isBlank() && style.getColor() != null) tier[0] = TIERS.getOrDefault(style.getColor().getValue(), "");
                return java.util.Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            int sign = line.lastIndexOf('§'); // alguns menus ainda mandam a cor dentro do texto
            return tier[0].isEmpty() && sign >= 0 && sign + 1 < line.length() ? OLD_TIERS.getOrDefault(line.charAt(sign + 1), "") : tier[0];
        }
        return "";
    }

    public static List<String> lore(ItemStack item) {
        ItemLore lore = item.get(DataComponents.LORE);
        return lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
    }

    public static CompoundTag tag(ItemStack item) {
        CustomData data = item.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
}
