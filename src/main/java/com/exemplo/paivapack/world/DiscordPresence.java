package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DiscordCard;
import com.exemplo.paivapack.core.DiscordWire;
import com.exemplo.paivapack.core.Layouts;
import com.exemplo.paivapack.core.Ready;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import org.slf4j.LoggerFactory;

/** O cartão do mod no perfil do Discord. O jogo só diz o que mostrar; quem fala com o Discord é outra thread. Nada aparece antes do aviso. */
public final class DiscordPresence {
    private static final String PREFIX = System.getProperty("paivapack.discord", "discord-ipc-");
    /** O Discord aceita cinco trocas a cada vinte segundos. */
    private static final long PACE = 5_000;
    private static final long AGAIN = 30_000;
    /** Depois do aviso, tempo de dizer não. */
    private static final long CALM = 20_000;
    private static final int FISHED = 60;
    private static final long since = System.currentTimeMillis();
    private static volatile DiscordCard wanted;
    private static volatile boolean shown;
    private static Thread worker;
    private static int ticks;
    private static int fishing;
    private static long noted;

    private DiscordPresence() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % 20 == 0) look(mc); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"comunidade", "community"}) dispatcher.register(ClientCommands.literal(name).executes(c -> {
                Minecraft mc = Minecraft.getInstance();
                mc.schedule(() -> ConfirmLinkScreen.confirmLinkNow(mc.gui.screen(), DiscordCard.INVITE)); // o chat ainda vai se fechar
                return 1;
            }));
            for (String name : new String[] {"cartaodiscord", "discordcard"}) dispatcher.register(ClientCommands.literal(name).executes(c -> say())
                    .then(ClientCommands.literal("sim").executes(c -> choose(true))).then(ClientCommands.literal("yes").executes(c -> choose(true)))
                    .then(ClientCommands.literal("nao").executes(c -> choose(false))).then(ClientCommands.literal("no").executes(c -> choose(false))));
        });
    }

    private static void look(Minecraft mc) {
        Config c = PaivaPack.config();
        fishing = mc.player != null && mc.player.fishing != null ? FISHED : Math.max(0, fishing - 1);
        if (c.discordCard && !c.discordNoted && SkyBlock.active()) {
            c.discordNoted = true;
            c.save();
            noted = System.currentTimeMillis();
            say();
        }
        boolean on = c.discordCard && c.discordNoted && System.currentTimeMillis() - noted > CALM;
        wanted = on ? DiscordCard.of(now(mc), c.discordPlace, c.discordButtons, Updates.mine(), since, System.currentTimeMillis()) : null;
        if (on) start();
    }

    private static DiscordCard.Now now(Minecraft mc) {
        if (mc.level == null) return DiscordCard.Now.MENU;
        if (!SkyBlock.active()) return new DiscordCard.Now(true, false, "", "", "", List.of());
        String area = SkyBlock.area();
        int quest = SkyBlock.board().indexOf("Slayer Quest");
        String boss = quest < 0 || quest + 1 >= SkyBlock.board().size() ? "" : SkyBlock.board().get(quest + 1).strip();
        String slayer = Ready.SLAYERS.stream().filter(boss::startsWith).findFirst().orElse("");
        String floor = SkyBlock.inDungeon() ? Dungeon.run().floor() : area.equals("Kuudra") ? Kuudra.floor() : "";
        return new DiscordCard.Now(true, true, area, floor == null ? "" : floor.replaceFirst("^K(?=\\d)", "T"), slayer, Layouts.doing(area, quest >= 0, false, fishing > 0));
    }

    /** O que o Discord mostraria agora, ou nulo. */
    public static DiscordCard card() { return wanted; }

    /** Se o Discord deste PC está com o cartão. */
    public static boolean shown() { return shown; }

    // ---- o aviso

    private static int say() {
        Config c = PaivaPack.config();
        DiscordCard look = DiscordCard.of(now(Minecraft.getInstance()), c.discordPlace, c.discordButtons, Updates.mine(), since, System.currentTimeMillis());
        Offer.say(c.discordCard ? t("O seu perfil do Discord mostra que você joga com o PaivaSky.", "Your Discord profile shows that you play with PaivaSky.")
                : t("O cartão do PaivaSky no seu Discord está desligado.", "The PaivaSky card on your Discord is off."), Colors.WHITE);
        String note = t("Agora ficaria assim:\n", "Right now it would say:\n") + DiscordCard.TITLE + "\n" + look.details() + "\n" + look.state()
                + t("\n\nVai só isso, a versão do mod e há quanto tempo você joga.\nNunca o nick, as coins nem o servidor.", "\n\nOnly this, the mod version and how long you have played.\nNever your name, coins or server.");
        Offer.add(Offer.noted(t("Passe o mouse para ver o que aparece. ", "Hover to see what it shows. "), Colors.DIM, net.minecraft.network.chat.Component.literal(note))
                .append(c.discordCard ? Offer.button(t("[Desligar]", "[Turn off]"), Colors.MOON, t("cartaodiscord nao", "discordcard no"), null) : Offer.button(t("[Ligar]", "[Turn on]"), Colors.READY, t("cartaodiscord sim", "discordcard yes"), note)));
        return 1;
    }

    private static int choose(boolean yes) {
        Config c = PaivaPack.config();
        c.discordCard = yes;
        c.discordNoted = true;
        noted = 0;
        c.save();
        Offer.say(yes ? t("Pronto. O cartão aparece no seu perfil do Discord em instantes.", "Done. The card shows up on your Discord profile in a moment.")
                : t("Certo, o cartão saiu do seu Discord. Para voltar: /cartaodiscord.", "All right, the card is gone from your Discord. To bring it back: /discordcard."), Colors.WHITE);
        return 1;
    }

    // ---- a outra thread

    private static synchronized void start() {
        if (worker != null) return;
        worker = new Thread(DiscordPresence::work, "PaivaSky-discord");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    /** Desligado, a thread acaba. */
    private static synchronized boolean over() {
        if (wanted != null) return false;
        worker = null;
        return true;
    }

    private static void work() {
        DiscordWire wire = null;
        DiscordCard sent = null;
        long last = 0, next = 0;
        boolean titled = true;
        long pid = ProcessHandle.current().pid();
        while (true) {
            try {
                DiscordCard want = wanted;
                if (wire == null) {
                    if (over()) return;
                    if (want != null && System.currentTimeMillis() >= next) {
                        next = System.currentTimeMillis() + AGAIN;
                        wire = DiscordWire.find(PREFIX);
                        if (wire != null) wire.hello(DiscordCard.APP, 5_000);
                    }
                }
                if (wire != null) {
                    wire.listen();
                    if (titled && (wire.refused() != null || Boolean.FALSE.equals(wire.titled()))) { // este Discord não troca o título
                        titled = false;
                        sent = null;
                        wire.retry();
                    }
                    if (wire.refused() != null) {
                        LoggerFactory.getLogger("PaivaPack").info("O Discord recusou o cartão: {}", wire.refused());
                        next = Long.MAX_VALUE; // o mesmo cartão seria recusado de novo: só na próxima vez que o jogo abrir
                        throw new IOException("recusado");
                    }
                    if (want == null) {
                        wire.show(null, titled, pid);
                        throw new IOException("desligado");
                    }
                    if (!want.equals(sent) && System.currentTimeMillis() - last >= PACE) {
                        wire.show(want, titled, pid);
                        sent = want;
                        last = System.currentTimeMillis();
                        shown = true;
                    }
                }
                Thread.sleep(1_000);
            } catch (IOException | RuntimeException e) {
                shown = false;
                sent = null;
                if (wire != null) {
                    try { wire.close(); } catch (IOException | RuntimeException ignored) { }
                    wire = null;
                }
                LoggerFactory.getLogger("PaivaPack").debug("O cartão do Discord saiu: {}", e.toString());
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}
