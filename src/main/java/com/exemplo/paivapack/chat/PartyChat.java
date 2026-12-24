package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.PartyCommands;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.ScreenExtras;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * Alguém do grupo pede com "!warp" ou "!coords" e aparece um botão pronto. Nada é mandado sem o clique ou a tecla do jogador; só o drop
 * caro pode sair sozinho, e só para quem ligou essa opção.
 */
public final class PartyChat {
    private static final long REPEAT = 3000;
    private static final PartyCommands party = new PartyCommands();
    private static PartyCommands.Ask last;
    private static long at;
    private static String told;
    private static long toldAt;

    private PartyChat() { }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !KeyCommands.onHypixel()) return;
            String text = Texts.plain(message);
            party.message(text);
            PartyCommands.Ask ask = PaivaPack.config().partyCommands ? PartyCommands.read(text) : null;
            if (ask != null) asked(ask);
        });
        PartyReply.register();
    }

    /** Uma mensagem que outra parte do chat escondeu. */
    static void heard(String text) { party.message(text); }

    /** Sou o líder, ou ainda não se sabe quem é. */
    public static boolean mayLead() { return party.mayLead(Minecraft.getInstance().getUser().getName()); }

    /** Um drop caro: oferece contar ao grupo. O mesmo texto não sai duas vezes seguidas. */
    public static void drop(String what) {
        if (!PaivaPack.config().dropShare) return;
        long now = System.currentTimeMillis();
        if (what.equals(told) && now - toldAt < REPEAT) return;
        told = what;
        boolean soon = now - toldAt < REPEAT;
        toldAt = now;
        String command = "pc " + t("Dropei ", "I got ") + what;
        if (PaivaPack.config().dropShareAuto && !soon && (party.inParty() || SkyBlock.inDungeon())) KeyCommands.send(command);
        else Offer.line(what + " ", t("[Contar ao grupo]", "[Tell the party]"), command);
    }

    private static void asked(PartyCommands.Ask ask) {
        long now = System.currentTimeMillis();
        if (ask.equals(last) && now - at < REPEAT) return;
        String me = Minecraft.getInstance().getUser().getName();
        PartyCommands.Answer answer = PartyCommands.answer(ask, me, party.mayLead(me), PartyChat::fact);
        if (answer == null) return;
        last = ask;
        at = now;
        if (answer.command() == null) Alerts.show(ask.who() + " " + answer.button(), Colors.MOON);
        else Offer.line(ask.who() + ": !" + ask.what() + " ", answer.button(), answer.command(), !PartyCommands.careful(answer.command()));
    }

    private static String fact(String what) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (what) {
            case "coords" -> {
                BlockPos pos = mc.player.blockPosition();
                yield Coords.format(pos.getX(), pos.getY(), pos.getZ());
            }
            case "ping" -> ScreenExtras.ping() > 1 ? "Ping: " + ScreenExtras.ping() + " ms" : null;
            case "tps" -> ScreenExtras.tps() == null ? null : "TPS: " + ScreenExtras.tps();
            case "fps" -> "FPS: " + mc.getFps();
            case "area" -> SkyBlock.area();
            case "item" -> mc.player.getMainHandItem().isEmpty() ? null : Texts.plain(mc.player.getMainHandItem().getHoverName());
            case "time" -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            case "cf" -> random.nextBoolean() ? t("Cara", "Heads") : t("Coroa", "Tails");
            case "dice" -> t("Dado: ", "Dice: ") + random.nextInt(1, 7);
            case "8ball" -> new String[] {t("Sim", "Yes"), t("Não", "No"), t("Talvez", "Maybe"), t("Com certeza", "For sure"), t("Nem pensar", "No way")}[random.nextInt(5)];
            default -> null;
        };
    }
}
