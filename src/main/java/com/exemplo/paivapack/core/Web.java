package com.exemplo.paivapack.core;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.zip.GZIPInputStream;

/** Busca uma página da internet. Sempre fora do desenho do jogo: quem chama já está em outra linha de trabalho. */
public final class Web {
    /** O site respondeu, mas não com o que foi pedido. */
    public static final class Refused extends IOException {
        public final int status;

        Refused(int status) {
            super("resposta " + status);
            this.status = status;
        }
    }

    private static HttpClient http;

    private Web() { }

    private static synchronized HttpClient http() {
        if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
        return http;
    }

    public static InputStream open(String url, String agent) throws IOException, InterruptedException {
        HttpResponse<InputStream> answer = http().send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
                .header("User-Agent", agent).header("Accept-Encoding", "gzip").build(), HttpResponse.BodyHandlers.ofInputStream());
        if (answer.statusCode() != 200) {
            answer.body().close();
            throw new Refused(answer.statusCode());
        }
        return answer.headers().firstValue("Content-Encoding").orElse("").equals("gzip") ? new GZIPInputStream(answer.body()) : answer.body();
    }

    public static String text(String url, String agent) throws IOException, InterruptedException {
        try (InputStream in = open(url, agent)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
