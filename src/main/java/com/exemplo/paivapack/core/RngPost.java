package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Um drop raro para o canal RNG do Discord. O mod escreve e o nosso servidor lê com as mesmas regras.
 *
 * @param tier  a raridade, ou ""
 * @param worth quanto valia na hora, ou 0 @param find o Magic Find da mensagem, ou 0
 * @param nth   quantos deste item a pessoa já teve, com este; 0 se o histórico está desligado
 * @param last  quando caiu o anterior, ou 0 @param tries depois de quantas tentativas, na pesca, ou 0
 */
public record RngPost(String name, String tier, boolean pet, int count, long worth, int find, String place, int nth, long last, int tries, long when, String version) {
    /** Um pedido maior que isto não é um drop. */
    public static final int MOST = 2000;
    /** De onde vêm os ultrarraros do Superpairs. */
    public static final String TABLE = "Experimentation Table";
    private static final Gson GSON = new Gson();
    private static final Set<String> TIERS = Set.of("", "COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY SPECIAL", "ULTIMATE");
    /** Sem barra, dois-pontos, arroba nem o que formata texto no Discord: um nome não vira link, menção nem título. */
    private static final Pattern PLAIN = Pattern.compile("[\\p{IsLatin}\\p{N}\\p{So} '’.,()+%&\\-]{0,60}");
    private static final Pattern VERSION = Pattern.compile("[\\w.+\\-]{1,24} (Completa|Básica)");

    public RngPost withTries(int seen) { return new RngPost(name, tier, pet, count, worth, find, place, nth, last, seen, when, version); }

    public String json() { return GSON.toJson(this); }

    /** @return nulo se não é um drop que o canal possa mostrar */
    public static RngPost parse(String json) {
        if (json.length() > MOST) return null;
        try {
            RngPost p = GSON.fromJson(json, RngPost.class);
            return p != null && p.good() ? p : null;
        } catch (JsonParseException | IllegalArgumentException e) {
            return null;
        }
    }

    public boolean good() {
        return plain(name) && name.strip().length() > 1 && plain(place) && tier != null && TIERS.contains(tier) && version != null && VERSION.matcher(version).matches()
                && in(count, 1, 100_000) && in(worth, 0, 100_000_000_000L) && in(find, 0, 10_000) && in(nth, 0, 100_000) && in(tries, 0, 10_000_000) && last >= 0 && when > last;
    }

    private static boolean plain(String s) { return s != null && PLAIN.matcher(s).matches(); }

    private static boolean in(long n, long least, long most) { return n >= least && n <= most; }

    /**
     * O que o jogo apresenta à Mojang para provar que a conta é de quem manda. Ele depende do drop inteiro: não serve para outro texto nem para entrar em um servidor.
     */
    public static String seal(String once, String json) {
        try {
            byte[] all = ("paivasky-rng\n" + Objects.requireNonNull(once) + "\n" + json).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(all));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
