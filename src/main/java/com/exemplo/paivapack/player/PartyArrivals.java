package com.exemplo.paivapack.player;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.PartyCard;
import com.exemplo.paivapack.core.PartyMember;
import com.exemplo.paivapack.core.PlayerBag;
import com.exemplo.paivapack.player.PlayerSource.Lookup;
import com.exemplo.paivapack.player.PlayerSource.State;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Alguém entrou pelo Party Finder: o cartão dele no chat, só para você. Cada entrada é uma busca, e nada fica perguntando depois. */
public final class PartyArrivals {
    /** Quanto esperar pela descrição dos itens; o cartão sai sem ela se demorar. */
    private static final int PATIENCE = 6 * 20;

    private static final class Wait {
        final PartyMember who;
        final Lookup lookup;
        PartyCard card;
        int ticks;

        Wait(PartyMember who, Lookup lookup) {
            this.who = who;
            this.lookup = lookup;
        }
    }

    private static final List<Wait> waiting = new ArrayList<>();

    private PartyArrivals() { }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().partyStats || !PlayerSource.linked() || !SkyBlock.active()) return;
            PartyMember who = PartyMember.joined(Texts.plain(message));
            if (who != null && !who.name().equals(Minecraft.getInstance().getUser().getName())) waiting.add(new Wait(who, PlayerSource.find(who.name())));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!waiting.isEmpty()) waiting.removeIf(PartyArrivals::told); });
    }

    private static boolean told(Wait w) {
        if (w.lookup.state() == State.LOADING) return false;
        if (w.lookup.state() != State.READY) { // o nome ainda serve para tentar o perfil depois
            Offer.line(w.who.name() + ": " + t("o perfil não veio ", "no profile yet "), t("[Ver perfil]", "[See profile]"), "pv " + w.who.name());
            return true;
        }
        if (w.card == null) w.card = PartyCard.of(w.who, w.lookup.member(), PartyChat.mayLead());
        boolean all = true;
        for (String place : w.card.places()) all &= w.lookup.bag(place) != null;
        if (!all && ++w.ticks < PATIENCE) return false;
        w.card.lines().forEach(line -> Offer.add(paint(line, w.lookup)));
        return true;
    }

    private static Component paint(List<PartyCard.Bit> line, Lookup lookup) {
        MutableComponent all = Component.empty();
        for (PartyCard.Bit b : line) {
            if (!all.getSiblings().isEmpty()) all.append("  ");
            Component tip = b.item() != null ? described(b, lookup) : b.tip().isEmpty() ? null : Component.literal(String.join("\n", b.tip()));
            all.append(b.command() != null ? Offer.button(b.text(), b.color(), b.command(), null) : tip != null ? Offer.noted(b.text(), b.color(), tip) : Offer.text(b.text(), b.color()));
        }
        return all;
    }

    /** O item como o jogo o descreve; só o nome quando a descrição não chegou. */
    private static Component described(PartyCard.Bit b, Lookup lookup) {
        PlayerBag bag = lookup.bag(b.item().place());
        if (bag != null) for (PlayerBag.Thing thing : bag.things().values()) {
            if (!thing.id().equals(b.item().key())) continue;
            MutableComponent all = Component.empty().append(Texts.clean(Component.literal(thing.name())));
            for (String l : thing.lore()) all.append("\n").append(Texts.clean(Component.literal(l)));
            return all;
        }
        return Component.literal(b.text());
    }
}
