package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.GameTalk;
import com.exemplo.paivapack.core.Translation;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Leva uma frase ao tradutor e traz de volta, uma por vez e fora do desenho do jogo. */
public final class Translator {
    public interface Source { String get(String url) throws IOException, InterruptedException; }

    /** Nulo se não deu; {@code doubt} se a tradução parece ter perdido alguma coisa. */
    interface Then { void made(String text, boolean doubt); }

    /** Trocado pelos testes, que não usam a internet. */
    public static volatile Source source = url -> Web.text(url, "PaivaPack", 12);

    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final long REST = 30 * 60_000;
    private static final int KEPT = 200;
    private static final Map<String, String> known = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > KEPT; }
    };
    /** Com o chat correndo, o que não coube na fila fica sem tradução automática, em vez de chegar atrasado. */
    private static final ThreadPoolExecutor line = new ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(12), r -> {
        Thread t = new Thread(r, "PaivaPack tradutor");
        t.setDaemon(true);
        return t;
    });
    private static long restUntil;

    static {
        line.allowCoreThreadTimeOut(true);
    }

    private Translator() { }

    /** O que você escreveu, para o idioma dos outros. */
    static void outgoing(String text, Then then) {
        boolean english = !Words.english();
        ask(text, english ? "pt-br" : "en", english, false, then);
    }

    /** O que os outros escreveram, para o seu idioma. */
    static void incoming(String text, boolean quiet, Then then) {
        boolean english = Words.english();
        String from = Translation.language(text, english);
        if (from.equals(english ? "en" : "pt-br")) then.made(text, false);
        else ask(text, from, english, quiet, then);
    }

    /** A tradução de volta para o seu idioma, para você ler o que os outros vão entender. */
    static void check(String wrote, String made, Then then) {
        boolean english = Words.english();
        // Frase pronta foi escrita à mão, não precisa de conferência
        if (GameTalk.phrase(wrote, !english) != null) then.made(wrote, false);
        else ask(made, english ? "pt-br" : "en", english, true, then);
    }

    /**
     * Só na linha principal do jogo, e a resposta também chega nela.
     *
     * @param english se a tradução é para o inglês
     */
    private static void ask(String text, String from, boolean english, boolean quiet, Then then) {
        boolean known = !from.equals(Translation.ANY);
        String ready = known ? GameTalk.phrase(text, english) : null;
        if (ready != null) {
            then.made(ready, false);
            return;
        }
        String opened = known ? GameTalk.clear(text, !english) : text;
        String clear = Translation.fits(opened) ? opened : text;
        String url = Translation.url(clear, from, english ? "en" : "pt-br");
        String old = Translator.known.get(url);
        if (old != null) {
            then.made(old, known && GameTalk.doubt(clear, old, english));
            return;
        }
        if (!Translation.fits(clear)) {
            fail(t("Mensagem longa demais para traduzir", "Message too long to translate"), quiet, then);
            return;
        }
        if (System.currentTimeMillis() < restUntil) {
            finished(quiet, then);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        try {
            line.execute(() -> {
                try {
                    String read = Translation.read(source.get(url));
                    String made = read == null ? null : GameTalk.names(clear, read, english);
                    mc.execute(() -> {
                        if (made == null) {
                            fail(t("Não achei tradução para isso", "No translation found for that"), quiet, then);
                            return;
                        }
                        Translator.known.put(url, made);
                        then.made(made, known && GameTalk.doubt(clear, made, english));
                    });
                } catch (Translation.Finished e) {
                    mc.execute(() -> rest(quiet, then));
                } catch (Web.Refused e) {
                    if (e.status == 429) mc.execute(() -> rest(quiet, then));
                    else mc.execute(() -> silent(quiet, then));
                } catch (IOException | RuntimeException e) {
                    LOG.debug("O tradutor não respondeu: {}", e.toString());
                    mc.execute(() -> silent(quiet, then));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        } catch (RejectedExecutionException full) {
            silent(quiet, then);
        }
    }

    private static void rest(boolean quiet, Then then) {
        restUntil = System.currentTimeMillis() + REST;
        finished(quiet, then);
    }

    private static void finished(boolean quiet, Then then) { fail(t("As traduções grátis de hoje acabaram", "Today's free translations ran out"), quiet, then); }

    private static void silent(boolean quiet, Then then) { fail(t("O tradutor não respondeu", "The translator did not answer"), quiet, then); }

    private static void fail(String why, boolean quiet, Then then) {
        if (!quiet) Alerts.show(why, Colors.DANGER);
        then.made(null, false);
    }
}
