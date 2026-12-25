package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Refill;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/** Pegar dos sacks só o que falta. Cada comando ou botão do jogador manda um pedido, nunca vários. */
public final class Supplies {
    private static final Map<String, String> SHORT = Map.of("perolas", "ENDER_PEARL", "pearls", "ENDER_PEARL", "leaps", "SPIRIT_LEAP", "booms", "SUPERBOOM_TNT");

    private Supplies() { }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            SHORT.forEach((name, id) -> dispatcher.register(ClientCommands.literal(name).requires(c -> PaivaPack.config().refill && KeyCommands.onHypixel()).executes(c -> one(id))));
            for (String name : new String[] {"abastecer", "refill"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> PaivaPack.config().refill && KeyCommands.onHypixel()).executes(c -> all()));
            }
        });
    }

    private static int one(String id) {
        Refill.Need need = Refill.need(id, Stash.carried());
        if (need == null) Offer.say(ItemDrawer.name(id) + t(": você já tem o bastante.", ": you already have enough."), Colors.READY);
        else KeyCommands.send(need.command());
        return 1;
    }

    private static int all() {
        List<Refill.Need> needs = Refill.needs(Stash.carried());
        if (needs.isEmpty()) Offer.say(t("Está tudo abastecido.", "You are fully stocked."), Colors.READY);
        for (Refill.Need n : needs) {
            Offer.line(ItemDrawer.name(n.id()) + t(": tem ", ": you have ") + n.have() + t(", faltam ", ", missing ") + n.missing() + ". ", t("[Pegar do sack]", "[Get from sack]"), n.command());
        }
        return 1;
    }
}
