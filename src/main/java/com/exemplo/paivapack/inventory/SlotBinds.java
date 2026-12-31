package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Liga um espaço do inventário a um da barra, e shift e um clique troca os dois, como apertar o número da barra em cima do item. Duas vezes no mesmo espaço tranca ele. */
public final class SlotBinds {
    private static final int BAR = 36;
    private static final int NONE = -1;
    private static final Ink ink = new Ink();
    private static int first = NONE;

    private SlotBinds() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("prender", InputConstants.KEY_B, category);
        Config c = PaivaPack.config();
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            first = NONE;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!c.slotBinds && !c.slotLocks || !SkyBlock.active() || !key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                if (slot != null && slot.index >= 5 && slot.index < BAR + 9) press(c, slot);
                return false;
            });
            Clicks.handle(screen, event -> {
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                if (!c.slotBinds || !SkyBlock.active() || event.button() != 0 || !mc.hasShiftDown() || slot == null || !inventory.getMenu().getCarried().isEmpty()) return false;
                int other = partner(c.slotPairs, slot.index);
                if (other == NONE) return false;
                if (SlotLocks.has(slot) || SlotLocks.has(inventory.getMenu().getSlot(other))) {
                    SlotLocks.told();
                    return true;
                }
                int bag = Math.min(slot.index, other);
                int bar = Math.max(slot.index, other) - BAR;
                mc.gameMode.handleContainerInput(inventory.getMenu().containerId, bag, bar, ContainerInput.SWAP, mc.player);
                return true;
            });
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if ((c.slotBinds || c.slotLocks) && SkyBlock.active()) draw(c, inventory, g, mx, my); });
        });
    }

    /** O outro lado da ligação, ou -1. */
    static int partner(Map<Integer, Integer> pairs, int slot) {
        if (pairs.containsKey(slot)) return pairs.get(slot);
        for (Map.Entry<Integer, Integer> e : pairs.entrySet()) if (e.getValue() == slot) return e.getKey();
        return NONE;
    }

    private static void press(Config c, Slot over) {
        int slot = over.index;
        if (first == NONE && SlotLocks.has(over) || c.slotLocks && (first == slot || !c.slotBinds)) {
            first = NONE;
            SlotLocks.flip(over);
        } else if (first == NONE && partner(c.slotPairs, slot) != NONE) {
            c.slotPairs.entrySet().removeIf(e -> e.getKey() == slot || slot >= BAR && e.getValue() == slot);
            c.save();
            Alerts.quiet(t("Ligação desfeita", "Slots unbound"));
        } else if (first == NONE) {
            first = slot;
            Alerts.quiet(c.slotLocks ? t("Escolha outro espaço para ligar, ou B de novo para trancar", "Pick another slot to bind, or B again to lock") : t("Escolha outro espaço para ligar", "Pick another slot to bind"));
        } else {
            int bag = Math.min(first, slot);
            int bar = Math.max(first, slot);
            first = NONE;
            if (bag == bar) return;
            if (bag >= BAR || bar < BAR) {
                Alerts.quiet(t("Escolha um espaço de cima e um da barra", "Pick one slot above and one in the hotbar"));
                return;
            }
            c.slotPairs.put(bag, bar);
            c.save();
            Alerts.quiet(t("Ligados. Shift e clique troca os dois", "Bound. Shift-click swaps them"));
        }
    }

    private static void draw(Config c, InventoryScreen screen, GuiGraphicsExtractor g, int mx, int my) {
        Slot over = ((ContainerScreenAccessor) screen).paivapack$hovered();
        int other = over == null || !c.slotBinds ? NONE : partner(c.slotPairs, over.index);
        if (first == NONE && other == NONE) return;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        MarkStyle look = PaivaPack.config().mark(Kind.BOUND_SLOT);
        float thick = Math.max(1, Math.max(2, gui * 0.8F) * (float) look.width);
        ink.start();
        if (first != NONE) {
            float[] a = middle(screen, first, gui);
            ring(a, gui);
            ink.line(a[0], a[1], mx * gui, my * gui, thick, Colors.argb(0.9 * look.line, look.color(Colors.MOON)));
        } else {
            float[] a = middle(screen, over.index, gui);
            float[] b = middle(screen, other, gui);
            ring(a, gui);
            ring(b, gui);
            ink.line(a[0], a[1], b[0], b[1], thick, Colors.argb(0.55 * look.line, look.color(Colors.MOON)));
        }
        ink.show(g);
    }

    private static void ring(float[] at, int gui) {
        MarkStyle look = PaivaPack.config().mark(Kind.BOUND_SLOT);
        int color = look.color(Colors.MOON);
        if (look.fill > 0) ink.round(at[0] - 8 * gui, at[1] - 8 * gui, 16 * gui, 16 * gui, 3 * gui, Colors.argb(look.fill, color));
        ink.ring(at[0] - 8 * gui, at[1] - 8 * gui, 16 * gui, 16 * gui, 3 * gui, Math.max(1, Math.round(gui / 2 * (float) look.width)), Colors.argb(look.line, color));
    }

    private static float[] middle(InventoryScreen screen, int index, int gui) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        Slot s = screen.getMenu().getSlot(index);
        return new float[] {(at.paivapack$left() + s.x + 8) * gui, (at.paivapack$top() + s.y + 8) * gui};
    }
}
