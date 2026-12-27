package com.exemplo.paivasky.servidor;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.PlayerAccount;
import com.exemplo.paivapack.core.PlayerBag;
import com.exemplo.paivapack.core.Tree;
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
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** O servidor inteiro, conversando com um Hypixel de mentira. Nada aqui sai do computador nem usa a chave de verdade. */
class ServerTest {
    private static final String KEY = "chave-inventada";
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private final List<String> asked = new CopyOnWriteArrayList<>();
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger status = new AtomicInteger(200);
    /** Endereços da Mojang que recusam o servidor. */
    private final java.util.Set<String> refusing = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private volatile String refusal = "{\"success\":false,\"cause\":\"Invalid API key\"}";
    private final Map<String, String> limits = new java.util.concurrent.ConcurrentHashMap<>();
    private HttpServer fake;
    private HttpServer ours;

    private record Got(int status, Tree json) { }

    @BeforeEach void start() throws IOException {
        fake = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fake.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        fake.createContext("/", e -> {
            try (e) {
                String path = e.getRequestURI().toString();
                asked.add(path);
                boolean mojang = path.startsWith("/minecraft/") || path.startsWith("/users/") || path.startsWith("/session/");
                String body = answer(path);
                int code = mojang ? refusing.stream().anyMatch(path::startsWith) ? 403 : body.isEmpty() ? 404 : 200 : !KEY.equals(e.getRequestHeaders().getFirst("API-Key")) ? 403 : status.get();
                if (mojang) assertNull(e.getRequestHeaders().getFirst("API-Key"), "a chave foi para outro lugar");
                else limits.forEach(e.getResponseHeaders()::set);
                if (code == 403) body = refusal;
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                e.sendResponseHeaders(code, bytes.length == 0 ? -1 : bytes.length);
                if (bytes.length > 0) e.getResponseBody().write(bytes);
            }
        });
        fake.start();
        ours = serve(KEY);
    }

    @AfterEach void stop() {
        fake.stop(0);
        ours.stop(0);
    }

    private HttpServer serve(String key) throws IOException { return serve(key, false); }

    private HttpServer serve(String key, boolean behind) throws IOException {
        String at = "http://127.0.0.1:" + fake.getAddress().getPort();
        var hypixel = new Hypixel(at, new Hypixel.Mojang(at, at, at), key, now::get);
        var profiles = new Profiles(hypixel, new Tables(Path.of("servidor/dados/tabelas.json")), now::get);
        return new Main(profiles, new Rng(hypixel, "", now::get), now::get, behind).start(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
    }

    private static String answer(String path) {
        if (path.endsWith("/minecraft/Paiva") || path.endsWith("/name/Paiva") || path.endsWith("/name/paiva") || path.endsWith("/lookup/" + Invented.PLAYER)) return "{\"id\":\"" + Invented.PLAYER + "\",\"name\":\"Paiva\"}";
        if (path.endsWith("/lookup/" + Invented.MATE)) return "{\"id\":\"" + Invented.MATE + "\",\"name\":\"Amigo\"}";
        if (path.startsWith("/minecraft/") || path.startsWith("/users/") || path.startsWith("/session/")) return "";
        if (path.startsWith("/v2/skyblock/profiles")) return Invented.profiles();
        if (path.startsWith("/v2/skyblock/garden")) return Invented.GARDEN;
        if (path.startsWith("/v2/skyblock/museum")) return "{\"members\":{\"" + Invented.PLAYER + "\":{\"value\":5000,\"items\":{\"HYPERION\":{}},\"special\":[{},{}]}}}";
        if (path.startsWith("/v2/guild")) return "{\"guild\":{\"name\":\"Guilda\",\"members\":[{\"uuid\":\"alguem\"}]}}";
        return Invented.GUEST;
    }

    private Got get(String path) throws Exception { return get(ours, path, "PaivaSkyPack/1.5.0"); }

    private static Got get(HttpServer at, String path, String agent) throws Exception {
        var answer = HTTP.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + at.getAddress().getPort() + path)).header("User-Agent", agent).build(),
                HttpResponse.BodyHandlers.ofInputStream());
        try (var in = answer.headers().firstValue("Content-Encoding").orElse("").equals("gzip") ? new GZIPInputStream(answer.body()) : answer.body()) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(text.contains(KEY), "a chave apareceu na resposta");
            return new Got(answer.statusCode(), Tree.parse(text));
        }
    }

    private static final String PROFILE = "/v1/profile/" + Invented.PLAYER + "/" + Invented.SAVE;

    @Test void theAccountIsWhatTheScreenReads() throws Exception {
        PlayerAccount a = PlayerAccount.parse(get("/v1/account/Paiva").json);
        assertEquals("Paiva", a.name());
        assertEquals(List.of("Mango", "Kiwi"), a.saves().stream().map(PlayerAccount.Save::name).toList());
        assertEquals("Kiwi", a.current().name());
        assertEquals("Ironman", a.saves().getFirst().kind());
        // Quem saiu do co-op não entra
        assertEquals(List.of("Amigo", "Paiva"), a.current().members());
    }

    @Test void oneSearchIsOneQuestionToHypixel() throws Exception {
        get("/v1/account/Paiva");
        get("/v1/account/paiva");
        assertEquals(200, get(PROFILE).status);
        assertEquals(200, get(PROFILE + "/bag/armor").status);
        assertEquals(1, asked.stream().filter(p -> p.startsWith("/v2/")).count(), asked.toString());
        now.addAndGet(5 * 60_000 + 1);
        get(PROFILE);
        assertEquals(2, asked.stream().filter(p -> p.startsWith("/v2/")).count(), "depois de cinco minutos busca de novo");
    }

    @Test void nothingOfTheOthersPassesOn() throws Exception {
        String all = get(PROFILE).json.json().toString() + get("/v1/rank/" + Invented.PLAYER).json.json() + get("/v1/account/Paiva").json.json();
        for (String secret : new String[] {"segredo", "Outra Pessoa", "privado", "alguem", Invented.MATE}) assertFalse(all.contains(secret), secret);
    }

    @Test void bagsOpenOneByOne() throws Exception {
        PlayerBag armor = PlayerBag.parse(get(PROFILE + "/bag/armor").json);
        assertEquals(4, armor.things().size() + 2, "dois lugares vazios");
        assertEquals("NECRON_BOOTS", armor.things().get(0).id());
        assertNull(armor.things().get(1));
        PlayerBag sets = PlayerBag.parse(get(PROFILE + "/bag/equipment_sets").json);
        assertEquals("LAVA_SHELL_NECKLACE", sets.things().get(36 + 9).id(), "o décimo conjunto abre a segunda página, e a segunda peça fica na segunda linha");
        assertEquals(404, get(PROFILE + "/bag/nada").status);
    }

    @Test void theRestComesOnlyWhenAsked() throws Exception {
        Tree rank = get("/v1/rank/" + Invented.PLAYER).json;
        assertEquals("MVP_PLUS", rank.text("newPackageRank"));
        assertEquals("Guilda", rank.text("guildMember.guild.name"));
        assertEquals(777, rank.whole("secrets"));
        Tree garden = get(PROFILE + "/garden").json;
        assertEquals(12, garden.whole("completedVisitors"));
        assertEquals(2, garden.whole("cropUpgrades.wheat"));
        assertTrue(garden.whole("cropMilestoneLevels.wheat") > 0);
        Tree museum = get(PROFILE + "/museum").json;
        assertEquals(5000, museum.whole("value"));
        assertEquals(5, museum.whole("done"), "a Hyperion vale pelas lâminas anteriores, e os especiais ficam fora do total");
        Tree combat = museum.list("wings").stream().filter(w -> w.text("name").equals("combat") || w.text("name").equals("dungeoneering")).filter(w -> w.whole("done") > 0).findFirst().orElseThrow();
        assertFalse(combat.at("missing.HYPERION").exists());
    }

    @Test void onlyTheModAndOnlyGoodAddresses() throws Exception {
        assertEquals(403, get(ours, "/v1/account/Paiva", "Mozilla/5.0").status);
        assertEquals(404, get("/v1/account/Ninguem").status);
        for (String wrong : new String[] {"/v1/account/a%20b", "/v1/account/nome_grande_demais_para_um_jogador", "/v2/player", "/v1/profile/x/y", PROFILE + "/bag/../x", "/v1/rank/zz"}) {
            assertEquals(404, get(wrong).status, wrong);
        }
        assertEquals(404, get("/v1/profile/" + Invented.PLAYER + "/aaaaaaaa-0000-0000-0000-000000000009").status, "perfil de outra pessoa");
    }

    @Test void stopsBeforeHypixelComplains() throws Exception {
        limits.put("RateLimit-Remaining", "3");
        limits.put("RateLimit-Reset", "60");
        assertEquals(200, get("/v1/account/Paiva").status);
        assertEquals(429, get("/v1/rank/" + Invented.PLAYER).status);
        now.addAndGet(61_000);
        limits.put("RateLimit-Remaining", "200");
        assertEquals(200, get("/v1/rank/" + Invented.PLAYER).status);
    }

    @Test void saysWhatWentWrong() throws Exception {
        status.set(429);
        assertEquals(429, get("/v1/account/Paiva").status);
        now.addAndGet(120_000);
        status.set(500);
        assertEquals(502, get("/v1/account/Paiva").status);
        status.set(200);
        assertEquals(200, get("/v1/account/Paiva").status, "um erro não fica guardado");
        for (String key : new String[] {"", "vencida"}) {
            HttpServer closed = serve(key);
            assertEquals(503, get(closed, "/v1/account/Paiva", "PaivaSkyPack/1.5.0").status);
            closed.stop(0);
        }
    }

    @Test void onePersonCannotUseItAll() throws Exception {
        int last = 0;
        for (int i = 0; i < 121; i++) last = get("/v1/rank/zz").status;
        assertEquals(429, last);
        now.addAndGet(60_000);
        assertEquals(404, get("/v1/rank/zz").status);
    }

    @Test void theKeyIsSharedFairly() throws Exception {
        limits.put("RateLimit-Limit", "300");
        limits.put("RateLimit-Remaining", "290");
        limits.put("RateLimit-Reset", "60");
        String at = "http://127.0.0.1:" + fake.getAddress().getPort();
        Hypixel h = new Hypixel(at, new Hypixel.Mojang(at, at, at), KEY, now::get);
        assertEquals(20, answered(h, "um", 30), "uma pessoa só não esgota a chave");
        assertEquals(20, answered(h, "outra", 30));
    }

    @Test void anUnknownLimitIsTreatedAsSmall() throws Exception {
        String at = "http://127.0.0.1:" + fake.getAddress().getPort();
        Hypixel h = new Hypixel(at, new Hypixel.Mojang(at, at, at), KEY, now::get);
        int all = 0;
        for (int i = 0; i < 5; i++) all += answered(h, "pessoa" + i, 20);
        assertEquals(57, all, "sem cabeçalhos vale o palpite de 60, com 3 de sobra");
        now.addAndGet(5 * 60_000);
        assertEquals(20, answered(h, "pessoa", 20), "na janela seguinte volta a contar");
    }

    @Test void onVercelEachPersonHasTheirOwnLimit() throws Exception {
        for (boolean behind : new boolean[] {true, false}) {
            HttpServer server = serve(KEY, behind);
            try {
                for (int i = 0; i < 120; i++) assertEquals(404, from(server, "203.0.113.7"));
                assertEquals(429, from(server, "203.0.113.7"));
                // Fora da Vercel qualquer um poderia inventar o endereço, então ele não vale
                assertEquals(behind ? 404 : 429, from(server, "198.51.100.9"));
            } finally {
                server.stop(0);
            }
        }
    }

    private static int from(HttpServer server, String address) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/nada")).header("User-Agent", "PaivaSkyPack/1.5.0")
                .header("X-Forwarded-For", address).build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test void worksWhenMojangRefusesTheServer() throws Exception {
        refusing.add("/minecraft/");
        assertEquals("Paiva", PlayerAccount.parse(get("/v1/account/Paiva").json).name(), "o segundo endereço responde");
        refusing.addAll(List.of("/users/", "/session/"));
        HttpServer fresh = serve(KEY);
        try {
            assertEquals(502, get(fresh, "/v1/account/Paiva", "PaivaSkyPack/1.5.0").status, "não é a chave");
            PlayerAccount a = PlayerAccount.parse(get(fresh, "/v1/account/" + Invented.PLAYER, "PaivaSkyPack/1.5.0").json);
            assertEquals("", a.name());
            assertFalse(a.saves().isEmpty());
            assertEquals(200, get(fresh, PROFILE, "PaivaSkyPack/1.5.0").status);
        } finally {
            fresh.stop(0);
        }
    }

    @Test void mojangOutageDoesNotOpenTheKey() throws Exception {
        refusing.addAll(List.of("/minecraft/", "/users/", "/session/"));
        for (int i = 0; i < 5; i++) assertEquals(404, get("/v1/rank/" + "0".repeat(32)).status);
        assertEquals(1, asked.stream().filter(p -> p.startsWith("/v2/")).count(), "só a pergunta que diz se o jogador existe");
        assertEquals("", PlayerAccount.parse(get("/v1/account/" + Invented.PLAYER).json).name());
        refusing.clear();
        now.addAndGet(6 * 60_000);
        assertEquals("Paiva", PlayerAccount.parse(get("/v1/account/" + Invented.PLAYER).json).name(), "o nome volta quando a Mojang volta");
    }

    @Test void aBlockIsNotABadKey() throws Exception {
        status.set(403);
        assertEquals(503, get("/v1/account/Paiva").status);
        refusal = "<html>Forbidden</html>";
        assertEquals(502, get("/v1/account/Paiva").status);
    }

    @Test void inventedNamesDoNotTireMojang() throws Exception {
        String at = "http://127.0.0.1:" + fake.getAddress().getPort();
        Hypixel h = new Hypixel(at, new Hypixel.Mojang(at, at, at), KEY, now::get);
        Hypixel.Read<String> nothing = in -> "";
        for (int i = 0; i < 30; i++) ScopedValue.where(Hypixel.WHO, "um").call(() -> h.byName("Paiva", nothing));
        assertEquals(429, assertThrows(Answer.class, () -> ScopedValue.where(Hypixel.WHO, "um").call(() -> h.byName("Paiva", nothing))).status);
        ScopedValue.where(Hypixel.WHO, "outra").call(() -> h.byName("Paiva", nothing));
        h.byName("Paiva", nothing);
    }

    @Test void aDeadConnectionIsClosed() {
        var quiet = new java.io.InputStream() {
            private final java.util.concurrent.CountDownLatch closed = new java.util.concurrent.CountDownLatch(1);

            @Override
            public int read() throws java.io.IOException {
                try {
                    closed.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                throw new java.io.IOException("fechada");
            }

            @Override
            public void close() { closed.countDown(); }
        };
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> assertThrows(java.io.IOException.class, () -> com.exemplo.paivapack.core.Web.limited(quiet, 1).read()));
    }

    private static int answered(Hypixel h, String who, int times) {
        int ok = 0;
        for (int i = 0; i < times; i++) {
            try {
                ScopedValue.where(Hypixel.WHO, who).call(() -> h.ask("/v2/player?uuid=x", in -> ""));
                ok++;
            } catch (Answer busy) {
                assertEquals(429, busy.status);
            }
        }
        return ok;
    }

    @Test void inventedCodesDoNotSpendTheKey() throws Exception {
        for (int i = 0; i < 5; i++) assertEquals(404, get("/v1/rank/" + "0".repeat(32)).status);
        assertEquals(List.of("/minecraft/profile/lookup/" + "0".repeat(32)), asked, "uma pergunta só, e nenhuma ao Hypixel");
    }

    @Test void manyAddressesOfOneHouseAreOne() throws Answer {
        assertEquals(Limits.house("2001:db8:1:2::1"), Limits.house("2001:db8:1:2:ffff:1:2:3"));
        assertEquals(Limits.house("2001:db8:1:2::1"), Limits.house("2001:db8:1:ff::1"));
        assertNotEquals(Limits.house("2001:db8:1::1"), Limits.house("2001:db8:2::1"));
        assertEquals("10.0.0.1", Limits.house("10.0.0.1"));
        Limits l = new Limits(2, 1000, now::get, 2);
        for (String who : new String[] {"a", "a", "b", "c", "d"}) l.count(who);
        assertEquals(429, assertThrows(Answer.class, () -> l.count("a")).status, "a lista cheia não pode zerar quem já contou");
        assertEquals(429, assertThrows(Answer.class, () -> l.count("e")).status, "os que não couberam dividem um limite");
    }
}
