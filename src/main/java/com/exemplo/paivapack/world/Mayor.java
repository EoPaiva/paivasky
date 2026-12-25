package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Election;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.util.stream.Collectors;
import org.slf4j.LoggerFactory;

/** O prefeito de agora, buscado na API pública do Hypixel, que não pede chave. */
public final class Mayor {
    public interface Source { String get() throws IOException, InterruptedException; }

    /** Trocado pelos testes, que não usam a internet. */
    public static volatile Source source = () -> Web.text("https://api.hypixel.net/v2/resources/skyblock/election", "PaivaPack");

    private static final long CALM = 30 * 60_000;
    /** Com a tela aberta na votação, ou logo depois da troca. */
    private static final long CLOSE = 2 * 60_000;
    private static final String SEEN = "prefeito.ano";

    private static volatile Election known;
    private static volatile long asked;

    private Mayor() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> { if (c.mayorNews) tell(System.currentTimeMillis()); });
    }

    /** O prefeito que vale agora; nulo enquanto não se sabe. @param close se o jogador está olhando os votos */
    public static Election now(boolean close) {
        long now = System.currentTimeMillis();
        Election e = known;
        boolean valid = e != null && e.valid(now);
        if (now - asked > (close || !valid ? CLOSE : CALM)) fetch(now);
        return valid ? e : null;
    }

    static boolean has(String perk) {
        Election e = now(false);
        return e != null && e.has(perk, System.currentTimeMillis());
    }

    /** Para os testes: esquece o que sabia e pergunta de novo. */
    public static void forget() {
        known = null;
        asked = 0;
    }

    private static void fetch(long now) {
        asked = now;
        Thread.ofVirtual().name("PaivaPack prefeito").start(() -> {
            try {
                known = Election.parse(source.get());
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").debug("Não consegui buscar o prefeito: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** Uma linha no chat na primeira vez que o jogador entra com o prefeito novo. */
    private static void tell(long now) {
        Election e = now(false);
        if (e == null || Notes.book().get(SEEN) == e.year()) return;
        boolean first = Notes.book().get(SEEN) == 0;
        Notes.book().set(SEEN, e.year());
        if (first) return;
        String perks = e.mayor().perks().stream().map(Election.Perk::name).collect(Collectors.joining(", "));
        Offer.line(t("Novo prefeito: ", "New mayor: ") + e.mayor().name() + (perks.isEmpty() ? "" : " (" + perks + ")") + ". ", t("[Ver]", "[View]"), "prefeito");
    }
}
