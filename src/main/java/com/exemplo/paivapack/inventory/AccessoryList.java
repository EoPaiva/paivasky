package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Accessories;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ao lado da bolsa de acessórios: o que falta, do poder mágico mais barato ao mais caro. */
public final class AccessoryList {
    private static final String OWNED = "acessorio.";
    private static final int LISTED = 14;
    private static final float WIDE = 330;
    private static final Ink ink = new Ink();
    private static List<Accessories.Missing> missing = List.of();
    private static Set<String> counted = Set.of();
    private static Prices with;

    private AccessoryList() { }

    static void register(Config c) {
        SlotMarks.add(title -> c.accessories && title.contains("Accessory Bag") ? AccessoryList::remember : null);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            boolean open = c.accessories && screen instanceof ContainerScreen chest && Texts.plain(chest.getTitle()).contains("Accessory Bag") && SkyBlock.active();
            if (open) ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> draw(g, (ContainerScreenAccessor) s));
        });
    }

    private static List<Mark> remember(List<Slot> slots) {
        for (Slot s : slots) {
            String id = s.container instanceof Inventory ? "" : SkyBlockItem.id(s.getItem());
            if (!id.isEmpty() && !Notes.book().has(OWNED + id)) Notes.book().set(OWNED + id, 1);
        }
        return List.of();
    }

    /** Para os testes. */
    public static String names() { return missing().stream().map(Accessories.Missing::name).toList().toString(); }

    private static List<Accessories.Missing> missing() {
        Catalog all = ItemDrawer.catalog();
        Prices prices = Market.prices();
        if (all == null || prices == null) return List.of();
        Set<String> owned = Notes.book().under(OWNED).keySet();
        if (prices != with || !owned.equals(counted)) {
            with = prices;
            counted = Set.copyOf(owned);
            missing = Accessories.missing(counted, all.entries(), prices::of);
        }
        return missing;
    }

    private static void draw(GuiGraphicsExtractor g, ContainerScreenAccessor at) {
        List<Accessories.Missing> all = missing();
        if (all.isEmpty()) return;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float s = Ink.scale();
        float width = Math.min(WIDE * s, at.paivapack$left() * gui - 24 * s);
        if (width < 150 * s) return;
        float x = at.paivapack$left() * gui - 14 * s - width;
        float y = at.paivapack$top() * gui + 20 * s;
        Type head = Style.VALUE.at(s);
        Type name = Style.DETAIL.at(s);
        ink.start();
        ink.shaded(head, t("Faltam ", "Missing ") + all.size(), x, y, Colors.argb(1, Colors.WHITE));
        String sub = t("preço por poder", "price per power");
        if (width > 240 * s) ink.shaded(name, sub, x + width - name.width(sub), y, Colors.argb(1, 0xBDBDBD));
        int rows = Math.min(LISTED, (int) ((Minecraft.getInstance().getWindow().getHeight() - y) / (22 * s)) - 1);
        for (int i = 0; i < Math.min(rows, all.size()); i++) {
            Accessories.Missing m = all.get(i);
            float base = y + (i + 1) * 22 * s + 4 * s;
            String each = Prices.format(m.each());
            String price = Prices.format(m.price());
            float right = x + width - head.width(each);
            ink.shaded(head, each, right, base, Colors.argb(1, Colors.READY));
            float left = x + width - 78 * s - name.width(price);
            ink.shaded(name, price, left, base, Colors.argb(1, 0xBDBDBD));
            ink.shaded(name, name.fit(m.name(), left - x - 10 * s), x, base, Colors.argb(1, 0xE4E4E4));
        }
        ink.show(g);
    }
}
