package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DropLog;
import com.exemplo.paivapack.core.DropText;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.RngPost;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import com.mojang.authlib.exceptions.AuthenticationException;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import org.slf4j.LoggerFactory;

/** Manda os drops raros do jogador para o canal RNG do nosso Discord. Nada sai antes de ele ver o aviso, com o botão de parar. */
public final class RngFeed {
    /** A pesca conta as tentativas em outra parte, logo depois do drop. */
    private static final int WAIT = 20;
    private static final long AGAIN = 20_000;
    private static final SecureRandom random = new SecureRandom();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "PaivaSky-rng");
        thread.setDaemon(true);
        return thread;
    });
    private static RngPost next;
    private static int left;

    private RngFeed() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Config c = PaivaPack.config();
            if (!c.rngPost && !c.rngAsked) { // desligou no menu: também é uma resposta
                c.rngAsked = true;
                c.save();
            }
            if (next != null && --left <= 0) flush();
        });
        SkyBlock.onRead(() -> { if (SkyBlock.active()) note(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"canalrng", "rngchannel"}) dispatcher.register(ClientCommands.literal(name).executes(c -> ask())
                    .then(ClientCommands.literal("sim").executes(c -> choose(true))).then(ClientCommands.literal("yes").executes(c -> choose(true)))
                    .then(ClientCommands.literal("nao").executes(c -> choose(false))).then(ClientCommands.literal("no").executes(c -> choose(false))));
        });
    }

    /** Um drop dos mais raros, ou de muito valor. @param where onde foi, ou "" para o lugar de agora @param tries em qual tentativa, ou 0 */
    static void drop(DropText loot, double worth, long now, String where, int tries) {
        Config c = PaivaPack.config();
        if (!PlayerSource.linked() || !c.rngPost) return;
        if (next != null) flush();
        DropLog.Drop before = null;
        int had = 0;
        if (c.dropLog) for (DropLog.Drop d : Drops.log().drops()) {
            if (!d.name.equals(loot.name()) || !d.tier.equals(loot.tier())) continue;
            had += d.count;
            if (d.when < now) before = d; // do mais antigo ao mais novo, e o último é este
        }
        String floor = SkyBlock.inDungeon() ? Dungeon.run().floor() : null;
        String place = !where.isEmpty() ? where : SkyBlock.area() + (floor == null || floor.isEmpty() ? "" : " (" + floor + ")");
        next = new RngPost(loot.name(), loot.pet() ? loot.tier() : tier(loot.name()), loot.pet(), loot.count(), Math.max(0, Math.round(worth)), loot.find(), place, had, before == null ? 0 : before.when, tries, now,
                PlayerSource.version() + (Edition.FULL ? " Completa" : " Básica"));
        left = WAIT;
        if (!next.good()) {
            LoggerFactory.getLogger("PaivaPack").info("Este drop não cabe no canal RNG: {}", next.name());
            next = null;
        }
    }

    /** Depois de quantas tentativas o último veio. */
    static void tries(String name, long seen) { if (next != null && next.name().equals(name) && seen > 0) next = next.withTries((int) Math.min(seen, 10_000_000)); }

    private static String tier(String name) {
        String id = ItemDrawer.id(name);
        Catalog all = ItemDrawer.catalog();
        Catalog.Entry e = id == null || all == null ? null : all.get(id);
        return e == null ? "" : e.tier().replace('_', ' ');
    }

    private static void flush() {
        RngPost post = next;
        next = null;
        if (!PaivaPack.config().rngPost) return;
        if (!note()) send(post); // se só viu o aviso agora, este fica de fora: dá tempo de dizer não
    }

    /** Uma vez só, antes de qualquer envio. @return se apareceu agora */
    private static boolean note() {
        Config c = PaivaPack.config();
        if (c.rngNoted || !c.rngPost || !PlayerSource.linked()) return false;
        c.rngNoted = true;
        c.save();
        ask();
        return true;
    }

    private static int ask() {
        boolean on = PaivaPack.config().rngPost;
        Offer.say(on ? t("Seus drops raros aparecem, com o seu nick, no canal RNG do nosso Discord, que é público.", "Your rare drops show up, with your name, on the public RNG channel of our Discord.")
                : t("Seus drops raros não vão para o canal RNG.", "Your rare drops do not go to the RNG channel."), Colors.WHITE);
        String note = t("Vai: seu nick, o item, o valor, o Magic Find, o lugar e quantos você já teve.\nO canal é público. Mude quando quiser com /canalrng.",
                "Sent: your name, the item, its value, Magic Find, place and how many you have had.\nThe channel is public. Change it any time with /rngchannel.");
        if (!on) Offer.add(Offer.noted(t("Mostrar seus drops raros no Discord do PaivaSky, com o seu nick? ", "Show your rare drops on the PaivaSky Discord, with your name? "), Colors.DIM, net.minecraft.network.chat.Component.literal(note))
                .append(Offer.button(t("[Sim, sempre]", "[Yes, always]"), Colors.READY, t("canalrng sim", "rngchannel yes"), note)).append(" ")
                .append(Offer.button(t("[Não]", "[No]"), Colors.MOON, t("canalrng nao", "rngchannel no"), null)));
        else Offer.add(Offer.button(t("[Parar de mandar]", "[Stop sending]"), Colors.MOON, t("canalrng nao", "rngchannel no"), null));
        return 1;
    }

    private static int choose(boolean yes) {
        Config c = PaivaPack.config();
        c.rngPost = yes;
        c.rngAsked = true;
        c.save();
        Offer.say(yes ? t("Pronto. Seus drops raros aparecem no canal RNG do Discord. Para parar: /canalrng.", "Done. Your rare drops show up on the Discord RNG channel. To stop: /rngchannel.")
                : t("Certo, nada é enviado. Se mudar de ideia: /canalrng.", "All right, nothing is sent. If you change your mind: /rngchannel."), Colors.WHITE);
        return 1;
    }

    private static void send(RngPost post) {
        User user = Minecraft.getInstance().getUser();
        worker.execute(() -> {
            try {
                try {
                    post(post, user);
                } catch (IOException e) {
                    if (e instanceof Web.Refused r && r.status != 429 && r.status < 500) throw e; // recusado: insistir não muda nada
                    Thread.sleep(AGAIN);
                    post(post, user);
                }
                Minecraft.getInstance().execute(() -> Offer.say(t("No canal RNG do Discord: ", "On the Discord RNG channel: ") + post.name(), Colors.DIM));
            } catch (IOException | AuthenticationException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").info("O drop não foi para o canal RNG: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void post(RngPost post, User user) throws IOException, InterruptedException, AuthenticationException {
        String json = post.json(), at = PlayerSource.server();
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        String once = HexFormat.of().formatHex(bytes);
        Web.text(at + "/saude", PlayerSource.agent(), 90); // ele dorme sem uso, e a prova da conta vale por pouco tempo
        // Só a Mojang recebe a sessão, do mesmo jeito que ao entrar em um servidor. O nosso recebe o nick e pergunta a ela
        if (at.startsWith("https://")) Minecraft.getInstance().services().sessionService().joinServer(user.getProfileId(), user.getAccessToken(), RngPost.seal(once, json));
        Web.send(at + "/v1/rng", PlayerSource.agent(), user.getName() + "\n" + once + "\n" + json, 30);
    }

    /** Para as provas. */
    public static void forget() { next = null; }
}
