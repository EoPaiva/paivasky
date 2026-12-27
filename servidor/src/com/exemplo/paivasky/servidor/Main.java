package com.exemplo.paivasky.servidor;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.function.LongSupplier;

/**
 * O servidor de perfis do PaivaSky. Ele guarda a chave da API do Hypixel, busca um jogador quando alguém pede e devolve só o que a tela mostra.
 * Nada vai para o disco. Não é afiliado ao Hypixel.
 */
public final class Main {
    private static final long MINUTE = 60_000;
    /** Abrir um perfil inteiro, com todos os inventários, são uns trinta pedidos. */
    private static final int PER_MINUTE = 120;
    /** Um drop inteiro, com o nick. */
    private static final int MOST = 4096;
    private static final String ABOUT = "PaivaSky: perfis do SkyBlock para o mod. Not affiliated with or endorsed by Hypixel. https://github.com/EoPaiva/paivasky\n";

    private final Profiles profiles;
    private final Rng rng;
    private final Limits limits;
    /** Na Vercel, é ela quem escreve o endereço de verdade de cada pedido. Fora dela, o cabeçalho poderia ser inventado. */
    private final boolean behind;

    Main(Profiles profiles, Rng rng, LongSupplier clock, boolean behind) {
        this.profiles = profiles;
        this.rng = rng;
        this.behind = behind;
        limits = new Limits(PER_MINUTE, MINUTE, clock);
    }

    public static void main(String[] args) throws IOException {
        String key = key();
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Path tables = Path.of(args.length > 0 ? args[0] : "servidor/dados/tabelas.json");
        LongSupplier clock = System::currentTimeMillis;
        var hypixel = new Hypixel("https://api.hypixel.net", new Hypixel.Mojang("https://api.minecraftservices.com", "https://api.mojang.com", "https://sessionserver.mojang.com"), key, clock);
        String channel = System.getenv().getOrDefault("DISCORD_RNG", "").strip();
        if (!channel.isEmpty() && !Rng.discord(channel)) {
            System.out.println("DISCORD_RNG não é um webhook do Discord; o canal RNG fica desligado");
            channel = "";
        }
        var rng = new Rng(hypixel, channel, clock);
        boolean vercel = System.getenv("VERCEL") != null;
        // No PC de quem desenvolve, só o próprio PC entra
        HttpServer server = new Main(new Profiles(hypixel, new Tables(tables), clock), rng, clock, vercel)
                .start(vercel ? new InetSocketAddress(port) : new InetSocketAddress("127.0.0.1", port));
        System.out.println("Servidor de perfis na porta " + server.getAddress().getPort() + (key.isEmpty() ? ", SEM CHAVE" : ", com a chave de marca " + mark(key)) + (rng.open() ? ", com o canal RNG" : ", sem o canal RNG"));
    }

    /** Oito letras que mudam se a chave mudar e não deixam descobri-la: servem para saber qual chave está no ar. */
    private static String mark(String key) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8))).substring(0, 8);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Da variável HYPIXEL_KEY ou, no PC de quem desenvolve, de um arquivo fora do projeto. */
    private static String key() throws IOException {
        String given = System.getenv("HYPIXEL_KEY");
        Path file = Path.of(System.getProperty("user.home"), ".paivasky", "chave.txt");
        if (given == null && Files.exists(file)) given = Files.readString(file);
        return given == null ? "" : given.replace("\uFEFF", "").strip();
    }

    HttpServer start(InetSocketAddress at) throws IOException {
        HttpServer server = HttpServer.create(at, 0);
        server.createContext("/", this::answer);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server;
    }

    private void answer(HttpExchange e) throws IOException {
        try (e) {
            String path = e.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/saude")) {
                send(e, 200, "text/plain; charset=utf-8", ABOUT.getBytes(StandardCharsets.UTF_8), false);
                return;
            }
            try {
                boolean drop = path.equals("/v1/rng") && e.getRequestMethod().equals("POST");
                if (!drop && !e.getRequestMethod().equals("GET")) throw new Answer(405, "só leitura");
                if (!String.valueOf(e.getRequestHeaders().getFirst("User-Agent")).startsWith("PaivaSkyPack/")) throw new Answer(403, "este servidor é só do mod PaivaSky");
                limits.count(who(e));
                if (drop) {
                    byte[] body = e.getRequestBody().readNBytes(MOST + 1);
                    if (body.length > MOST) throw new Answer(400, "isto não é um drop");
                    ScopedValue.where(Hypixel.WHO, who(e)).call(() -> {
                        rng.take(new String(body, StandardCharsets.UTF_8));
                        return null;
                    });
                    send(e, 200, "application/json; charset=utf-8", "{}".getBytes(StandardCharsets.UTF_8), false);
                    return;
                }
                send(e, 200, "application/json; charset=utf-8", ScopedValue.where(Hypixel.WHO, who(e)).call(() -> find(List.of(path.substring(1).split("/")))), true);
            } catch (Answer a) {
                if (a.status == Answer.BROKEN || a.status == Answer.CLOSED) System.out.println("Pedido sem resposta: " + a.getMessage());
                send(e, a.status, "application/json; charset=utf-8", new Gson().toJson(Map.of("message", a.getMessage())).getBytes(StandardCharsets.UTF_8), false);
            }
        } catch (RuntimeException broken) {
            System.out.println("Erro: " + broken);
        }
    }

    private byte[] find(List<String> path) throws Answer {
        if (path.size() == 3 && path.get(0).equals("v1") && path.get(1).equals("account") && path.get(2).matches("\\w{1,16}|[0-9a-f]{32}")) return profiles.account(path.get(2));
        if (path.size() < 3 || !path.get(0).equals("v1") || !path.get(2).matches("[0-9a-f]{32}")) throw new Answer(Answer.MISSING, "endereço desconhecido");
        String player = path.get(2);
        if (path.size() == 3 && path.get(1).equals("rank")) return profiles.rank(player);
        if (path.size() < 4 || !path.get(1).equals("profile") || !path.get(3).matches("[0-9a-f-]{32,36}")) throw new Answer(Answer.MISSING, "endereço desconhecido");
        String save = path.get(3);
        return switch (String.join("/", path.subList(4, path.size()))) {
            case "" -> profiles.profile(player, save);
            case "garden" -> profiles.garden(player, save);
            case "museum" -> profiles.museum(player, save);
            case String bag when bag.matches("bag/\\w{1,24}") -> profiles.bag(player, save, bag.substring(4));
            default -> throw new Answer(Answer.MISSING, "endereço desconhecido");
        };
    }

    private String who(HttpExchange e) {
        String given = behind ? e.getRequestHeaders().getFirst("X-Forwarded-For") : null;
        return given != null ? given : e.getRemoteAddress().getAddress().getHostAddress();
    }

    private static void send(HttpExchange e, int status, String type, byte[] body, boolean packed) throws IOException {
        e.getResponseHeaders().set("Content-Type", type);
        if (packed) e.getResponseHeaders().set("Content-Encoding", "gzip");
        e.sendResponseHeaders(status, body.length);
        e.getResponseBody().write(body);
    }
}
