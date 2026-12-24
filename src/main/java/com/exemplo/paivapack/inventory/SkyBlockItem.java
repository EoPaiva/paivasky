package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.ItemTag;
import com.exemplo.paivapack.core.ItemValue;
import com.exemplo.paivapack.core.Prices;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** Os dados que o SkyBlock guarda dentro de cada item. */
public final class SkyBlockItem {
    private SkyBlockItem() { }

    public static String id(ItemStack item) { return tag(item).getStringOr("id", ""); }

    /** Botões de menu não têm id; itens de verdade têm. */
    static boolean isReal(ItemStack item) { return !id(item).isEmpty(); }

    /** Coisas que ninguém quer desmontar: com estrela, recombinado ou melhorado. */
    static boolean precious(ItemStack item) {
        CompoundTag tag = tag(item);
        return tag.getIntOr("rarity_upgrades", 0) > 0 || tag.getIntOr("upgrade_level", 0) > 0 || tag.getIntOr("donated_museum", 0) > 0
                || tag.contains("dungeon_item_level");
    }

    /** O nome deste item na lista de preços, ou nulo se ele não é do SkyBlock. */
    public static String price(ItemStack item) { return priceKey(item); }

    static String priceKey(ItemStack item) {
        Stored from = new Stored(tag(item));
        return Prices.key(from.text("id"), from.text("petInfo"), from.levels("enchantments"));
    }

    /** O item limpo e tudo o que foi posto nele, com o preço de cada coisa. */
    static List<ItemValue.Part> parts(ItemStack item, Prices prices) { return ItemTag.of(new Stored(tag(item))).parts(prices); }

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
