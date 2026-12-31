package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Releases;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.net.URI;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import org.slf4j.LoggerFactory;

/** Avisa quando saiu uma versão mais nova do mod. Só avisa: quem baixa e troca o arquivo é o jogador. */
public final class Updates {
    public interface Source { String get() throws IOException, InterruptedException; }

    private static final String LIST = "https://api.github.com/repos/EoPaiva/paivasky/releases?per_page=30";
    /** Trocado pelos testes, que não usam a internet. */
    public static volatile Source source = () -> Web.text(LIST, "PaivaPack", 15);

    private static final String MINE = FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    private static final long AGAIN = 6 * 60 * 60_000L;
    private static final long FAILED = 30 * 60_000L;
    /** Ao entrar, o servidor enche o chat: o aviso espera passar. */
    private static final int SETTLED = 100;

    private static volatile Releases.News news;
    private static volatile long next;
    private static volatile boolean asking;
    private static volatile long checked;
    private static String told = "";
    private static int inside;

    private Updates() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Updates::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"versao", "psversion"}) dispatcher.register(ClientCommands.literal(name).executes(c -> {
                Offer.say(t("Procurando uma versão nova...", "Looking for a new version..."), Colors.DIM);
                ask(true);
                return 1;
            }));
        });
    }

    /** A versão mais nova, ou nulo se é a dele, se ainda não se sabe ou se o aviso está desligado. */
    public static Releases.News news() { return PaivaPack.config().updateNotice ? news : null; }

    public static String mine() { return MINE; }

    /** Quando foi a última busca que deu certo; zero se nenhuma. */
    public static long checked() { return checked; }

    public static boolean asking() { return asking; }

    /** Procura agora, sem falar no chat. */
    public static void look() { ask(false); }

    private static void tick(Minecraft mc) {
        inside = mc.player == null ? 0 : inside + 1;
        if (!PaivaPack.config().updateNotice) return;
        if (System.currentTimeMillis() >= next) ask(false);
        Releases.News n = news;
        if (n == null || inside < SETTLED || n.version().equals(told)) return;
        tell(n);
    }

    /** @param aloud se o jogador pediu e espera uma resposta */
    private static void ask(boolean aloud) {
        if (asking && !aloud) return;
        asking = true;
        next = System.currentTimeMillis() + AGAIN;
        Thread.ofVirtual().name("PaivaPack versão").start(() -> {
            Releases.News found = null;
            boolean known = false;
            try {
                found = Releases.newer(source.get(), MINE, Edition.FULL);
                if (!aloud) news = found; // quem pediu recebe a resposta logo abaixo, uma vez só
                known = true;
                checked = System.currentTimeMillis();
            } catch (IOException | InterruptedException | RuntimeException e) {
                next = System.currentTimeMillis() + FAILED;
                LoggerFactory.getLogger("PaivaPack").info("Não deu para ver se há versão nova: {}", e.toString());
            } finally {
                asking = false;
            }
            if (!aloud) return;
            Releases.News n = found;
            boolean sure = known;
            Minecraft.getInstance().execute(() -> {
                if (sure) news = n;
                if (n != null) tell(n);
                else if (sure) Offer.say(t("Você está na versão mais nova: ", "You are on the latest version: ") + MINE + ".", Colors.READY);
                else Offer.say(t("Não deu para ver agora. Tente de novo mais tarde.", "Could not check right now. Try again later."), Colors.DANGER);
            });
        });
    }

    private static void tell(Releases.News n) {
        told = n.version();
        String late = n.behind() > 1 ? t(", " + n.behind() + " versões atrás", ", " + n.behind() + " versions behind") : "";
        StringBuilder more = new StringBuilder(t("Abre a página no navegador. Baixe ", "Opens the page in your browser. Download ")).append(n.file())
                .append(t("\ne troque o arquivo na pasta mods, com o jogo fechado.", "\nand swap the file in your mods folder, with the game closed."));
        if (!n.notes().isEmpty()) more.append(t("\n\nNovidades:", "\n\nWhat's new:"));
        n.notes().forEach(x -> more.append("\n- ").append(x));
        Style link = Style.EMPTY.withColor(Colors.MOON).withBold(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(n.page()))).withHoverEvent(new HoverEvent.ShowText(Component.literal(more.toString())));
        Offer.add(Offer.text(t("Saiu o PaivaSky ", "PaivaSky ") + n.version() + t(". ", " is out. "), Colors.WHITE)
                .append(Offer.text(t("Você usa o ", "You are on ") + MINE + late + ". ", Colors.DIM)).append(Component.literal(t("[Baixar]", "[Download]")).withStyle(link)));
    }

    /** Para os testes: esquece o que sabia e pergunta de novo. */
    public static void forget() {
        news = null;
        told = "";
        next = 0;
    }
}
