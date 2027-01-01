package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.HeadList;
import com.exemplo.paivapack.core.ItemLook;
import com.exemplo.paivapack.mixin.EquipmentAssetsAccessor;
import com.exemplo.paivapack.mixin.ModelManagerAccessor;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

/**
 * A aparência que a pessoa deu a cada item, como no Skyblocker (LGPL-3.0). Só o desenho muda, e só na tela dela. O Skyblocker troca o próprio
 * item em toda leitura; aqui só os pontos que desenham perguntam, para as contas do mod seguirem com o item de verdade e para não pesar.
 */
public final class ItemLooks {
    private static final ItemLook NONE = new ItemLook();
    private static final double SECOND = 1000;
    private static final long TICK = 50;
    private static final Map<String, ResolvableProfile> faces = new HashMap<>();
    private static final Map<String, ArmorTrim> trims = new HashMap<>();
    private static HolderLookup.Provider registries;

    private ItemLooks() { }

    /** O que está guardado para este item; vazio se nada mudou. Mexer nele não guarda nada. */
    public static ItemLook of(String uuid) {
        ItemLook look = PaivaPack.config().itemLooks.get(uuid);
        return look == null ? new ItemLook() : look;
    }

    /** Quem chama guarda o arquivo. */
    public static void edit(String uuid, Consumer<ItemLook> change) {
        ItemLook look = of(uuid).copy();
        change.accept(look);
        put(uuid, look);
    }

    public static void put(String uuid, ItemLook look) {
        if (uuid.isEmpty()) return;
        if (look.empty()) PaivaPack.config().itemLooks.remove(uuid);
        else PaivaPack.config().itemLooks.put(uuid, look);
    }

    private static ItemLook look(ItemStack item) {
        var c = PaivaPack.config();
        if (c.itemLooks.isEmpty() || !c.renameItems || item.isEmpty() || !SkyBlock.active() || !Minecraft.getInstance().isSameThread()) return NONE;
        return c.itemLooks.getOrDefault(PlainLook.tag(item).getStringOr("uuid", ""), NONE);
    }

    /** O desenho do item. Um que não existe, por um erro de digitação ou por faltar o pacote do servidor, deixa o do jogo. */
    public static Identifier model(ItemStack item, Identifier sent) {
        String mine = look(item).model;
        Identifier id = mine == null ? null : Identifier.tryParse(mine);
        return id != null && ((ModelManagerAccessor) Minecraft.getInstance().getModelManager()).paivapack$items().containsKey(id) ? id : sent;
    }

    /** O modelo da armadura no corpo. Um que não existe deixaria a peça invisível; fica o do jogo. */
    public static ResourceKey<EquipmentAsset> armor(ItemStack item, ResourceKey<EquipmentAsset> sent) {
        String mine = look(item).armor;
        Identifier id = mine == null ? null : Identifier.tryParse(mine);
        if (id == null) return sent;
        ResourceKey<EquipmentAsset> key = ResourceKey.create(EquipmentAssets.ROOT_ID, id);
        var all = ((EquipmentAssetsAccessor) Minecraft.getInstance().getEntityRenderDispatcher()).paivapack$equipment();
        return all.get(key) == EquipmentAssetManager.MISSING ? sent : key;
    }

    /** @return nulo quando a pessoa não escolheu */
    public static Boolean glint(ItemStack item) { return look(item).glint; }

    public static int color(ItemStack item, int sent) {
        ItemLook look = look(item);
        if (look.dye != null) return ARGB.opaque(look.dye.at(Util.getMillis() / SECOND));
        return look.color == null ? sent : ARGB.opaque(look.color);
    }

    public static ArmorTrim trim(ItemStack item, ArmorTrim sent) {
        ItemLook look = look(item);
        var connection = Minecraft.getInstance().getConnection();
        if (look.trimPattern == null || look.trimMaterial == null || connection == null) return sent;
        if (registries != connection.registryAccess()) {
            registries = connection.registryAccess();
            trims.clear();
        }
        String key = look.trimMaterial + ' ' + look.trimPattern;
        if (!trims.containsKey(key)) {
            var material = find(Registries.TRIM_MATERIAL, look.trimMaterial);
            var pattern = find(Registries.TRIM_PATTERN, look.trimPattern);
            trims.put(key, material == null || pattern == null ? null : new ArmorTrim(material, pattern));
        }
        ArmorTrim mine = trims.get(key);
        return mine == null ? sent : mine;
    }

    private static <T> Holder<T> find(ResourceKey<Registry<T>> kind, String name) {
        Identifier id = Identifier.tryParse(name);
        return id == null ? null : registries.lookup(kind).flatMap(all -> all.get(ResourceKey.create(kind, id))).orElse(null);
    }

    public static ResolvableProfile head(ItemStack item, ResolvableProfile sent) {
        ItemLook look = look(item);
        String texture = look.live != null ? live(look.live) : look.head;
        return texture == null || !item.is(Items.PLAYER_HEAD) ? sent : face(texture);
    }

    /** O quadro de agora de uma cabeça animada, ou nulo se ela saiu da lista. */
    public static String live(String id) {
        HeadList.Live head = HeadList.live().get(id);
        return head == null ? null : head.at(Util.getMillis() / TICK);
    }

    private static ResolvableProfile face(String texture) { return faces.computeIfAbsent(texture, Icons::profile); }

    /** Uma cabeça com este desenho; uma barreira se não há desenho. */
    public static ItemStack skull(String texture) {
        if (texture == null) return new ItemStack(Items.BARRIER);
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, face(texture));
        return head;
    }
}
