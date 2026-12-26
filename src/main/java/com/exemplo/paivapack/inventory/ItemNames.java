package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.FancyName;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** O nome que a pessoa deu ao item. Muda só o que aparece na tela dela: as contas do mod seguem com o nome de verdade. */
public final class ItemNames {
    /** O nome de cada item já visto; vazio quando é o original. */
    private static final Map<ItemStack, Optional<Component>> seen = new WeakHashMap<>();

    private ItemNames() { }

    public static void register() {
        ItemTooltipCallback.EVENT.register((item, context, type, lines) -> {
            Component mine = lines.isEmpty() || Untouched.open() ? null : of(item);
            if (mine != null) lines.set(0, mine);
        });
    }

    /** O código que só este item tem; vazio em pilhas, materiais e botões de menu. */
    public static String id(ItemStack item) { return item.isEmpty() ? "" : SkyBlockItem.tag(item).getStringOr("uuid", ""); }

    /** O nome dado pela pessoa, ou nulo. */
    public static Component of(ItemStack item) {
        var c = PaivaPack.config();
        if (!c.renameItems || c.itemNames.isEmpty() || item.isEmpty() || !SkyBlock.active() || !Minecraft.getInstance().isSameThread()) return null;
        return seen.computeIfAbsent(item, i -> Optional.ofNullable(c.itemNames.get(id(i))).map(n -> draw(FancyName.read(n)))).orElse(null);
    }

    public static boolean renamed(ItemStack item) { return PaivaPack.config().itemNames.containsKey(id(item)); }

    /** Como está agora, com as cores: o nome dado ou o do jogo. */
    public static FancyName now(ItemStack item) {
        String mine = PaivaPack.config().itemNames.get(id(item));
        return mine == null ? original(item) : FancyName.read(mine);
    }

    public static FancyName original(ItemStack item) {
        List<FancyName.Run> runs = new ArrayList<>();
        item.getStyledHoverName().visit((style, text) -> {
            int color = style.getColor() == null ? FancyName.WHITE : style.getColor().getValue();
            int marks = (style.isBold() ? FancyName.BOLD : 0) | (style.isUnderlined() ? FancyName.UNDERLINE : 0) | (style.isStrikethrough() ? FancyName.STRIKE : 0)
                    | (style.isObfuscated() ? FancyName.MAGIC : 0);
            if (text.indexOf('§') >= 0) runs.addAll(FancyName.read(text).runs());
            else if (!text.isEmpty()) runs.add(new FancyName.Run(text, color, marks));
            return Optional.empty();
        }, Style.EMPTY);
        return FancyName.of(runs);
    }

    /** Nome vazio ou igual ao original devolve o do jogo. Quem chama guarda o arquivo. */
    public static void set(ItemStack item, FancyName name) {
        String id = id(item);
        if (id.isEmpty()) return;
        if (name == null || name.isBlank() || name.equals(original(item))) PaivaPack.config().itemNames.remove(id);
        else PaivaPack.config().itemNames.put(id, name.saved());
        seen.clear();
    }

    public static Component draw(FancyName name) {
        MutableComponent all = Component.empty().withStyle(s -> s.withItalic(false));
        for (FancyName.Run r : name.runs()) all.append(Component.literal(r.text()).setStyle(style(r)));
        return all;
    }

    public static Style style(FancyName.Run r) {
        return Style.EMPTY.withColor(r.color()).withBold(has(r, FancyName.BOLD)).withItalic(has(r, FancyName.ITALIC)).withUnderlined(has(r, FancyName.UNDERLINE))
                .withStrikethrough(has(r, FancyName.STRIKE)).withObfuscated(has(r, FancyName.MAGIC));
    }

    private static boolean has(FancyName.Run r, int mark) { return (r.marks() & mark) != 0; }

    /** Tudo o que a pessoa carrega e que pode ter nome próprio, da mão para o resto. */
    public static List<ItemStack> all(Player player) {
        List<ItemStack> all = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        ItemStack hand = player.getMainHandItem();
        for (int i = -1; i < player.getInventory().getContainerSize(); i++) {
            ItemStack item = i < 0 ? hand : player.getInventory().getItem(i);
            String id = id(item);
            if (id.isEmpty() || ids.contains(id)) continue;
            ids.add(id);
            all.add(item);
        }
        return all;
    }

    /** Pela busca, o nome dado também acha o item. */
    static String words(ItemStack item) {
        Component mine = of(item);
        return Texts.plain(item.getHoverName()) + (mine == null ? "" : " " + mine.getString());
    }
}
