package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SkyHour;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/** "/ceu noite" muda a hora do céu só na tela do jogador. "/ceu normal" devolve. */
public final class SkyChanger {
    private static final String[] HOURS = {"dia", "meio-dia", "tarde", "por-do-sol", "noite", "meia-noite", "amanhecer", "normal"};

    private SkyChanger() { }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"ceu", "skytime"}) {
                dispatcher.register(ClientCommands.literal(name).then(ClientCommands.argument("hora", StringArgumentType.greedyString()).suggests((c, all) -> {
                    for (String hour : HOURS) if (hour.startsWith(all.getRemainingLowerCase())) all.suggest(hour);
                    return all.buildFuture();
                }).executes(c -> set(StringArgumentType.getString(c, "hora")))));
            }
        });
    }

    private static int set(String text) {
        Config c = PaivaPack.config();
        int hour = SkyHour.read(text);
        boolean normal = text.strip().equalsIgnoreCase("normal");
        if (hour < 0 && !normal) {
            Offer.say(t("Escolha uma hora: ", "Pick a time: ") + String.join(", ", HOURS) + t(", ou de 0 a 23999.", ", or 0 to 23999."), Colors.DANGER);
            return 0;
        }
        c.skyClock = !normal;
        if (!normal) c.skyTime = hour;
        c.save();
        return 1;
    }
}
