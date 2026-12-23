package com.exemplo.paivapack.player;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.PartyMember;
import com.exemplo.paivapack.player.PlayerSource.Lookup;
import com.exemplo.paivapack.player.PlayerSource.State;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;

/** Alguém entrou pelo Party Finder: uma linha no chat, só para você, com o que interessa dele. Cada entrada é uma busca, e nada fica perguntando depois. */
public final class PartyArrivals {
    private record Wait(PartyMember who, Lookup lookup) { }

    private static final List<Wait> waiting = new ArrayList<>();

    private PartyArrivals() { }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().partyStats || !PlayerSource.linked() || !SkyBlock.active()) return;
            PartyMember who = PartyMember.joined(message.getString());
            if (who != null && !who.name().equals(Minecraft.getInstance().getUser().getName())) waiting.add(new Wait(who, PlayerSource.find(who.name())));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!waiting.isEmpty()) waiting.removeIf(PartyArrivals::told); });
    }

    private static boolean told(Wait w) {
        if (w.lookup.state() == State.LOADING) return false;
        if (w.lookup.state() == State.READY) Offer.line(w.who.name() + ": " + w.who.line(w.lookup.member()) + " ", t("[Ver perfil]", "[See profile]"), "pv " + w.who.name());
        return true; // sem resposta não há o que dizer, e o chat já é cheio
    }
}
