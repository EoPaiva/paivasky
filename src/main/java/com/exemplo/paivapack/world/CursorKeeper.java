package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CursorMemory;
import com.exemplo.paivapack.core.CursorMemory.Kind;
import com.exemplo.paivapack.ui.FindScreen;
import com.exemplo.paivapack.ui.SafariScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;

/** O mouse no lugar entre um menu e outro. Só o cursor: nunca vira a câmera e nunca clica. */
public final class CursorKeeper {
    private static final CursorMemory memory = new CursorMemory();
    private static Kind last = Kind.OTHER;
    private static ClientLevel where;

    private CursorKeeper() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> last = kind(screen));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == where && mc.isWindowActive()) return;
            where = mc.level;
            memory.forget();
        });
    }

    private static Kind kind(Screen s) {
        if (s instanceof InventoryScreen || s instanceof CreativeModeInventoryScreen) return Kind.BAG;
        // Placas e livros fazem parte do caminho: a quantidade no Bazar, o preço no leilão
        boolean chain = s instanceof AbstractContainerScreen<?> || s instanceof AbstractSignEditScreen || s instanceof FindScreen || s instanceof BookViewScreen;
        return chain || s != null && s.getClass().getPackageName().equals(SafariScreen.class.getPackageName()) ? Kind.MENU : Kind.OTHER;
    }

    private static long now() { return System.nanoTime() / 1_000_000; }

    /** A última tela fechou e o jogo vai prender o mouse. */
    public static void left(double x, double y) {
        var window = Minecraft.getInstance().getWindow();
        memory.leave(last, x, y, window.getScreenWidth(), window.getScreenHeight(), now());
        last = Kind.OTHER;
    }

    /** Uma tela abriu e o jogo vai soltar o mouse. @return onde pôr, ou nulo para o meio */
    public static double[] opened() {
        Minecraft mc = Minecraft.getInstance();
        double[] at = memory.open(kind(mc.gui.screen()), PaivaPack.config().cursorMode, mc.isWindowActive(), mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight(), now());
        return PaivaPack.config().keepCursor ? at : null;
    }
}
