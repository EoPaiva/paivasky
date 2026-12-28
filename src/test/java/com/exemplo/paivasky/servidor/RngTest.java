package com.exemplo.paivasky.servidor;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.RngPost;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** O caminho de um drop até o canal, com uma Mojang e um Discord de mentira. */
class RngTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final String ONCE = "0123456789abcdef0123456789abcdef", SECRET = "segredo-do-canal";
    private final AtomicLong now = new AtomicLong(1_700_000_000_000L);
    private final AtomicInteger discord = new AtomicInteger(204);
    /** O que as contas apresentaram: "nick/código". */
    private final Set<String> shown = ConcurrentHashMap.newKeySet();
    private final List<String> posted = new CopyOnWriteArrayList<>();
    private HttpServer fake;
    private HttpServer ours;

    @BeforeEach void start() throws IOException {
        fake = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fake.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        fake.createContext("/session/minecraft/hasJoined", e -> {
            try (e) {
                String q = e.getRequestURI().getQuery(), name = q.replaceAll("username=(\\w+)&.*", "$1");
                if (!shown.contains(name.toLowerCase() + "/" + q.replaceAll(".*serverId=", ""))) {
                    e.sendResponseHeaders(204, -1);
                    return;
                }
                byte[] b = ("{\"id\":\"" + Invented.PLAYER + "\",\"name\":\"Paiva\"}").getBytes(StandardCharsets.UTF_8);
                e.sendResponseHeaders(200, b.length);
                e.getResponseBody().write(b);
            }
        });
        fake.createContext("/" + SECRET, e -> {
            try (e) {
                if (discord.get() == 204) posted.add(new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                e.sendResponseHeaders(discord.get(), -1);
            }
        });
        fake.start();
        ours = serve("http://127.0.0.1:" + fake.getAddress().getPort() + "/" + SECRET);
    }

    @AfterEach void stop() {
        fake.stop(0);
        ours.stop(0);
    }

    private HttpServer serve(String channel) throws IOException {
        String at = "http://127.0.0.1:" + fake.getAddress().getPort();
        var hypixel = new Hypixel(at, new Hypixel.Mojang(at, at, at), "", now::get);
        return new Main(new Profiles(hypixel, new Tables(Path.of("servidor/dados/tabelas.json")), now::get), new Rng(hypixel, channel, now::get), now::get, false)
                .start(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
    }

    private RngPost drop(int n) { return new RngPost("Warden Heart", "MYTHIC", false, 1, 54_000_000 + n, 312, "Crimson Isle", 3, now.get() - 86_400_000, 0, now.get(), "0.3.10-alpha Completa"); }

    private int send(HttpServer at, String nick, String json, boolean prove) throws Exception {
        if (prove) shown.add(nick.toLowerCase() + "/" + RngPost.seal(ONCE, json));
        var answer = HTTP.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + at.getAddress().getPort() + "/v1/rng")).header("User-Agent", "PaivaSkyPack/0.3.10")
                .POST(HttpRequest.BodyPublishers.ofString(nick + "\n" + ONCE + "\n" + json)).build(), HttpResponse.BodyHandlers.ofString());
        assertFalse(answer.body().contains(SECRET), "o endereço do canal apareceu");
        return answer.statusCode();
    }

    @Test void aProvenDropBecomesACard() throws Exception {
        assertEquals(200, send(ours, "paiva", drop(0).json(), true));
        JsonObject all = JsonParser.parseString(posted.getFirst()).getAsJsonObject(), card = all.getAsJsonArray("embeds").get(0).getAsJsonObject();
        assertEquals("Paiva", card.getAsJsonObject("author").get("name").getAsString(), "vale o nick da Mojang");
        assertEquals("## Warden Heart\n# +54m\n-# 54.000.000 coins\n\u200b", card.get("description").getAsString());
        String fields = card.get("fields").toString();
        for (String s : List.of("Mythic", "+312%", "Crimson Isle", "3, com este", ":R>")) assertTrue(fields.contains(s), s + " em " + fields);
        assertEquals(0, all.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
    }

    @Test void noOneSpeaksForAnotherAccount() throws Exception {
        assertEquals(403, send(ours, "Paiva", drop(0).json(), false));
        // A prova de um drop não vale para outro
        shown.add("paiva/" + RngPost.seal(ONCE, drop(1).json()));
        assertEquals(403, send(ours, "Paiva", drop(2).json(), false));
        assertTrue(posted.isEmpty());
    }

    @Test void theSameDropShowsOnce() throws Exception {
        String json = drop(0).json();
        assertEquals(200, send(ours, "Paiva", json, true));
        assertEquals(200, send(ours, "Paiva", json, true));
        assertEquals(1, posted.size());
    }

    @Test void aFailedPostCanTryAgain() throws Exception {
        String json = drop(0).json();
        discord.set(500);
        assertEquals(502, send(ours, "Paiva", json, true));
        discord.set(204);
        assertEquals(200, send(ours, "Paiva", json, true));
        assertEquals(1, posted.size());
    }

    @Test void oneAccountCannotFloodTheChannel() throws Exception {
        for (int i = 0; i < 15; i++) assertEquals(200, send(ours, "Paiva", drop(i).json(), true));
        assertEquals(429, send(ours, "Paiva", drop(15).json(), true));
        assertEquals(15, posted.size());
    }

    @Test void oldOrBrokenDropsAreRefused() throws Exception {
        String old = drop(0).json();
        now.addAndGet(16 * 60_000);
        assertEquals(400, send(ours, "Paiva", old, true));
        assertEquals(400, send(ours, "Paiva", "{}", true));
        assertEquals(400, send(ours, "Paiva", "x".repeat(5000), true));
        assertTrue(posted.isEmpty());
    }

    @Test void withoutAChannelItSaysSo() throws Exception {
        HttpServer off = serve("");
        try {
            assertEquals(503, send(off, "Paiva", drop(0).json(), true));
        } finally {
            off.stop(0);
        }
    }

    @Test void onlyDiscordCanBeTheChannel() {
        assertTrue(Rng.discord("https://discord.com/api/webhooks/123/abc_D-e"));
        for (String s : List.of("http://discord.com/api/webhooks/1/a", "https://discord.com.x.io/api/webhooks/1/a", "https://exemplo.com/api/webhooks/1/a", "https://discord.com/api/webhooks/1/a/../b")) assertFalse(Rng.discord(s), s);
    }

    @Test void aBookFromTheTableSaysTheRound() {
        String card = new com.google.gson.Gson().toJson(Rng.card(Invented.PLAYER, "Paiva",
                new RngPost("Prosecute VI", "", false, 1, 93_105_144, 0, "Experimentation Table (Metaphysical)", 1, 0, 3, now.get(), "0.3.11-alpha Completa")));
        for (String part : List.of("Prosecute VI", "# +93.1m", "Ultra-rare", "Saiu na 3ª", "Experimentation Table (Metaphysical)", "É o primeiro")) org.junit.jupiter.api.Assertions.assertTrue(card.contains(part), part + " em " + card);
        org.junit.jupiter.api.Assertions.assertFalse(card.contains("Tentativas") || card.contains("Magic Find"), card);
    }
}
