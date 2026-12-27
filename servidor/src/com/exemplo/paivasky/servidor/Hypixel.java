package com.exemplo.paivasky.servidor;

import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.zip.GZIPInputStream;

/** As perguntas ao Hypixel e à Mojang. A chave só existe aqui, e nunca entra em uma mensagem. */
final class Hypixel {
    interface Read<T> { T from(Reader in) throws IOException, Answer; }

    /** Os endereços da Mojang. Os serviços novos às vezes recusam servidores na nuvem; os outros dois respondem o mesmo. */
    record Mojang(String services, String api, String session) { }

    /** Sobra para quem já está com uma busca no meio. */
    private static final int SPARE = 3;
    private static final Duration PATIENCE = Duration.ofSeconds(20);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final String hypixel;
    private final Mojang mojang;
    private final String key;
    private final LongSupplier clock;
    /** Quem fez o pedido que está sendo atendido. */
    static final ScopedValue<String> WHO = ScopedValue.newInstance();
    /** Um perfil inteiro com rank, Garden e museu são cinco perguntas. */
    private static final int PER_PERSON = 20;
    /** O Mojang também tem limite, e ele vale para o servidor inteiro. */
    private static final int NAMES = 30;
    /** Cada resposta pode ter dezenas de megas; mais do que isto de uma vez não cabe na memória. */
    private static final int AT_ONCE = 6;
    private static final long WINDOW = 5 * 60_000;
    private final Semaphore room = new Semaphore(AT_ONCE);
    private final Limits people;
    private final Limits names;
    /** O limite da chave; o de verdade vem na primeira resposta. */
    private int limit = 60;
    private int left;
    private int flying;
    private long reset;
    /** Antes da primeira resposta o limite é só um palpite. */
    private boolean first = true;

    Hypixel(String hypixel, Mojang mojang, String key, LongSupplier clock) {
        this.hypixel = hypixel;
        this.mojang = mojang;
        this.key = key;
        this.clock = clock;
        people = new Limits(PER_PERSON, 60_000, clock);
        names = new Limits(NAMES, 60_000, clock);
    }

    /** @param path com a pergunta, como "/v2/player?uuid=..." */
    <T> T ask(String path, Read<T> read) throws Answer {
        if (key.isEmpty()) throw new Answer(Answer.CLOSED, "o servidor está sem chave");
        people.count(WHO.orElse(""));
        try {
            if (!room.tryAcquire(PATIENCE.toSeconds(), TimeUnit.SECONDS)) throw new Answer(Answer.BUSY, "muita gente ao mesmo tempo; espere um pouco");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Answer(Answer.BROKEN, "interrompido");
        }
        try {
            spend();
            try {
                return send(HttpRequest.newBuilder(URI.create(hypixel + path)).header("API-Key", key), read, true);
            } finally {
                synchronized (this) {
                    flying--;
                }
            }
        } finally {
            room.release();
        }
    }

    private synchronized void spend() throws Answer {
        long now = clock.getAsLong();
        if (now >= reset) { // janela nova: vale o limite conhecido até a resposta dizer o resto
            left = limit - flying;
            reset = now + WINDOW;
        }
        if (left <= SPARE) throw new Answer(Answer.BUSY, "o limite do Hypixel acabou; espere um pouco");
        left--;
        flying++;
    }

    <T> T byName(String name, Read<T> read) throws Answer {
        return mojang(read, mojang.services + "/minecraft/profile/lookup/name/" + name, mojang.api + "/users/profiles/minecraft/" + name);
    }

    <T> T byId(String id, Read<T> read) throws Answer {
        return mojang(read, mojang.services + "/minecraft/profile/lookup/" + id, mojang.session + "/session/minecraft/profile/" + id);
    }

    /** A pergunta que um servidor de Minecraft faz quando alguém entra: esta conta acabou de apresentar este código? */
    <T> T joined(String name, String code, Read<T> read) throws Answer {
        if (WHO.isBound()) names.count(WHO.get());
        return send(HttpRequest.newBuilder(URI.create(mojang.session + "/session/minecraft/hasJoined?username=" + name + "&serverId=" + code)), read, false);
    }

    /** Os nomes do co-op vêm sem dono: são poucos e só depois de uma pergunta que já foi contada. */
    private <T> T mojang(Read<T> read, String first, String second) throws Answer {
        if (WHO.isBound()) names.count(WHO.get());
        try {
            return send(HttpRequest.newBuilder(URI.create(first)), read, false);
        } catch (Answer refused) {
            if (refused.status == Answer.MISSING) throw refused;
            return send(HttpRequest.newBuilder(URI.create(second)), read, false);
        }
    }

    private <T> T send(HttpRequest.Builder ask, Read<T> read, boolean counted) throws Answer {
        HttpRequest request = ask.timeout(PATIENCE).header("User-Agent", "PaivaSky-perfis").header("Accept-Encoding", "gzip").build();
        try {
            HttpResponse<InputStream> answer = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = Web.limited(answer.body(), (int) PATIENCE.toSeconds())) {
                if (counted) remember(answer);
                int status = answer.statusCode();
                if (status == 204 || status == 404) throw new Answer(Answer.MISSING, "não encontrado");
                if (status != 200 && !counted) throw new Answer(Answer.BROKEN, "a Mojang respondeu " + status);
                if (status == 429) throw new Answer(Answer.BUSY, "o limite do Hypixel acabou; espere um pouco");
                boolean packed = answer.headers().firstValue("Content-Encoding").orElse("").equals("gzip");
                InputStream plain = packed ? new GZIPInputStream(body) : body;
                // Só esta frase é sobre a chave; outra recusa é com o endereço do servidor
                if (status == 403 && new String(plain.readNBytes(400), StandardCharsets.UTF_8).contains("Invalid API key")) throw new Answer(Answer.CLOSED, "a chave do servidor foi recusada");
                if (status != 200) throw new Answer(Answer.BROKEN, "o Hypixel respondeu " + status);
                return read.from(new InputStreamReader(plain, StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            throw new Answer(Answer.BROKEN, "a resposta não veio inteira: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Answer(Answer.BROKEN, "interrompido");
        }
    }

    private synchronized void remember(HttpResponse<?> answer) {
        answer.headers().firstValue("RateLimit-Limit").ifPresent(n -> limit = Math.max(SPARE + 1, Digits.whole(n)));
        // As outras que ainda não voltaram também gastam; o número só sobe de novo na próxima janela
        answer.headers().firstValue("RateLimit-Remaining").ifPresent(n -> left = first ? Digits.whole(n) - (flying - 1) : Math.min(left, Digits.whole(n) - (flying - 1)));
        answer.headers().firstValue("RateLimit-Reset").ifPresent(n -> reset = clock.getAsLong() + 1000L * Digits.whole(n));
        first = false;
        if (answer.statusCode() == 429) {
            left = 0;
            if (answer.headers().firstValue("RateLimit-Reset").isEmpty()) reset = clock.getAsLong() + 60_000;
        }
    }
}
