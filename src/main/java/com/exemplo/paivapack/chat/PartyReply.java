package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PartyList;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** O {@code /pl} em poucas linhas e com botões. A resposta do servidor só some quando foi entendida inteira; se não, ela volta como veio. */
final class PartyReply {
    private static final int PATIENCE = 60;
    private static final int QUIET = 10;
    private static PartyList list;
    private static final List<Component> hidden = new ArrayList<>();
    /** Ticks até desistir. */
    private static int left;

    private PartyReply() { }

    static void register() {
        ClientSendMessageEvents.COMMAND.register(command -> {
            if (!PaivaPack.config().partyButtons || !KeyCommands.onHypixel() || !command.strip().matches("(?i)pl|(p|party) list")) return;
            giveBack();
            list = new PartyList();
            left = PATIENCE;
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || list == null || !take(message));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (list == null || --left > 0) return;
            if (list.complete()) show();
            else giveBack();
        });
    }

    private static boolean take(Component message) {
        String text = Texts.plain(message);
        PartyList.Step step = PartyList.Step.PART;
        for (String line : text.split("\n")) {
            step = list.read(line);
            if (step != PartyList.Step.PART) break;
        }
        if (step == PartyList.Step.NOT_MINE) {
            // Conversa dos outros, antes ou no meio da resposta, passa. Logo depois do traço, é uma resposta que não é a lista
            if (list.started() || hidden.isEmpty()) return false;
            PartyChat.heard(text);
            hidden.add(message);
            giveBack();
            return true;
        }
        text.lines().forEach(PartyChat::heard); // quem aprende o líder pelo chat não vê mensagem escondida
        hidden.add(message);
        if (step == PartyList.Step.DONE) {
            if (list.complete()) show();
            else giveBack();
        } else if (list.started()) left = QUIET;
        return true;
    }

    private static void giveBack() {
        hidden.forEach(Offer::giveBack);
        forget();
    }

    private static void forget() {
        hidden.clear();
        list = null;
    }

    private static void show() {
        String me = Minecraft.getInstance().getUser().getName();
        boolean lead = list.leader().equalsIgnoreCase(me);
        MutableComponent head = Component.empty().append(Offer.text(t("Grupo ", "Party "), Colors.WHITE)).append(Offer.text(1 + list.others().size() + "  ", Colors.DIM));
        if (lead) head.append(Offer.button(t("[Levar]", "[Warp]"), Colors.MOON, "p warp", t("Leva o grupo para o seu servidor", "Brings the party to your server"))).append("  ")
                .append(Offer.button(t("[Liberar convites]", "[Allow invites]"), Colors.MOON, "p settings allinvite", t("Todos podem convidar. Clique de novo para fechar", "Everyone can invite. Click again to close")));
        Offer.add(head);
        person(list.leader(), t("líder", "leader"), false, me);
        for (String name : list.others()) person(name, "", lead, me);
        forget();
    }

    private static void person(String name, String role, boolean buttons, String me) {
        MutableComponent line = Component.empty().append("  ").append(Offer.button(name, name.equalsIgnoreCase(me) ? Colors.MOON : Colors.WHITE, "pv " + name, t("Abrir o perfil", "Open the profile")));
        if (!role.isEmpty()) line.append(Offer.text("  " + role, Colors.DIM));
        if (buttons) line.append("  ").append(Offer.button(t("[Passar]", "[Transfer]"), Colors.READY, "p transfer " + name, t("Dar a liderança a ", "Give the lead to ") + name))
                .append("  ").append(Offer.button(t("[Expulsar]", "[Kick]"), Colors.DANGER, "p kick " + name, t("Tirar do grupo", "Remove from the party")));
        Offer.add(line);
    }
}
