package com.exemplo.paivapack.core;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;

/** Busca uma página da internet. Sempre fora do desenho do jogo: quem chama já está em outra linha de trabalho. */
public final class Web {
    /** O site respondeu, mas não com o que foi pedido. */
    public static final class Refused extends IOException {
        public final int status;

        public Refused(int status) {
            super("resposta " + status);
            this.status = status;
        }
    }

    /** Quanto esperar por uma resposta inteira; dá para baixar a lista de itens em uma internet bem lenta. */
    private static final int WHOLE = 120;
    private static HttpClient http;

    private Web() { }

    private static synchronized HttpClient http() {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
        return http;
    }

    public static InputStream open(String url, String agent) throws IOException, InterruptedException { return open(url, agent, 30); }

    private static InputStream open(String url, String agent, int seconds) throws IOException, InterruptedException {
        HttpResponse<InputStream> answer = http().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(seconds))
                .header("User-Agent", agent).header("Accept-Encoding", "gzip").build(), HttpResponse.BodyHandlers.ofInputStream());
        if (answer.statusCode() != 200) {
            answer.body().close();
            throw new Refused(answer.statusCode());
        }
        InputStream body = limited(answer.body(), WHOLE);
        return answer.headers().firstValue("Content-Encoding").orElse("").equals("gzip") ? new GZIPInputStream(body) : body;
    }

    /** O tempo do pedido só vale até a resposta começar. Se a conexão morre no meio, isto a fecha, e quem está lendo recebe um erro. */
    public static InputStream limited(InputStream body, int seconds) {
        var timer = CompletableFuture.runAsync(() -> {
            try {
                body.close();
            } catch (IOException gone) {
                // já não havia o que ler
            }
        }, CompletableFuture.delayedExecutor(seconds, TimeUnit.SECONDS));
        return new FilterInputStream(body) {
            @Override
            public void close() throws IOException {
                timer.cancel(false);
                super.close();
            }
        };
    }

    /** Manda um texto. @param seconds quanto esperar pela resposta */
    public static void send(String url, String agent, String text, int seconds) throws IOException, InterruptedException {
        int status = http().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(seconds)).header("User-Agent", agent).header("Content-Type", "text/plain; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(text)).build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        if (status != 200) throw new Refused(status);
    }

    public static String text(String url, String agent) throws IOException, InterruptedException { return text(url, agent, 30); }

    /** @param seconds quanto esperar pela resposta */
    public static String text(String url, String agent, int seconds) throws IOException, InterruptedException {
        try (InputStream in = open(url, agent, seconds)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
