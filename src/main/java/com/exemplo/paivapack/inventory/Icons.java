package com.exemplo.paivapack.inventory;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;

/** Ícones dos botões: itens do jogo ou cabeças com textura. */
public final class Icons {
    /** Na ordem em que aparecem para escolher. */
    public static final List<String> ALL = List.of(
            "diamond_sword", "painting", "bone", "armor", "sacks", "accessories", "ender_chest", "island", "garden",
            "hub", "dungeon", "gold_block", "bazaar", "crafting_table", "chest", "anvil", "enchanting_table",
            "brewing_stand", "diamond_pickaxe", "fishing_rod", "blaze_rod", "ender_pearl", "compass", "nether_star",
            "emerald", "book", "clock", "wheat", "oak_sapling", "cod", "bow", "golden_apple", "experience_bottle", "feather", "bucket", "tnt");

    private static final Map<String, String> HEADS = Map.of(
            "sacks", "80a077e248d142772ea800864f8c578b9d36885b29daf836b64a706882b6ec10",
            "accessories", "961a918c0c49ba8d053e522cb91abc74689367b4d8aa06bfc1ba9154730985ff",
            "island", "c9c8881e42915a9d29bb61a16fb26d059913204d265df5b439b3d792acd56",
            "garden", "f4880d2c1e7b86e87522e20882656f45bafd42f94932b2c5e0d6ecaa490cb4c",
            "hub", "d7cc6687423d0570d556ac53e0676cb563bbdd9717cd8269bdebed6f6d4e7bf8",
            "dungeon", "7891d5b273ff0bc50c960b2cd86eef1c40a1b94032ae71e75475a568a8257421",
            "bazaar", "ffe2dcda41ec3aff8af50f272ec2e06a8f509e0f807f2355a1f5a33c1b66e9b4");
    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    private Icons() { }

    public static ItemStack get(String icon) { return CACHE.computeIfAbsent(icon, Icons::create); }

    private static ItemStack create(String icon) {
        if (icon.equals("armor")) {
            ItemStack armor = new ItemStack(Items.LEATHER_CHESTPLATE);
            armor.set(DataComponents.DYED_COLOR, new DyedItemColor(0x8932B8));
            return armor;
        }
        String texture = HEADS.get(icon);
        if (texture != null) return head(texture);
        Identifier id = Identifier.tryParse(icon);
        return new ItemStack(id == null ? Items.BARRIER : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BARRIER));
    }

    static ItemStack head(String texture) {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, profile(texture));
        return head;
    }

    static ResolvableProfile profile(String texture) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + texture + "\"}}}";
        String value = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return ResolvableProfile.createResolved(new GameProfile(
                UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8)), "",
                new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", value)))));
    }
}
