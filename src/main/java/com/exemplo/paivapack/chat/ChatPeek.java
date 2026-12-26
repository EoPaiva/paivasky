package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.inventory.Untouched;
import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Com um menu aberto, segurar a tecla mostra o chat por cima, e a roda do mouse sobe nas mensagens. Soltar volta ao menu. */
public final class ChatPeek {
    private static boolean held;

    private ChatPeek() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("espiar", InputConstants.KEY_Z, category);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            held = false;
            if (!(screen instanceof AbstractContainerScreen<?>) || Untouched.is(screen)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!PaivaPack.config().chatPeek || !ChatView.on() || !key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                if (!held) ChatView.peekStart();
                held = true;
                return false;
            });
            ScreenKeyboardEvents.allowKeyRelease(screen).register((s, event) -> {
                if (key.matches(event)) held = false;
                return true;
            });
            // O menu está escondido atrás do chat: um clique ali acertaria um item sem querer
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !on());
            ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, across, turn) -> {
                if (!on()) return true;
                ChatView.peekScroll(turn);
                return false;
            });
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (on()) ChatView.peek(g); });
            ScreenEvents.remove(screen).register(s -> held = false);
        });
    }

    /** Trocar de janela com a tecla apertada não avisa que ela foi solta. */
    static boolean on() {
        if (held && !Minecraft.getInstance().isWindowActive()) held = false;
        return held;
    }
}
