package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/** Escurece o mundo atrás dos painéis e da hotbar. "/escuro 40" escolhe a força; "/escuro" liga e desliga. */
final class DarkMode {
    private static final int MOST = 80;

    private DarkMode() { }

    static void register() {
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("paivapack", "dark"), (g, delta) -> {
            Config c = PaivaPack.config();
            if (c.darkMode) g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.argb(Math.clamp(c.darkness, 1, MOST) / 100.0, Colors.BLACK));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"escuro", "darkmode"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> set(!PaivaPack.config().darkMode, PaivaPack.config().darkness))
                        .then(ClientCommands.argument("forca", IntegerArgumentType.integer(0, MOST)).executes(c -> {
                            int much = IntegerArgumentType.getInteger(c, "forca");
                            return set(much > 0, much > 0 ? much : PaivaPack.config().darkness);
                        })));
            }
        });
    }

    private static int set(boolean on, int much) {
        Config c = PaivaPack.config();
        c.darkMode = on;
        c.darkness = much;
        c.save();
        Offer.say(on ? t("Modo escuro em ", "Dark mode at ") + much + t("%. Mude com /escuro 1 a 80.", "%. Change it with /darkmode 1 to 80.")
                : t("Modo escuro desligado.", "Dark mode off."), Colors.WHITE);
        return 1;
    }
}
