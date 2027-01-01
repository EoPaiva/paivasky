package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.ChatRules;
import com.exemplo.paivapack.core.ChatRules.Topic;
import com.exemplo.paivapack.core.ChatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CritterNames;
import com.exemplo.paivapack.core.SafariChat;
import com.exemplo.paivapack.core.Nag;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.SeaCreatures;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** O que o pacote faz com cada mensagem: esconder, avisar, oferecer um botão, mostrar a hora e copiar. */
public final class ChatHelp {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final int DANGER = Colors.DANGER;

    private static final String QUIET = "calado.";
    private static final Nag nags = new Nag();
    private static SeaCreatures creatures;
    private static boolean hiding;
    /** A última mensagem escondida, do jeito que vai para o chat. */
    private static Component gone;

    private ChatHelp() { }

    public static void register() {
        creatures = SeaCreatures.load();
        Offer.register();
        PartyChat.register();
        Manners.register();
        ChatView.register();
        ChatFind.register();
        // Decidido pelo que o servidor escreveu. A mensagem segue para todo o resto do mod, que lê o pet, a pesca e as recargas nela
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) hiding = SkyBlock.active() && hidden(Texts.plain(message));
            return true;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            gone = hiding ? message : null;
            if (hiding) return;
            if (SkyBlock.active()) heard(Texts.plain(message));
            if (SkyBlock.active() && PaivaPack.config().snoozeNags) {
                int nag = Nag.key(Texts.plain(message));
                if (nags.tires(nag, System.currentTimeMillis())) Offer.line(t("Este lembrete se repete. ", "This reminder keeps coming. "), t("[Calar hoje]", "[Hush today]"), t("calar ", "hush ") + nag);
            }
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (ChatView.on() || !PaivaPack.config().chatCopy || event.button() != 0 || !Minecraft.getInstance().hasControlDown()) return true;
                String text = ((ChatLines) mc.gui.hud.getChat()).paivapack$at(event.x(), event.y());
                if (text == null) return true;
                mc.keyboardHandler.setClipboard(text);
                Alerts.quiet(t("Mensagem copiada", "Message copied"));
                return false;
            });
        });
    }

    /** Até a meia-noite, só neste perfil. */
    public static int hush(int nag) {
        Notes.book().set(QUIET + nag, LocalDate.now().toEpochDay());
        nags.forget(nag);
        Offer.say(t("Calado até amanhã.", "Hushed until tomorrow."), Colors.READY);
        return 1;
    }

    private static boolean hidden(String text) {
        Config c = PaivaPack.config();
        if (c.snoozeNags) {
            int nag = Nag.key(text);
            if (nag != 0 && Notes.book().get(QUIET + nag) == LocalDate.now().toEpochDay()) return true;
        }
        return c.chatFilter && ChatText.noise(text)
                || c.hideCombat && ChatRules.about(Topic.COMBAT, text)
                || c.hideAutopet && ChatRules.about(Topic.AUTOPET, text)
                || c.hideAds && ChatRules.about(Topic.ADS, text)
                || c.hideBuffs && ChatRules.about(Topic.BUFFS, text)
                || c.hideCoop && ChatRules.about(Topic.COOP, text)
                || c.hideTrophies && trophy(text)
                || c.hideCreatures && common(creatures.fromChat(text))
                || c.chatHide && ChatRules.find(c.chatHidden, text) != null;
    }

    /** Se a mensagem que está chegando agora é uma que o jogador escondeu. */
    static boolean hiding() { return hiding; }

    /** Uma mensagem que o jogador não quer ver: some só do desenho do chat. */
    public static boolean quiet(Component shown) {
        if (shown == gone) return true;
        Config c = PaivaPack.config();
        return c.safariChat && !c.safariQuiet.isEmpty() && SkyBlock.active() && SkyBlock.area().endsWith("Safari") && SafariChat.hides(CompactChat.bare(Texts.plain(shown)), c.safariQuiet);
    }

    /** As raras continuam aparecendo. */
    /** Bronze e prata saem o tempo todo; o ouro e o diamante continuam no chat. */
    private static boolean trophy(String text) {
        FishingText.Trophy t = FishingText.trophy(text);
        return t != null && FishingText.TIERS.indexOf(t.tier()) < 2;
    }

    private static boolean common(SeaCreatures.Creature creature) { return creature != null && !creature.rare(); }

    private static void heard(String text) {
        Config c = PaivaPack.config();
        Alias alert = c.chatAlert ? ChatRules.find(c.chatAlerts, text) : null;
        if (alert != null) Alerts.show(alert.command.isBlank() ? text.strip() : alert.command, Colors.WHITE);
        if (c.scamNotice && ChatRules.scam(text, Minecraft.getInstance().getUser().getName())) {
            Offer.say(t("Cuidado, isso parece golpe. Não abra links, não empreste itens e não pague adiantado.",
                    "Careful, this looks like a scam. Do not open links, lend items or pay first."), DANGER);
        }
        if (!c.spookHelp) return;
        String answer = ChatRules.math(text);
        if (answer != null) Offer.line(t("A resposta é ", "The answer is ") + answer + " ", t("[Responder]", "[Answer]"), "ac " + answer);
        if (ChatRules.speak(text)) Offer.line(t("Ele quer que você fale no chat. ", "It wants you to talk in chat. "), t("[Falar]", "[Talk]"), "ac I like SkyBlock");
    }

    /** Os nomes que o jogador deu às criaturas, no lugar dos do jogo. */
    public static Component named(Component message) {
        Config c = PaivaPack.config();
        if (!c.safariNames || !CritterNames.has(c.critterNames, Texts.plain(message))) return message;
        MutableComponent fresh = Component.empty();
        message.visit((style, text) -> {
            fresh.append(Component.literal(CritterNames.swap(c.critterNames, text)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return fresh;
    }

    /** Só muda o que aparece na tela: quem lê as mensagens recebe o texto original. */
    static Component swap(Component message) { return SkyBlock.active() ? named(words(message)) : words(message); }

    private static Component words(Component message) {
        Config c = PaivaPack.config();
        SeaCreatures.Creature caught = c.shortCatches ? creatures.fromChat(Texts.plain(message)) : null;
        if (caught != null) return Component.literal(caught.name()).withColor(Rarity.soft(caught.rarity()));
        if (!c.chatSwap || c.chatWords.isEmpty() || ChatRules.find(c.chatWords, Texts.plain(message)) == null) return message;
        MutableComponent fresh = Component.empty();
        message.visit((style, text) -> {
            fresh.append(Component.literal(ChatRules.swap(c.chatWords, text)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return fresh;
    }

    static Component stamp(Component message) {
        if (!PaivaPack.config().timestamps || ChatView.on() || Texts.plain(message).isBlank()) return message;
        return Component.empty().append(Component.literal(LocalTime.now().format(CLOCK) + "  ").withColor(0x8A8A8A)).append(message);
    }
}
