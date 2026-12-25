package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.SafeFile;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Equipamento e pet em uso. O servidor só mostra isso nos menus, então o mod lembra do que viu neles e
 * atualiza o pet pelas mensagens do chat. Guardado por perfil do SkyBlock.
 */
public final class Gear {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");

    private static final ItemStack[] equipment = new ItemStack[4];
    private static final Map<String, ItemStack> pets = new HashMap<>();
    private static ItemStack pet = ItemStack.EMPTY;
    private static Path folder;
    private static boolean changed;

    private Gear() { }

    /** Colar, capa, cinto e luva, de cima para baixo. */
    public static ItemStack equipment(int index) { return equipment[index]; }

    public static ItemStack pet() { return pet; }

    /** O desenho de um pet já visto no menu, pelo nome; vazio se nunca foi visto. */
    public static ItemStack pet(String name) { return pets.getOrDefault(name, ItemStack.EMPTY); }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(Gear::load);
        Arrays.fill(equipment, ItemStack.EMPTY);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && enabled()) chat(Texts.plain(message));
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!enabled() || !(screen instanceof AbstractContainerScreen<?> menu)) return;
            Menus.Kind kind = Menus.kind(Texts.plain(menu.getTitle()));
            if (kind == null) return;
            int[] ticks = {0};
            ScreenEvents.afterTick(screen).register(s -> {
                if (++ticks[0] % 5 == 0) read(menu, kind);
            });
            ScreenEvents.remove(screen).register(s -> save(Profile.id()));
        });
    }

    /** Outros servidores também têm menus de pets, que não podem trocar o que foi visto no SkyBlock. */
    private static boolean enabled() { return PaivaPack.config().equipment && KeyCommands.onHypixel(); }

    private static void chat(String text) {
        String name = Menus.petSummoned(text);
        if (name != null) setPet(pets.getOrDefault(name, ItemStack.EMPTY));
        else if (Menus.petDespawned(text)) setPet(ItemStack.EMPTY);
        else return;
        save(Profile.id());
    }

    private static void read(AbstractContainerScreen<?> menu, Menus.Kind kind) {
        Map<Integer, String> names = new HashMap<>();
        Map<Integer, ItemStack> items = new HashMap<>();
        for (Slot slot : menu.getMenu().slots) {
            if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
            items.put(slot.index, slot.getItem());
            names.put(slot.index, Texts.plain(slot.getItem().getHoverName()));
        }
        switch (kind) {
            case EQUIPMENT -> {
                if (!InventoryExtras.inRift()) readColumn(items, names, 1);
            }
            case SETS -> items.forEach((slot, item) -> {
                if (slot >= 36 && slot < 45 && item.is(Items.DYE.lime())) readColumn(items, names, slot % 9);
            });
            case PETS -> items.forEach((slot, item) -> {
                String name = Menus.petName(names.get(slot));
                if (name == null) return;
                ItemStack old = pets.get(name);
                if (old == null || !ItemStack.matches(old, item)) {
                    pets.put(name, item.copy());
                    changed = true;
                }
                if (inUse(item)) setPet(item);
            });
        }
    }

    private static void readColumn(Map<Integer, ItemStack> items, Map<Integer, String> names, int column) {
        List<Integer> slots = Menus.equipmentSlots(names, column);
        if (slots == null) return;
        for (int i = 0; i < 4; i++) {
            ItemStack item = slots.get(i) < 0 ? ItemStack.EMPTY : items.get(slots.get(i));
            if (ItemStack.matches(equipment[i], item)) continue;
            equipment[i] = item.copy();
            changed = true;
        }
    }

    static boolean inUse(ItemStack item) {
        ItemLore lore = item.get(DataComponents.LORE);
        return lore != null && lore.lines().stream().anyMatch(l -> Texts.plain(l).contains("Click to despawn"));
    }

    private static void setPet(ItemStack item) {
        if (ItemStack.matches(pet, item)) return;
        pet = item.copy();
        changed = true;
    }

    private static void load(String id) {
        boolean firstTime = Profile.id() == null; // o que foi visto antes de saber o perfil é deste
        if (!firstTime) save(Profile.id());
        Path file = folder.resolve(id + ".json");
        if (firstTime && changed && !Files.exists(file)) {
            save(id);
            return;
        }
        Arrays.fill(equipment, ItemStack.EMPTY);
        pets.clear();
        pet = ItemStack.EMPTY;
        changed = false;
        if (!Files.exists(file)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonArray saved = root.getAsJsonArray("equipamento");
            for (int i = 0; i < 4; i++) equipment[i] = decode(saved.get(i));
            pet = decode(root.get("pet"));
            root.getAsJsonObject("pets").entrySet().forEach(e -> pets.put(e.getKey(), decode(e.getValue())));
        } catch (IOException | JsonParseException | IllegalStateException | NullPointerException
                | IndexOutOfBoundsException e) {
            // Só uma lembrança do que os menus mostram: basta abrir os menus de novo
            LOG.warn("Não consegui ler o equipamento salvo", e);
        }
    }

    private static void save(String profile) {
        if (!changed || profile == null || ops() == null) return;
        changed = false;
        JsonObject root = new JsonObject();
        JsonArray list = new JsonArray();
        for (ItemStack item : equipment) list.add(encode(item));
        JsonObject all = new JsonObject();
        pets.forEach((name, item) -> all.add(name, encode(item)));
        root.add("equipamento", list);
        root.add("pet", encode(pet));
        root.add("pets", all);
        try {
            SafeFile.write(folder.resolve(profile + ".json"), root.toString());
        } catch (IOException e) {
            LOG.warn("Não consegui salvar o equipamento", e);
        }
    }

    private static DynamicOps<JsonElement> ops() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
    }

    static JsonElement encode(ItemStack item) {
        return ItemStack.OPTIONAL_CODEC.encodeStart(ops(), item).result().orElseGet(JsonObject::new);
    }

    static ItemStack decode(JsonElement json) {
        return ItemStack.OPTIONAL_CODEC.parse(ops(), json).result().orElse(ItemStack.EMPTY);
    }
}
