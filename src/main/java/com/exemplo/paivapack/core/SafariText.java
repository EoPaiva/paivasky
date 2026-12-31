package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As frases do Critter Safari. Conferidas no Sparkling Mutuals (LGPL-2.1). */
public final class SafariText {
    /** @param by quem capturou, ou vazio quando foi você @param shards quantos shards vieram */
    public record Catch(Critter critter, int shards, String by, boolean sparkling) {
        public boolean own() { return by.isEmpty(); }
    }

    /** Fala de jogador nunca vale como mensagem do servidor. */
    private static final Pattern PLAYER = Pattern.compile("^(?:(?:Party|Guild|Officer|Co-op|Coop)\\s*>|(?:From|To)\\s+|<\\w{1,16}>|(?:\\[[^]]+]\\s*)*\\w{1,16}(?:\\s*\\[[^]]+])*:).*", Pattern.CASE_INSENSITIVE);
    private static final Pattern PARTY = Pattern.compile("^Party\\s*>\\s*(?:\\[[^]]+]\\s*)*(\\w{1,16})[^:]*:\\s*(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern OWN = Pattern.compile("^CAPTURE! .+");
    private static final Pattern SHARE = Pattern.compile("^LOOT SHARE! .+? from (?:\\[[^]]+]\\s*)*(\\w{1,16}) (?:catching|finding) .+");
    private static final Pattern SHARDS = Pattern.compile("([\\d,]+)x [A-Za-z' ]+? Shard");
    private static final Pattern ENTERED = Pattern.compile("^(?:\\[[^]]+]\\s*)*(\\w{1,16}) entered Critter Safari!$");
    private static final Pattern HOTSPOT = Pattern.compile("^HOTSPOT! Your Hunting Hotspot is the (.+?) Biome!$");
    private static final Pattern DROP = Pattern.compile("^FLOOR DROP! .*");
    private static final Pattern COUNT = Pattern.compile("(?:(\\d+)x? )?(?:an? )?(Bag of Seeds|Wriggleworm|Yogi Berry|Shining Coin|Soothing Incense|Icebreaker|Lime Gem|Purple Gem|Orange Gem)(?! Shard)(?: x(\\d+))?");

    private SafariText() { }

    public static boolean player(String text) { return !text.startsWith("[NPC] ") && !text.startsWith("[MOB] ") && PLAYER.matcher(text).matches(); }

    /** @return nulo se não é uma captura */
    public static Catch caught(String text) {
        Matcher share = SHARE.matcher(text);
        boolean theirs = share.matches();
        if (!theirs && !OWN.matcher(text).matches()) return null;
        // No que os outros pegaram, o nome do jogador pode ter o de uma criatura dentro
        Critter critter = SafariList.in(theirs ? text.replaceFirst(" from .+? (?=catching|finding)", " ") : text);
        if (critter == null) return null;
        Matcher m = SHARDS.matcher(text);
        return new Catch(critter, m.find() ? Digits.whole(m.group(1)) : text.contains(" Shard") ? 1 : 0, theirs ? share.group(1) : "", text.contains("SPARKLING") || text.contains("Rainbow Feather"));
    }

    private static final Pattern THROWN = Pattern.compile("^You threw a (?:Masterful )?Critter Capsule at the .+!$");
    private static final Pattern ESCAPED = Pattern.compile("^The .+? (?:escaped your (?:Masterful )?Critter Capsule|dodged your critter capsule).*", Pattern.CASE_INSENSITIVE);

    public static boolean thrown(String text) { return THROWN.matcher(text).matches(); }

    /** Em qual criatura a cápsula foi jogada, ou nulo. */
    public static Critter target(String text) { return thrown(text) ? SafariList.in(text) : null; }

    public static boolean escaped(String text) { return ESCAPED.matcher(text).matches(); }

    public static String entered(String text) {
        Matcher m = ENTERED.matcher(text);
        return m.matches() ? m.group(1) : null;
    }

    public static Biome hotspot(String text) {
        Matcher m = HOTSPOT.matcher(text);
        if (m.matches()) for (Biome b : Biome.values()) if (b.label.equalsIgnoreCase(m.group(1))) return b;
        return null;
    }

    /** @return quem falou no grupo e o que disse, ou nulo se não é o chat do grupo */
    public static String[] party(String text) {
        Matcher m = PARTY.matcher(text);
        return m.matches() ? new String[] {m.group(1), m.group(2).strip()} : null;
    }

    /** O bioma que alguém do grupo diz ter terminado: fd, cd, id ou hd. */
    public static Biome done(String text) {
        Matcher m = PARTY.matcher(text);
        if (!m.matches()) return null;
        return switch (m.group(2).strip().toLowerCase(Locale.ROOT).replaceAll("\\.$", "")) {
            case "fd" -> Biome.FOREST;
            case "cd" -> Biome.CAVERN;
            case "id" -> Biome.ICY;
            case "hd" -> Biome.HAUNTED;
            default -> null;
        };
    }

    /** O que foi pego do chão, e quantos. @return nulo se não foi um item da partida */
    public static java.util.Map.Entry<String, Integer> drop(String text) {
        if (!DROP.matcher(text).matches()) return null;
        Matcher m = COUNT.matcher(text);
        if (!m.find()) return null;
        String many = m.group(1) != null ? m.group(1) : m.group(3);
        return java.util.Map.entry(m.group(2), many == null ? 1 : Math.max(1, Digits.whole(many)));
    }

    private static final java.util.List<String> CRACKS = java.util.List.of("Small cracks begin to form in the mound...", "The cracks seem to be getting larger, keep hitting it!",
            "Chunks of the mound begin falling away...", "The mound is about to fall to pieces! Keep going!");

    /** Quantos dos cinco golpes o monte já levou, ou zero se a frase não é essa. */
    public static int cracks(String text) { return CRACKS.indexOf(text) + 1; }

    /** O monte caiu: verdadeiro se tinha um Rockmite; nulo se a frase não é essa. */
    public static Boolean mound(String text) {
        return text.startsWith("The mound falls apart, but nothing is inside") ? Boolean.FALSE : text.startsWith("The mound fell apart, revealing a Rockmite hidden inside") ? Boolean.TRUE : null;
    }

    /** As aves que o comedouro atraiu, ou nulo. */
    public static String bird(String text) {
        return switch (text) {
            case "A Bluebird was attracted to the Birdfeeder!" -> "Bluebird";
            case "A Parakeet was attracted to the Birdfeeder!" -> "Parakeet";
            case "Two Macaws were attracted to the Birdfeeder!" -> "Macaw";
            default -> null;
        };
    }
}
