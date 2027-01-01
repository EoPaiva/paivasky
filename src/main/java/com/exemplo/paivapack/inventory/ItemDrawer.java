package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.OldLooks;
import com.exemplo.paivapack.core.PerfectDrop;
import com.exemplo.paivapack.core.PlayerBag;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.fixes.ItemIdFix;
import net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Desenha qualquer item do SkyBlock a partir do código dele, com a lista oficial do Hypixel. A lista só é buscada quando alguém precisa dela. */
public final class ItemDrawer {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final String ADDRESS = "https://api.hypixel.net/v2/resources/skyblock/items";
    /** Nomes e itens mudam nas atualizações do jogo: a lista guardada vale por meio dia. */
    private static final long AGE = Duration.ofHours(12).toMillis();
    private static final long RETRY = Duration.ofMinutes(2).toMillis();
    private static final int KEPT = 1500;
    /** Nomes que mudaram depois da versão 1.13. */
    private static final Map<String, String> RENAMED = new HashMap<>();
    private static final Map<String, ItemStack> made = new HashMap<>();
    private static volatile Catalog catalog;
    private static volatile long next;
    private static Map<String, String> names = Map.of();
    private static Catalog named;
    private static Path file;
    /** Um desenho que não existe: o jogo devolve sempre o mesmo aviso, e um novo a cada troca de pacote de texturas. */
    private static final Identifier NONE = Identifier.fromNamespaceAndPath("paivapack", "nada");
    private static ItemModel models;

    static {
        String[] pairs = ("sign oak_sign grass short_grass cactus_green green_dye rose_red red_dye dandelion_yellow yellow_dye melon_block melon mob_spawner spawner "
                + "spawn_egg pig_spawn_egg zombie_pigman_spawn_egg zombified_piglin_spawn_egg clownfish tropical_fish speckled_melon glistering_melon_slice "
                + "chain iron_chain").split(" ");
        for (int i = 0; i < pairs.length; i += 2) RENAMED.put("minecraft:" + pairs[i], "minecraft:" + pairs[i + 1]);
    }

    /** Os preços guardam os pets como "PET-TIGER-EPIC". */
    private static final String PET = "PET-";

    private ItemDrawer() { }

    public static void register(Path folder) {
        file = folder.resolve("itens.txt");
        ItemNames.official(id -> {
            Catalog.Entry e = catalog == null ? null : catalog.get(id);
            return e == null ? null : e.name();
        });
    }

    /** @return nulo enquanto a lista não chega */
    public static Catalog catalog() {
        if (catalog == null) load();
        return catalog;
    }

    public static void set(Catalog fresh) {
        catalog = fresh;
        made.clear();
    }

    /** O que o NPC do Rift paga em Motes; zero se ele não compra. */
    static double motes(String id) {
        Catalog c = catalog();
        Catalog.Entry e = c == null ? null : c.get(id);
        return e == null ? 0 : e.motes();
    }

    /** O que o NPC paga; zero se ele não compra ou se a lista ainda não chegou. */
    static double npc(String id) {
        Catalog c = catalog();
        Catalog.Entry e = c == null ? null : c.get(id);
        return e == null ? 0 : e.npc();
    }

    /** O código de um item pelo nome escrito no jogo, com ou sem o símbolo da frente; nulo se não existe. */
    public static String id(String name) {
        Catalog c = catalog();
        if (c == null) return null;
        if (named != c) {
            Map<String, String> all = new HashMap<>();
            for (Catalog.Entry e : c.entries()) all.putIfAbsent(bare(e.name()), e.id());
            all.putIfAbsent(bare(PerfectDrop.NAME), PerfectDrop.ID);
            names = all;
            named = c;
        }
        return names.get(bare(name));
    }

    private static String bare(String name) { return name.replaceAll("[^\\p{ASCII}]", "").strip().toLowerCase(java.util.Locale.ROOT); }

    /** Quanto custa comprar agora; zero se não se sabe. */
    public static double price(String id) {
        Prices now = Market.prices();
        return now == null ? 0 : now.buy(id);
    }

    /** O nome que o jogador vê, ou o código arrumado. */
    public static String name(String id) {
        if (id.startsWith(PET)) return ItemNames.of(id.substring(PET.length(), id.lastIndexOf('-')));
        Catalog c = catalog();
        Catalog.Entry e = c == null ? null : c.get(id);
        return e == null ? ItemNames.item(id) : e.name();
    }

    private static void load() {
        long now = System.currentTimeMillis();
        if (now < next || file == null) return;
        next = now + RETRY;
        Thread.ofVirtual().name("PaivaPack itens").start(() -> {
            try {
                Catalog old = Files.exists(file) ? Catalog.fromText(Files.readString(file)) : null;
                if (Files.exists(file) && System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis() < AGE) {
                    Catalog kept = old;
                    if (!kept.entries().isEmpty()) { // vazia quando foi guardada por uma versão antiga do mod
                        catalog = kept;
                        return;
                    }
                }
                Catalog fresh;
                try (InputStream in = Web.open(ADDRESS, "PaivaPack")) {
                    fresh = Catalog.parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                }
                catalog = fresh;
                Away.compare(old, fresh);
                SafeFile.write(file, fresh.toText());
            } catch (IOException | RuntimeException e) {
                LOG.warn("Não consegui buscar a lista de itens: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** O item da lista, com nome e desenho; uma barreira quando ele não existe. */
    public static ItemStack of(String id) {
        Catalog c = catalog();
        Catalog.Entry e = c == null ? null : c.get(id);
        if (e == null && id.startsWith(PET)) {
            ItemStack pet = PetPanel.find(name(id));
            if (!pet.isEmpty()) return pet;
        }
        if (e == null) return new ItemStack(Items.BARRIER);
        ItemModel none = Minecraft.getInstance().getModelManager().getItemModel(NONE);
        if (made.size() > KEPT || none != models) made.clear(); // o pacote do servidor pode chegar depois
        models = none;
        return made.computeIfAbsent(id, k -> {
            ItemStack item = item("minecraft:" + Catalog.legacy(e.material()), e.damage(), e, id);
            item.set(DataComponents.CUSTOM_NAME, plain("§f" + e.name()));
            return item;
        });
    }

    /** O item de outro jogador, como ele aparece no jogo. */
    public static ItemStack of(PlayerBag.Thing t) {
        Catalog c = catalog();
        Catalog.Entry e = c == null ? null : c.get(t.id());
        ItemStack item = item(ItemIdFix.getItem(t.legacy()), t.damage(), e, t.id());
        item.setCount(Math.clamp(t.count(), 1, 99));
        if (!t.name().isEmpty()) item.set(DataComponents.CUSTOM_NAME, plain(t.name()));
        if (!t.lore().isEmpty()) item.set(DataComponents.LORE, new ItemLore(t.lore().stream().map(ItemDrawer::plain).toList()));
        return item;
    }

    /** O texto do servidor traz as próprias cores; o jogo só não pode deixá-lo em itálico. */
    private static Component plain(String text) {
        MutableComponent line = Component.literal(text);
        return line.withStyle(s -> s.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY));
    }

    private static ItemStack item(String old, int damage, Catalog.Entry e, String id) {
        ItemStack item;
        boolean drawn = e != null && drawn(e.model());
        OldLooks.Look look = e == null || drawn || e.model().isEmpty() ? null : OldLooks.of(id, e); // sem o pacote do servidor, melhor o desenho antigo do que um papel
        if (look != null && !look.head().isEmpty()) item = Icons.head(look.head());
        else if (look != null && PlainLook.item(look.item()) != null) item = new ItemStack(PlainLook.item(look.item()));
        else if (e != null && !e.skin().isEmpty()) item = Icons.head(e.skin());
        else {
            Item kind = modern(old, damage);
            if (kind == null && e != null) kind = modern("minecraft:" + Catalog.legacy(e.material()), e.damage());
            item = new ItemStack(kind == null ? Items.BARRIER : kind);
            if (e != null && e.color() >= 0) item.set(DataComponents.DYED_COLOR, new DyedItemColor(e.color()));
        }
        if (drawn) item.set(DataComponents.ITEM_MODEL, Identifier.parse(e.model()));
        if (e != null && e.shiny()) item.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (!id.isEmpty()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", id);
            item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return item;
    }

    /** Os itens novos do SkyBlock são um papel com o desenho do pacote do servidor. */
    private static boolean drawn(String model) {
        Identifier id = model.isEmpty() ? null : Identifier.tryParse(model);
        var all = Minecraft.getInstance().getModelManager();
        return id != null && all.getItemModel(id) != all.getItemModel(NONE);
    }

    /** @return o item de hoje para um código da versão 1.8, ou nulo */
    public static Item modern(String old, int damage) {
        String now = ItemStackTheFlatteningFix.updateItem(old, damage);
        if (now == null) now = ItemStackTheFlatteningFix.updateItem(old, 0);
        if (now == null) now = old;
        Identifier id = Identifier.tryParse(RENAMED.getOrDefault(now, now));
        Item kind = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return kind == Items.AIR ? null : kind;
    }
}
