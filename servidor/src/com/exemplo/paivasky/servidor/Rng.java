package com.exemplo.paivasky.servidor;

import com.exemplo.paivapack.core.RngPost;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

/** Recebe um drop raro, confere com a Mojang de quem é a conta e o põe no canal RNG do Discord. O endereço do canal só existe aqui. */
final class Rng {
    /** Um drop desses é raro: mais do que isto em uma hora não é jogo. */
    private static final int PER_HOUR = 15;
    /** Do servidor inteiro, por minuto, para o canal não ser inundado. */
    private static final int ALL = 25;
    private static final int REMEMBERED = 2000;
    private static final long OLDEST = 15 * 60_000;
    private static final Map<String, Integer> COLORS = Map.of("UNCOMMON", 0x55FF55, "RARE", 0x5555FF, "EPIC", 0xAA00AA, "LEGENDARY", 0xFFAA00, "MYTHIC", 0xFF55FF, "DIVINE", 0x55FFFF,
            "SPECIAL", 0xFF5555, "VERY SPECIAL", 0xFF5555, "ULTIMATE", 0xAA0000);
    private static final Map<String, String> NAMES = Map.of("COMMON", "Common", "UNCOMMON", "Uncommon", "RARE", "Rare", "EPIC", "Epic", "LEGENDARY", "Legendary", "MYTHIC", "Mythic", "DIVINE", "Divine",
            "SPECIAL", "Special", "VERY SPECIAL", "Very Special", "ULTIMATE", "Ultimate");
    /** Uma linha em branco que o Discord não apaga. */
    private static final String GAP = "\n\u200b";
    private static final String ICON = "https://raw.githubusercontent.com/EoPaiva/paivasky/main/src/main/resources/assets/paivapack/icon.png";

    private record Owner(String id, String name) { }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final Hypixel mojang;
    private final String channel;
    private final LongSupplier clock;
    private final Limits people;
    private final Limits all;
    /** Os que já saíram: um pedido repetido, porque a resposta se perdeu, não aparece duas vezes. */
    private final Map<String, Boolean> done = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) { return size() > REMEMBERED; }
    };

    /** @param channel o webhook do canal; vazio desliga */
    Rng(Hypixel mojang, String channel, LongSupplier clock) {
        this.mojang = mojang;
        this.channel = channel;
        this.clock = clock;
        people = new Limits(PER_HOUR, 60 * 60_000, clock);
        all = new Limits(ALL, 60_000, clock);
    }

    /** O endereço que o Discord dá para o canal. Outro qualquer não vale. */
    static boolean discord(String address) { return address.matches("https://(discord|discordapp)\\.com/api/webhooks/\\d+/[\\w-]+"); }

    boolean open() { return !channel.isEmpty(); }

    /** @param text três partes, uma por linha: o nick, um número usado uma vez e o drop */
    void take(String text) throws Answer {
        if (!open()) throw new Answer(Answer.CLOSED, "o canal RNG está desligado");
        String[] part = text.split("\n", 3);
        RngPost post = part.length < 3 || !part[0].matches("\\w{1,16}") || !part[1].matches("[0-9a-f]{32}") ? null : RngPost.parse(part[2]);
        long now = clock.getAsLong();
        if (post == null || Math.abs(now - post.when()) > OLDEST) throw new Answer(400, "isto não é um drop");
        JsonObject account;
        try {
            account = mojang.joined(part[0], RngPost.seal(part[1], part[2]), in -> JsonParser.parseReader(in).getAsJsonObject());
        } catch (Answer a) {
            throw a.status == Answer.MISSING ? new Answer(403, "a Mojang não confirmou a conta") : a;
        }
        Owner owner = new Owner(account.get("id").getAsString(), account.get("name").getAsString());
        if (!owner.id.matches("[0-9a-f]{32}") || !owner.name.matches("\\w{1,16}")) throw new Answer(Answer.BROKEN, "a Mojang respondeu outra coisa");
        String same = owner.id + part[2];
        synchronized (done) {
            if (done.containsKey(same)) return;
        }
        people.count(owner.id);
        all.count("canal");
        synchronized (done) {
            if (done.put(same, true) != null) return;
        }
        try {
            send(new Gson().toJson(card(owner.id, owner.name, post)));
        } catch (Answer a) {
            synchronized (done) {
                done.remove(same); // o mod pode tentar de novo
            }
            throw a;
        }
    }

    private void send(String body) throws Answer {
        try {
            HttpResponse<Void> answer = http.send(HttpRequest.newBuilder(URI.create(channel)).timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.discarding());
            int status = answer.statusCode();
            if (status == 429) throw new Answer(Answer.BUSY, "o Discord pediu para esperar");
            if (status == 401 || status == 404) throw new Answer(Answer.CLOSED, "o canal RNG não aceita mais este endereço");
            if (status / 100 != 2) throw new Answer(Answer.BROKEN, "o Discord respondeu " + status);
        } catch (IOException e) {
            throw new Answer(Answer.BROKEN, "o Discord não respondeu: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Answer(Answer.BROKEN, "interrompido");
        }
    }

    /** O cartão do canal. */
    static Map<String, Object> card(String id, String nick, RngPost p) {
        NumberFormat whole = NumberFormat.getIntegerInstance(Locale.of("pt", "BR"));
        boolean table = p.place().startsWith(RngPost.TABLE);
        String rarity = p.tier().isEmpty() ? table ? "Ultra-rare" : "" : NAMES.get(p.tier());
        // Três faixas, cada uma com uma linha em branco embaixo: como veio, onde foi, e a história dele com a pessoa
        List<Map<String, Object>> what = new ArrayList<>(), story = new ArrayList<>(), fields = new ArrayList<>();
        if (!rarity.isEmpty()) what.add(field("Raridade", rarity, true));
        if (p.find() > 0) what.add(field("Magic Find", "+" + whole.format(p.find()) + "%", true));
        if (p.tries() > 0) what.add(table ? field("Rodada", "Saiu na " + whole.format(p.tries()) + "ª", true) : field("Tentativas", "Caiu depois de " + whole.format(p.tries()), true));
        if (p.nth() > 0) story.add(field("Quantos já teve", p.nth() == p.count() ? "É o primeiro" : whole.format(p.nth()) + ", com este", true));
        if (p.last() > 0) story.add(field("O anterior", "<t:" + p.last() / 1000 + ":R>", true));
        fields.addAll(what);
        if (!p.place().isBlank()) fields.add(field("Onde", p.place(), false));
        fields.addAll(story);
        Map<String, Object> embed = new LinkedHashMap<>();
        embed.put("author", Map.of("name", nick, "icon_url", "https://mc-heads.net/avatar/" + id + "/64", "url", "https://sky.shiiyu.moe/stats/" + nick));
        String name = "## " + (p.count() > 1 ? p.count() + "x " : "") + p.name() + (p.pet() ? " (pet)" : "");
        String worth = p.worth() > 0 ? "\n# +" + com.exemplo.paivapack.core.Prices.format(p.worth()).toLowerCase(Locale.ROOT) + "\n-# " + whole.format(p.worth()) + " coins" : "";
        embed.put("description", name + worth + (fields.isEmpty() ? "" : GAP));
        embed.put("color", COLORS.getOrDefault(p.tier(), table ? 0xAA00AA : 0xE6E6E6));
        embed.put("thumbnail", Map.of("url", "https://mc-heads.net/body/" + id + "/128"));
        embed.put("fields", fields);
        embed.put("footer", Map.of("text", "PaivaSky " + p.version()));
        embed.put("timestamp", Instant.ofEpochMilli(p.when()).toString());
        return Map.of("username", "PaivaSky RNG", "avatar_url", ICON, "embeds", List.of(embed), "allowed_mentions", Map.of("parse", List.of()));
    }

    private static Map<String, Object> field(String name, String value, boolean inline) { return Map.of("name", name, "value", value + GAP, "inline", inline); }
}
