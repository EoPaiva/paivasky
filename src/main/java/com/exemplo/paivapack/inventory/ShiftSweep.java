package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Shift e botão apertados: cada item por onde o mouse passa vai para o outro lado, como no Mouse Tweaks. */
public final class ShiftSweep {
    private static final Set<String> CHESTS = Set.of("Chest", "Large Chest", "Personal Vault");
    /** Num arrasto rápido, ou com poucos quadros, o mouse pula espaços: o caminho é olhado a cada tantos pontos. */
    private static final double STEP = 6;
    /** Muitos cliques no mesmo instante parecem defeito para o servidor. */
    private static final int PER_TICK = 2;

    private final AbstractContainerScreen<?> screen;
    private final Set<Slot> passed = new HashSet<>();
    private final Deque<Slot> waiting = new ArrayDeque<>();
    /** O espaço em que o arrasto começou: só o lado dele anda. Nulo quando não há arrasto. */
    private Slot first;
    private double x;
    private double y;

    private ShiftSweep(AbstractContainerScreen<?> screen) { this.screen = screen; }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, opened, width, height) -> {
            if (!(opened instanceof AbstractContainerScreen<?> chest) || opened instanceof CreativeModeInventoryScreen || Untouched.is(opened)) return;
            ShiftSweep sweep = new ShiftSweep(chest);
            // O primeiro item é do clique normal do jogo; se outra função usou o clique, aqui não chega
            ScreenMouseEvents.afterMouseClick(opened).register((s, event, used) -> {
                sweep.start(event);
                return used;
            });
            ScreenMouseEvents.allowMouseDrag(opened).register((s, event, dx, dy) -> !sweep.drag(event));
            ScreenMouseEvents.allowMouseRelease(opened).register((s, event) -> {
                sweep.first = null;
                return true;
            });
            ScreenEvents.afterTick(opened).register(s -> sweep.send());
        });
    }

    private void start(MouseButtonEvent event) {
        first = null;
        passed.clear();
        if (!PaivaPack.config().shiftSweep || event.button() != 0 || !event.hasShiftDown() || !screen.getMenu().getCarried().isEmpty() || !storage()) return;
        first = at(event.x(), event.y());
        if (first == null) return;
        passed.add(first);
        x = event.x();
        y = event.y();
    }

    /** Em menus e lojas do SkyBlock o clique compra, vende ou abre outra coisa: lá não vale. */
    private boolean storage() {
        if (!SkyBlock.active() || screen instanceof InventoryScreen) return true;
        String title = Texts.plain(screen.getTitle()).strip();
        return CHESTS.contains(title) || Storage.page(title) != null;
    }

    private boolean drag(MouseButtonEvent event) {
        if (first == null || event.button() != 0) return false;
        double far = Math.hypot(event.x() - x, event.y() - y);
        int steps = Math.max(1, (int) Math.ceil(far / STEP));
        if (Minecraft.getInstance().hasShiftDown()) for (int i = 1; i <= steps; i++) pass(at(x + (event.x() - x) * i / steps, y + (event.y() - y) * i / steps));
        x = event.x();
        y = event.y();
        return true;
    }

    private void pass(Slot slot) {
        if (slot == null || slot.container != first.container || !movable(slot) || !passed.add(slot)) return;
        waiting.add(slot);
    }

    private static boolean movable(Slot slot) {
        if (!slot.hasItem()) return false;
        return !SkyBlock.active() || SkyBlockItem.isReal(slot.getItem()) && !SkyBlockItem.id(slot.getItem()).equals("SKYBLOCK_MENU");
    }

    private void send() {
        for (int i = 0; i < PER_TICK && !waiting.isEmpty(); i++) {
            Slot slot = waiting.poll();
            if (movable(slot)) ((ContainerScreenAccessor) screen).paivapack$click(slot, slot.index, 0, ContainerInput.QUICK_MOVE);
        }
    }

    private Slot at(double mouseX, double mouseY) {
        double px = mouseX - ((ContainerScreenAccessor) screen).paivapack$left();
        double py = mouseY - ((ContainerScreenAccessor) screen).paivapack$top();
        for (Slot s : screen.getMenu().slots) if (s.isActive() && px >= s.x - 1 && px < s.x + 17 && py >= s.y - 1 && py < s.y + 17) return s;
        return null;
    }
}
