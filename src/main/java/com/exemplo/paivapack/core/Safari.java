package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O Critter Safari: o que já foi capturado em cada bioma. Lista de criaturas do CritterMod (MIT). */
public final class Safari {
    public static final Map<String, List<String>> BIOMES = new TreeMap<>(Map.of(
            "Forest", List.of("Foxtrot", "Bluebird", "Honeybug", "Treefrog", "Woodchucker", "Fluffling", "Hideonfloor", "Parakeet", "Macaw"),
            "Cavern", List.of("Cavernfish", "Flitter", "Shyworm", "Driftling", "Chuckwalla", "Rockmite", "Scrappy", "Snoozle", "Gemzie"),
            "Icy", List.of("Strongarm", "Tepid", "Polaris", "Shuddersquid", "Billygoat", "Mantis Shrimp", "Nozzlenose", "Troodon", "Wumpa"),
            "Haunted", List.of("Areita", "Bloodbat", "Duplico", "Gazer", "Litterbug", "Solsnatcher", "Gimmiegold", "Hideonwall", "Hideyho", "Doomspiral")));
    private static final List<String> RARE = List.of("Macaw", "Gemzie", "Wumpa", "Doomspiral");
    private static final Pattern SHARDS = Pattern.compile("([\\d,]+)x ");
    private static final Pattern HOTSPOT = Pattern.compile("HOTSPOT! Your Hunting Hotspot is the (.+?) Biome!");

    private final Map<String, Integer> caught = new HashMap<>();
    private int shards;
    private int thrown;
    private int escaped;
    private String hotspot = "";
    private boolean started;

    /** @return a criatura rara que acabou de ser capturada, ou nulo */
    public String chat(String text) {
        text = text.strip();
        Matcher m = HOTSPOT.matcher(text);
        if (m.matches()) hotspot = m.group(1);
        if (text.endsWith(" entered Critter Safari!")) {
            caught.clear();
            shards = thrown = escaped = 0;
            started = true;
        }
        if (text.startsWith("You threw a Critter Capsule at the ")) thrown++;
        if (text.startsWith("The ") && text.toLowerCase(Locale.ROOT).contains(" your critter capsule")) escaped++;
        boolean own = text.startsWith("CAPTURE! ");
        if (!own && !text.startsWith("LOOT SHARE! ")) return null;
        String name = null;
        for (List<String> all : BIOMES.values()) for (String n : all) if (text.contains(n) && (name == null || n.length() > name.length())) name = n;
        if (name == null) return null;
        started = true;
        caught.merge(name, 1, Integer::sum);
        m = SHARDS.matcher(text);
        if (m.find()) shards += Digits.whole(m.group(1));
        return own && RARE.contains(name) ? name : null;
    }

    public boolean started() { return started; }

    public int shards() { return shards; }

    public int thrown() { return thrown; }

    public int escaped() { return escaped; }

    public String hotspot() { return hotspot; }

    /** Quantas espécies do bioma já vieram. */
    public int done(String biome) { return (int) BIOMES.get(biome).stream().filter(caught::containsKey).count(); }

    public List<String> missing(String biome) { return BIOMES.get(biome).stream().filter(n -> !caught.containsKey(n)).toList(); }

    public void leave() {
        started = false;
        caught.clear();
        shards = thrown = escaped = 0;
    }
}
