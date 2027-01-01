package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.OldLooks;
import com.google.common.collect.MapMaker;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;

/** Desenha os itens do SkyBlock como eles eram, sem o pacote de texturas do servidor. O pacote continua baixado e carregado: só o desenho muda. */
public final class PlainLook {
    private static final Map<String, Identifier> models = new HashMap<>();
    private static final Map<String, ResolvableProfile> heads = new HashMap<>();
    /** Os dados de cada item, só para ler: pedir ao jogo copia tudo, e isto roda a cada quadro. */
    private static final Map<CustomData, CompoundTag> tags = new MapMaker().weakKeys().makeMap();
    /** Se o pacote já foi visto, e com qual ajuste os arquivos dele foram lidos por último. */
    private static volatile boolean loaded;
    private static volatile boolean plain;

    private PlainLook() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean want = PaivaPack.config().noHypixelTextures;
            if (!loaded || want == plain || mc.gui.screen() != null || mc.gui.overlay() != null) return;
            plain = want; // as cores do texto e as dicas só mudam lendo as texturas de novo
            mc.reloadResourcePacks();
        });
    }

    private static boolean on() { return PaivaPack.config().noHypixelTextures && !Untouched.open(); }

    private static boolean theirs(Identifier id) { return id != null && id.getNamespace().equals(OldLooks.PACK); }

    /** O desenho que o item vai ter. */
    public static Identifier model(ItemStack item, Identifier sent) {
        if (!theirs(sent) || !on()) return sent;
        CompoundTag tag = tag(item);
        String id = tag.getStringOr("id", "");
        if (id.isEmpty()) return tag.contains("quiver_arrow") ? model("arrow", sent) : sent;
        String form = OldLooks.form(id, sent.getPath(), tag.getIntOr("td_attune_mode", -1), tag.getStringOr("fungi_cutter_mode", ""), OldLooks.katana(id) && cooling(item));
        if (!form.isEmpty()) return model(form, sent);
        Catalog.Entry listed = listed(id);
        OldLooks.Look look = OldLooks.of(id, listed);
        if (look == null) return sent;
        if (!look.item().isEmpty()) return model(look.item(), sent);
        Identifier old = models.computeIfAbsent("=" + id, k -> own(ItemDrawer.modern("minecraft:" + Catalog.legacy(listed.material()), listed.damage())));
        return old == null ? sent : old;
    }

    /** Os dados do item, sem copiar de novo: as cópias que o jogo faz do item a cada quadro dividem o mesmo dado. Só para ler. */
    static CompoundTag tag(ItemStack item) {
        CustomData data = item.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : tags.computeIfAbsent(data, CustomData::copyTag);
    }

    private static boolean cooling(ItemStack item) {
        var player = Minecraft.getInstance().player;
        return player != null && player.getCooldowns().isOnCooldown(item);
    }

    private static Catalog.Entry listed(String id) {
        Catalog all = ItemDrawer.catalog();
        return all == null ? null : all.get(id);
    }

    private static Identifier model(String item, Identifier sent) {
        Identifier old = models.computeIfAbsent(item, k -> own(item(k)));
        return old == null ? sent : old;
    }

    private static Identifier own(Item kind) { return kind == null ? null : kind.components().get(DataComponents.ITEM_MODEL); }

    static Item item(String name) { return BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(name)).orElse(null); }

    /** A cabeça do item. O papel que o servidor manda não traz uma. */
    public static ResolvableProfile head(ItemStack item, ResolvableProfile sent) {
        if (sent != null || item.isEmpty() || item.is(Items.PLAYER_HEAD) || !theirs(item.get(DataComponents.ITEM_MODEL)) || !on()) return sent;
        CompoundTag tag = tag(item);
        String id = tag.getStringOr("id", "");
        if (id.isEmpty()) return null;
        String skin = tag.getStringOr("skin", "");
        ResolvableProfile worn = skin.isEmpty() ? null : head(skin);
        return worn == null ? head(id) : worn;
    }

    private static ResolvableProfile head(String id) {
        ResolvableProfile known = heads.get(id);
        if (known != null) return known;
        OldLooks.Look look = OldLooks.of(id, listed(id));
        if (look == null || look.head().isEmpty()) return null;
        known = Icons.profile(look.head());
        heads.put(id, known);
        return known;
    }

    /** A moldura da dica: a do pacote some, a comum fica. */
    public static Identifier tooltip(Identifier style) { return theirs(style) && on() ? null : style; }

    /** Tira da lista os arquivos do Minecraft que o pacote trocou, e põe no lugar o de baixo. */
    public static Map<Identifier, Resource> files(Map<Identifier, Resource> found, Function<Identifier, List<Resource>> all) {
        boolean want = PaivaPack.config().noHypixelTextures;
        // Com o pacote do servidor carregado, um do jogador que mexe nos mesmos itens não é ele
        boolean server = Minecraft.getInstance().getResourcePackRepository().getSelectedPacks().stream().anyMatch(p -> p.getPackSource() == PackSource.SERVER);
        Function<PackResources, Boolean> theirs = p -> (!server || p.location().source() == PackSource.SERVER) && hypixel(p);
        Map<PackResources, Boolean> packs = new IdentityHashMap<>(); // perguntar a cada arquivo abriria o zip de novo
        Map<Identifier, Resource> out = null;
        boolean seen = false;
        for (var e : found.entrySet()) {
            Identifier id = e.getKey();
            if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) || !OldLooks.covers(id.getPath()) || !packs.computeIfAbsent(e.getValue().source(), theirs)) continue;
            seen = true;
            if (!want) continue;
            if (out == null) out = new LinkedHashMap<>(found);
            Optional<Resource> below = all.apply(id).reversed().stream().filter(r -> !packs.computeIfAbsent(r.source(), theirs)).findFirst();
            if (below.isPresent()) out.put(id, below.get());
            else out.remove(id);
        }
        if (seen) {
            loaded = true;
            plain = want;
        }
        return out == null ? found : out;
    }

    private static boolean hypixel(PackResources pack) { return pack.getNamespaces(PackType.CLIENT_RESOURCES).contains(OldLooks.PACK); }
}
