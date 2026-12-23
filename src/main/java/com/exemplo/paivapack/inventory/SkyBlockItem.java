package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.ItemValue;
import com.exemplo.paivapack.core.Prices;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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

    static String priceKey(ItemStack item) {
        CompoundTag tag = tag(item);
        CompoundTag enchants = tag.getCompoundOrEmpty("enchantments");
        Map<String, Integer> levels = new HashMap<>();
        for (String name : enchants.keySet()) levels.put(name, enchants.getIntOr(name, 1));
        return Prices.key(tag.getStringOr("id", ""), tag.getStringOr("petInfo", ""), levels);
    }

    /** O item limpo e tudo o que foi posto nele, com o preço de cada coisa. */
    static List<ItemValue.Part> parts(ItemStack item, Prices prices) {
        CompoundTag tag = tag(item);
        CompoundTag enchants = tag.getCompoundOrEmpty("enchantments");
        boolean book = tag.getStringOr("id", "").equals("ENCHANTED_BOOK");
        Map<String, Integer> levels = new HashMap<>();
        if (!book) for (String name : enchants.keySet()) levels.put(name, enchants.getIntOr(name, 1));
        List<String> extras = new ArrayList<>();
        tag.getListOrEmpty("ability_scroll").forEach(s -> s.asString().ifPresent(extras::add));
        for (String part : new String[] {"drill_part_engine", "drill_part_fuel_tank", "drill_part_upgrade_module", "power_ability_scroll", "dye_item"}) {
            String id = tag.getStringOr(part, "");
            if (!id.isEmpty()) extras.add(id.toUpperCase(Locale.ROOT));
        }
        if (tag.contains("talisman_enrichment")) extras.add("TALISMAN_ENRICHMENT_" + tag.getStringOr("talisman_enrichment", "").toUpperCase(Locale.ROOT));
        CompoundTag gems = tag.getCompoundOrEmpty("gems");
        Map<String, String> slots = new HashMap<>();
        for (String name : gems.keySet()) {
            // Encaixes novos guardam a qualidade dentro de outro grupo
            String quality = gems.getStringOr(name, gems.getCompoundOrEmpty(name).getStringOr("quality", ""));
            if (!quality.isEmpty()) slots.put(name, quality);
        }
        extras.addAll(ItemValue.gems(slots));
        return ItemValue.parts(priceKey(item), name -> tag.getIntOr(name, 0), levels, extras, prices);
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
