package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.AiTools;
import com.exemplo.paivapack.core.AiWire;
import com.exemplo.paivapack.core.AiWire.Site;
import com.exemplo.paivapack.core.AiWire.Trouble;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Web;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

/**
 * O assistente opcional. Só fala com o serviço que o jogador escolheu, só quando ele pergunta, e só mostra o que ele liberou.
 * A chave e a conversa vivem na memória e somem ao fechar o jogo ou trocar de conta.
 */
public final class Assistant {
    public enum Who { YOU, HELPER, DATA, NOTE }

    public record Line(Who who, String text) { }

    /** @param models nulo se deu errado */
    public record Check(List<String> models, Trouble trouble) { }

    private static final class Failure extends Exception {
        final Trouble why;

        Failure(Trouble why) {
            super(why.name(), null, false, false);
            this.why = why;
        }
    }

    /** Uma pergunta em andamento. */
    private static final class Turn {
        final JsonArray history;
        final AiWire.Site site;
        final String base, model, key, brief;
        final int most;
        volatile boolean stopped;
        volatile String text = "";
        volatile InputStream open;
        Future<?> job;

        Turn(JsonArray history, Config.Ai c, String key, String brief) {
            this.history = history;
            site = site();
            base = address();
            model = model();
            this.key = key;
            this.brief = brief;
            most = c.most;
        }
    }

    /** Uma pergunta com mais consultas que isto está andando em círculos. */
    private static final int ROUNDS = 8;
    /** Consultas em uma só volta. */
    private static final int CALLS = 8;
    /** A conversa inteira, em letras: daqui para cima fica cara e lenta. */
    public static final int LONG = 200_000;
    public static final int QUESTION = 1000;
    private static final int LINE = 2_000_000;

    private static final ExecutorService worker = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "PaivaSky-assistente");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, String> keys = new HashMap<>();
    private static final List<Line> lines = new ArrayList<>();
    private static JsonArray history = new JsonArray();
    /** Com quem é esta conversa: outro serviço ou modelo começa do zero. */
    private static String with = "";
    private static String brief = "";
    private static Turn turn;
    private static int size;
    private static long in;
    private static long out;
    private static UUID account;
    private static Future<?> checking;
    private static Check check;

    private Assistant() { }

    // ---- com quem

    private static Config.Ai ai() { return PaivaPack.config().ai; }

    public static Site site() { return Site.named(ai().site); }

    /** Nulo se falta o endereço ou ele não serve. */
    public static String address() { return site() == Site.CUSTOM ? AiWire.address(ai().address) : site().base; }

    /** Um endereço que o jogador escreveu só vale depois de confirmado. */
    public static boolean trusted() { return address() != null && (site() != Site.CUSTOM || address().equals(ai().trusted)); }

    public static String model() { return ai().models.getOrDefault(ai().site, site().model); }

    private static String place() { return site().name().toLowerCase(java.util.Locale.ROOT) + "/" + AiWire.origin(address()); }

    /** Outra conta no mesmo jogo não herda nada. */
    private static void account() {
        UUID now = Minecraft.getInstance().getUser().getProfileId();
        if (now.equals(account)) return;
        if (account != null) {
            keys.clear();
            clear();
        }
        account = now;
    }

    // ---- a chave

    public static boolean hasKey() { return !key().isEmpty(); }

    private static String key() {
        account();
        if (address() == null) return "";
        return keys.computeIfAbsent(place(), p -> {
            String kept = KeyVault.read(p);
            return kept != null && AiWire.key(kept) ? kept : "";
        });
    }

    /** @param remember guardar no cofre do Windows @return falso se não é uma chave ou o cofre recusou */
    public static boolean key(String text, boolean remember) {
        String clean = text.strip();
        if (address() == null || !AiWire.key(clean)) return false;
        account();
        clear();
        check = null;
        keys.put(place(), clean);
        return !remember || KeyVault.save(place(), clean);
    }

    /** Tira da memória e do cofre. */
    public static void forgetKey() {
        if (address() == null) return;
        clear();
        check = null;
        keys.put(place(), "");
        KeyVault.delete(place());
    }

    /** Dá para perguntar já. */
    public static boolean ready() { return PaivaPack.config().assistant && trusted() && AiWire.model(model()) && (hasKey() || site() == Site.CUSTOM); }

    // ---- testar

    public static boolean checking() { return checking != null && !checking.isDone(); }

    public static Check check() { return check; }

    public static void forgetCheck() { check = null; }

    /** Pergunta ao serviço quais modelos há. Não gasta nada. */
    public static void test() {
        if (checking() || !trusted()) return;
        Site site = site();
        String base = address(), key = key();
        check = null;
        checking = worker.submit(() -> {
            Check found;
            try {
                AiWire.Request proof = AiWire.proof(site, base, key);
                if (proof != null) whole(proof);
                List<String> all = AiWire.models(site, whole(AiWire.models(site, base, key)));
                found = all == null ? new Check(null, Trouble.BROKEN) : new Check(all, null);
            } catch (Failure e) {
                found = new Check(null, e.why);
            }
            Check done = found;
            Minecraft.getInstance().execute(() -> { if (site == site() && base.equals(address())) check = done; });
        });
    }

    private static String whole(AiWire.Request r) throws Failure {
        try {
            HttpResponse<InputStream> a = Web.direct(r.url(), r.headers(), null, 20);
            try (InputStream body = Web.limited(a.body(), 30)) {
                String text = new String(body.readNBytes(8_000_000), StandardCharsets.UTF_8);
                if (a.statusCode() != 200) throw new Failure(AiWire.trouble(a.statusCode(), text));
                return text;
            }
        } catch (HttpTimeoutException e) {
            throw new Failure(Trouble.TIME);
        } catch (IOException | IllegalArgumentException e) { // a mensagem pode repetir um cabeçalho: ela não vai a lugar nenhum
            throw new Failure(Trouble.NET);
        } catch (InterruptedException e) {
            throw new Failure(Trouble.NET);
        }
    }

    // ---- a conversa

    public static List<Line> lines() {
        account();
        return lines;
    }

    public static boolean busy() { return turn != null; }

    /** O que já chegou da resposta. */
    public static String coming() { return turn == null ? "" : turn.text; }

    public static long tokensIn() { return in; }

    public static long tokensOut() { return out; }

    public static boolean full() { return size > LONG; }

    /** A primeira pergunta desta conversa ainda não saiu: antes dela o jogador vê o que vai. */
    public static boolean fresh() { return history.isEmpty() || !with.equals(place() + " " + model()); }

    public static void clear() {
        stop();
        lines.clear();
        history = new JsonArray();
        with = "";
        in = out = size = 0;
    }

    public static void stop() {
        Turn t = turn;
        if (t == null) return;
        turn = null;
        t.stopped = true;
        t.job.cancel(true);
        InputStream open = t.open;
        if (open != null) worker.execute(() -> {
            try {
                open.close();
            } catch (IOException gone) {
                // já tinha acabado
            }
        });
        if (!t.text.isBlank()) lines.add(new Line(Who.HELPER, t.text));
        lines.add(new Line(Who.NOTE, t("Interrompida. Esta pergunta não entra na conversa.", "Stopped. This question is not kept in the conversation.")));
    }

    /** Os dados liberados, como seriam enviados agora. */
    public static String preview() {
        StringBuilder all = new StringBuilder();
        for (String tool : new String[] {AiTools.SHARDS, AiTools.SAFARI}) all.append(AssistantFacts.prepare(new AiWire.Call("", tool, new JsonObject()), ai()).get()).append('\n');
        return all.toString().replace("\",\"", "\", \"").replace("},{", "}, {").strip();
    }

    /** O que o modelo recebe junto com a pergunta. */
    public static String brief() { return AiTools.brief(t("pt", "en").equals("pt")); }

    /** @return falso se ainda não dá para perguntar */
    public static boolean ask(String question) {
        String text = question.strip();
        if (text.isEmpty() || busy() || !ready() || full()) return false;
        String who = place() + " " + model();
        if (!who.equals(with)) {
            clear();
            with = who;
            brief = brief();
        }
        JsonArray next = history.deepCopy();
        AiWire.ask(site().kind, next, text.length() > QUESTION ? text.substring(0, QUESTION) : text);
        lines.add(new Line(Who.YOU, text));
        Turn t = new Turn(next, ai(), key(), brief);
        turn = t;
        t.job = worker.submit(() -> run(t));
        return true;
    }

    private static void run(Turn t) {
        Trouble wrong = null;
        try {
            for (int round = 0; ; round++) {
                AiWire.Reader r = read(t);
                if (t.stopped) return;
                Minecraft.getInstance().execute(() -> {
                    if (turn != t) return;
                    in += r.in;
                    out += r.out;
                });
                if (r.end() == null) throw new Failure(Trouble.BROKEN);
                if (r.end() == AiWire.End.FAILED) throw new Failure(r.trouble());
                if (r.end() == AiWire.End.REFUSED) throw new Failure(Trouble.REFUSED);
                boolean asks = r.end() == AiWire.End.TOOLS;
                boolean cut = r.end() == AiWire.End.LENGTH;
                if (cut && !r.calls().isEmpty()) throw new Failure(Trouble.BROKEN); // uma consulta pela metade não se responde
                if (!r.keep(t.history) || !asks && r.said().isBlank()) throw new Failure(Trouble.EMPTY);
                if (!asks) {
                    done(t, r.said(), cut);
                    return;
                }
                if (round >= ROUNDS || r.calls().size() > CALLS) throw new Failure(Trouble.LOOP);
                AiWire.results(t.site.kind, t.history, answers(t, r));
            }
        } catch (Failure e) {
            wrong = e.why;
        } catch (InterruptedException e) {
            return;
        } catch (RuntimeException e) {
            wrong = Trouble.BROKEN;
        }
        Trouble why = wrong;
        Minecraft.getInstance().execute(() -> {
            if (turn != t) return;
            turn = null;
            if (!t.text.isBlank()) lines.add(new Line(Who.HELPER, t.text));
            lines.add(new Line(Who.NOTE, t(why.pt, why.en) + " " + t("As contas do mod continuam funcionando sem o assistente.", "The mod's own math keeps working without the assistant.")));
        });
    }

    private static void done(Turn t, String text, boolean cut) {
        Minecraft.getInstance().execute(() -> {
            if (turn != t) return;
            turn = null;
            history = t.history;
            size = history.toString().length();
            lines.add(new Line(Who.HELPER, text.strip()));
            if (cut) lines.add(new Line(Who.NOTE, t("A resposta bateu no limite de tamanho. Dá para aumentar nos ajustes.", "The answer hit the size limit. You can raise it in the settings.")));
        });
    }

    private static List<AiWire.Answer> answers(Turn t, AiWire.Reader r) throws InterruptedException {
        List<AiWire.Answer> all = new ArrayList<>();
        for (AiWire.Call c : r.calls()) {
            String wrong = AiTools.wrong(c);
            JsonObject result;
            if (wrong != null) result = AssistantFacts.failed(wrong);
            else try {
                var ready = new java.util.concurrent.CompletableFuture<Supplier<JsonObject>>();
                Minecraft.getInstance().execute(() -> {
                    if (turn != t) {
                        ready.cancel(false);
                        return;
                    }
                    try {
                        ready.complete(AssistantFacts.prepare(c, ai()));
                        lines.add(new Line(Who.DATA, AssistantFacts.shows(c.name(), ai())));
                        t.text = "";
                    } catch (RuntimeException e) {
                        ready.completeExceptionally(e);
                    }
                });
                result = ready.get().get();
            } catch (ExecutionException | RuntimeException e) {
                if (t.stopped) throw new InterruptedException();
                result = AssistantFacts.failed("the mod could not work this out");
            }
            all.add(new AiWire.Answer(c, result, result.has("error")));
        }
        return all;
    }

    private static AiWire.Reader read(Turn t) throws Failure, InterruptedException {
        AiWire.Request r = AiWire.chat(t.site, t.base, t.model, t.key, t.brief, t.history, AiTools.ALL, t.most);
        AiWire.Reader reader = new AiWire.Reader(t.site.kind);
        boolean began = false;
        try {
            HttpResponse<InputStream> a = Web.direct(r.url(), r.headers(), r.body(), 180);
            try (InputStream body = Web.limited(a.body(), 600)) {
                t.open = body;
                if (a.statusCode() != 200) throw new Failure(AiWire.trouble(a.statusCode(), new String(body.readNBytes(64_000), StandardCharsets.UTF_8)));
                began = true;
                Reader letters = new InputStreamReader(body, StandardCharsets.UTF_8);
                StringBuilder line = new StringBuilder();
                char[] piece = new char[4096];
                boolean more = true;
                for (int n; more && !t.stopped && (n = letters.read(piece)) >= 0; ) {
                    int before = reader.said().length();
                    for (int i = 0; i < n && more; i++) {
                        if (piece[i] == '\n') {
                            more = reader.line(line.toString());
                            line.setLength(0);
                        } else if (piece[i] != '\r') line.append(piece[i]);
                        if (line.length() > LINE) throw new Failure(Trouble.BROKEN);
                    }
                    if (reader.said().length() != before) t.text = reader.said();
                }
                if (more && !line.isEmpty()) reader.line(line.toString());
                reader.close();
                return reader;
            }
        } catch (HttpTimeoutException e) {
            throw new Failure(Trouble.TIME);
        } catch (IOException | IllegalArgumentException e) {
            if (t.stopped) throw new InterruptedException();
            throw new Failure(began ? Trouble.BROKEN : Trouble.NET);
        } finally {
            t.open = null;
        }
    }
}
