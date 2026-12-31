package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.LockedSlots;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Espaços trancados: o que está neles não sai com clique, com tecla nem com a de largar. */
public final class SlotLocks {
    /** O número que o jogo usa para a tecla de trocar com a outra mão. */
    private static final int OFFHAND = 40;
    private static final Ink ink = new Ink();

    private SlotLocks() { }

    /** Sem menu aberto, a tecla de trocar de mão não passa por clique nenhum: ela é gasta aqui, antes de o jogo ver. */
    public static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.gui.screen() != null || !any()
                    || !LockedSlots.holds(locked(), mc.player.getInventory().getSelectedSlot(), OFFHAND)) return;
            while (mc.options.keySwapOffhand.consumeClick()) told();
        });
    }

    private static List<Integer> locked() { return PaivaPack.config().lockedSlots; }

    private static boolean any() { return PaivaPack.config().slotLocks && !locked().isEmpty() && SkyBlock.active(); }

    private static int number(Slot slot) { return slot != null && slot.container instanceof Inventory ? slot.getContainerSlot() : LockedSlots.NONE; }

    static boolean has(Slot slot) { return PaivaPack.config().slotLocks && locked().contains(number(slot)); }

    /** A mesma tecla tranca e solta. */
    static void flip(Slot slot) {
        boolean on = LockedSlots.flip(locked(), number(slot));
        PaivaPack.config().save();
        Alerts.quiet(on ? t("Espaço trancado. B solta", "Slot locked. B frees it") : t("Espaço solto", "Slot freed"));
    }

    /** Verdadeiro se este clique mexeria em um espaço trancado. */
    public static boolean keeps(AbstractContainerScreen<?> screen, Slot slot, int button, ContainerInput input) {
        if (!any()) return false;
        boolean number = input == ContainerInput.SWAP && (button >= 0 && button < 9 || button == OFFHAND);
        boolean held = LockedSlots.holds(locked(), number(slot), number ? button : LockedSlots.NONE);
        // O clique duplo junta os iguais do inventário inteiro
        if (!held && input == ContainerInput.PICKUP_ALL) {
            ItemStack carried = screen.getMenu().getCarried();
            held = screen.getMenu().slots.stream().anyMatch(s -> has(s) && ItemStack.isSameItemSameComponents(s.getItem(), carried));
        }
        // O botão do Bazar que vende o inventário inteiro
        if (!held && slot != null && number(slot) == LockedSlots.NONE && slot.hasItem()) {
            Set<String> sold = MenuHelp.sold(List.of(slot));
            held = !sold.isEmpty() && screen.getMenu().slots.stream().anyMatch(s -> has(s) && s.hasItem() && sold.contains(Texts.plain(s.getItem().getHoverName())));
        }
        if (held) told();
        return held;
    }

    /** O item da mão está em um espaço trancado. Na dungeon, a tecla de largar usa a habilidade da classe. */
    public static boolean keepsHeld() {
        if (!any() || SkyBlock.inDungeon() || !locked().contains(Minecraft.getInstance().player.getInventory().getSelectedSlot())) return false;
        told();
        return true;
    }

    static void told() { Alerts.quiet(t("Espaço trancado", "Slot locked")); }

    /** Um traço claro em volta e um cadeado. A origem é o canto do baú. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!any()) return;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        MarkStyle look = PaivaPack.config().mark(Kind.LOCKED_SLOT);
        ink.start();
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive() || !has(slot)) continue;
            float x = slot.x * gui;
            float y = slot.y * gui;
            if (look.fill > 0) ink.round(x, y, 16 * gui, 16 * gui, 3 * gui, Colors.argb(look.fill, look.color(Colors.WHITE)));
            ink.ring(x, y, 16 * gui, 16 * gui, 3 * gui, Math.max(1, Math.round(gui / 2 * (float) look.width)), Colors.argb(look.line, look.color(Colors.WHITE)));
            Protect.lock(ink, x + 11 * gui, y, gui, Colors.argb(1, look.color(Colors.WHITE)));
        }
        ink.show(g);
    }
}
