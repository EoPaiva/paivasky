package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientLevel;

/** Segura a câmera enquanto se planta, para um esbarrão no mouse não estragar a fileira. Solta sozinho ao mudar de ilha. */
public final class MouseLock {
    private static boolean on;
    private static ClientLevel where;

    private MouseLock() { }

    public static boolean on() { return on && PaivaPack.config().mouseLock; }

    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("travarmouse", InputConstants.UNKNOWN.getValue(), category);
        Hud.add(new Panel("mouse", "Mouse travado", "Mouse locked", Stack.Side.RIGHT, () -> PaivaPack.config().mouseLock, () -> on() ? row() : List.of(), MouseLock::row));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"travarmouse", "lockmouse"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> PaivaPack.config().mouseLock).executes(c -> flip()));
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (PaivaPack.config().mouseLock) flip();
            if (mc.level != where || !PaivaPack.config().mouseLock) {
                where = mc.level;
                on = false;
            }
        });
    }

    private static List<Row> row() { return List.of(Row.of("Mouse", t("travado", "locked"), Colors.READY)); }

    private static int flip() {
        on = !on;
        Alerts.quiet(on ? t("Mouse travado. /travarmouse solta", "Mouse locked. /lockmouse frees it") : t("Mouse solto", "Mouse free"));
        return 1;
    }
}
