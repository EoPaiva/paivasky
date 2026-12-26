package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ItemCompare;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TooltipFit;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2ic;

/** Com o mouse sobre um item: comparar com outro, rolar a descrição que não cabe na tela e mudar o tamanho dela. */
public final class ItemHover {
    private static final float STEP = 18;
    private static final int TRACK = 0x26FFFFFF;
    private static final int THUMB = 0xB3FFFFFF;
    private static Map<String, ItemCompare.Change> pinned;
    private static String pinnedName = "";
    private static ItemStack pinnedItem = ItemStack.EMPTY;
    private static Slot scrolled;
    private static float down;
    private static float side;
    /** Passa da largura da tela: só aí Shift e a roda andam para os lados. */
    private static boolean wide;
    /** As listas do Shift estão à vista, e onde a descrição estava antes delas. */
    private static boolean listing;
    private static float before;

    /** Onde e de que tamanho a descrição sai, em medidas da interface. */
    public record Place(float x, float y, float scale, float width, float height) { }

    private ItemHover() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("comparar", InputConstants.KEY_K, category);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>) || Untouched.is(screen)) return;
            over(null);
            int size = PaivaPack.config().tooltipSize;
            ScreenMouseEvents.afterMouseScroll(screen).register((s, x, y, across, turn, used) -> {
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                if (!PaivaPack.config().tooltipScroll || slot == null || !slot.hasItem()) return used;
                over(slot);
                if (mc.hasControlDown()) resize((int) Math.signum(turn));
                else if (mc.hasShiftDown() && wide) side -= (float) (across + turn) * STEP;
                else {
                    side -= (float) across * STEP;
                    down -= (float) turn * STEP;
                }
                return used;
            });
            ScreenEvents.remove(screen).register(s -> { if (PaivaPack.config().tooltipSize != size) PaivaPack.config().save(); });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!PaivaPack.config().itemCompare || !key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                pin(slot == null ? ItemStack.EMPTY : slot.getItem());
                return false;
            });
        });
    }

    private static void pin(ItemStack item) {
        Tooltips.forget();
        if (item.isEmpty() || item == pinnedItem || !SkyBlockItem.isReal(item)) {
            pinned = null;
            pinnedItem = ItemStack.EMPTY;
            return;
        }
        pinned = ItemCompare.stats(SkyBlockItem.lore(item));
        pinnedItem = item;
        pinnedName = Texts.plain(item.getHoverName());
        Alerts.quiet(t("Comparando com ", "Comparing with ") + pinnedName);
    }

    /** Cada item começa do alto. */
    private static void over(Slot slot) {
        if (slot != null && slot == scrolled) return;
        scrolled = slot;
        down = side = before = 0;
        listing = false;
    }

    private static int gui() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    private static void resize(int by) { PaivaPack.config().tooltipSize = TooltipFit.step(gui(), TooltipFit.step(gui(), PaivaPack.config().tooltipSize) + by); }

    /** @return nulo quando ela cabe no tamanho normal: aí quem desenha é o jogo, sem nada no meio */
    public static Place place(AbstractContainerScreen<?> screen, ClientTooltipPositioner how, int x, int y, int width, int height) {
        Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
        if (!PaivaPack.config().tooltipScroll || slot == null || !slot.hasItem()) return null;
        over(slot);
        float scale = TooltipFit.scale(gui(), PaivaPack.config().tooltipSize);
        float w = width * scale;
        float h = height * scale;
        wide = TooltipFit.over(w, screen.width);
        if (listing != Tooltips.listing(slot.getItem())) {
            listing = !listing;
            if (listing) before = down;
            down = listing ? h - Tooltips.footTall() * scale : before;
        }
        side = Math.clamp(side, 0, TooltipFit.limit(w, screen.width));
        down = Math.clamp(down, 0, TooltipFit.limit(h, screen.height));
        if (scale == 1 && !TooltipFit.over(w, screen.width) && !TooltipFit.over(h, screen.height)) return null;
        Vector2ic at = how.positionTooltip(screen.width, screen.height, x, y, Mth.ceil(w), Mth.ceil(h));
        return new Place(TooltipFit.start(at.x(), w, screen.width, Math.round(side)), TooltipFit.start(at.y(), h, screen.height, Math.round(down)), scale, w, h);
    }

    /** Uma linha fina na beirada diz em que ponto da descrição você está. */
    public static void track(GuiGraphicsExtractor g, Place p, int width, int height) {
        int edge = TooltipFit.EDGE;
        if (TooltipFit.over(p.height, height)) {
            int x = Math.min(Math.round(p.x + p.width) + 1, width - 2);
            int room = height - 2 * edge;
            int bar = Math.max(8, Math.round(room * room / p.height));
            int at = edge + Math.round((room - bar) * down / TooltipFit.limit(p.height, height));
            g.fill(x, edge, x + 1, edge + room, TRACK);
            g.fill(x, at, x + 1, at + bar, THUMB);
        }
        if (TooltipFit.over(p.width, width)) {
            int y = Math.min(Math.round(p.y + p.height) + 1, height - 2);
            int room = width - 2 * edge;
            int bar = Math.max(8, Math.round(room * room / p.width));
            int at = edge + Math.round((room - bar) * side / TooltipFit.limit(p.width, width));
            g.fill(edge, y, edge + room, y + 1, TRACK);
            g.fill(at, y, at + bar, y + 1, THUMB);
        }
    }

    static List<Row> changes(ItemStack item) {
        if (pinned == null || item == pinnedItem || !PaivaPack.config().itemCompare) return List.of();
        List<ItemCompare.Change> all = ItemCompare.changes(pinned, ItemCompare.stats(SkyBlockItem.lore(item)));
        if (all.isEmpty()) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.text(t("Comparado com ", "Compared with ") + pinnedName, Colors.DIM)));
        for (ItemCompare.Change c : all) {
            String by = (c.by() < 0 ? "-" : "+") + SkyTime.number(Math.abs(c.by())) + (c.percent() ? "%" : "");
            rows.add(Row.of(c.stat(), by, c.by() < 0 ? Colors.DANGER : Colors.READY));
        }
        return rows;
    }
}
