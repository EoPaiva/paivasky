package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Terminal;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Em um terminal do andar 7, o clique que não resolve nada não sai. Só para quem ligou; com Shift, passa. */
public final class TerminalGuard {
    private static final long AGAIN = 1500;
    private static long told;

    private TerminalGuard() { }

    /** Verdadeiro se este clique deve ser ignorado. */
    public static boolean keeps(AbstractContainerScreen<?> screen, Slot slot, int button) {
        if (!PaivaPack.config().wrongTerminal || slot == null || slot.container instanceof Inventory || !SkyBlock.inDungeon() || Minecraft.getInstance().hasShiftDown()) return false;
        Terminal terminal = Terminal.of(Texts.plain(screen.getTitle()).strip());
        if (terminal == null || !terminal.solver().on(PaivaPack.config()) || terminal.allows(SlotMarks.cells(screen.getMenu().slots, false), slot.index, button)) return false;
        long now = System.currentTimeMillis();
        if (now - told > AGAIN) Alerts.quiet(t("Clique errado segurado. Shift clica mesmo assim.", "Wrong click stopped. Hold Shift to click anyway."));
        told = now;
        return true;
    }
}
