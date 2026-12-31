package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * O Safari de um jogador, como a API do Hypixel conta. O Safari Weight segue a conta do Sparkling Mutuals (LGPL-2.1).
 *
 * @param found   as brilhantes que ele já achou  @param tickets os tickets, do comum ao de primeira classe
 * @param weight  negativo quando o perfil não mostra o bastante para calcular
 */
public record SafariStats(Set<String> found, List<Long> tickets, long sparklings, long caught, long runs, long essence, double weight) {
    /** Quantas de cada nascem em média em uma partida. */
    private static final Map<String, Double> SPAWNS = new LinkedHashMap<>();
    /** Uma de cada por partida: a que mais foi capturada diz quantas partidas houve. */
    private static final List<String> ONCE = List.of("Doomspiral", "Wumpa", "Hideyho");
    private static final double HUNTING_50 = 55_172_425;

    static {
        String all = "Foxtrot 7 Bluebird 5.64 Honeybug 4.5 Treefrog 4.5 Woodchucker 4.5 Fluffling 2 Hideonfloor 2 Parakeet 2.87 Macaw 0.97 "
                + "Cavernfish 6 Flitter 7 Shyworm 6 Driftling 4.5 Chuckwalla 3 Rockmite 5 Scrappy 3 Snoozle 2.5 Gemzie 3 "
                + "Strongarm 6 Tepid 7 Polaris 3 Shuddersquid 4.5 Billygoat 3 Mantis_Shrimp 4.5 Nozzlenose 3 Troodon 3 Wumpa 1 "
                + "Areita 4.5 Bloodbat 4.5 Duplico 3 Gazer 4 Litterbug 6 Solsnatcher 6 Gimmiegold 4.5 Hideonwall 3 Hideyho 1 Doomspiral 1";
        String[] p = all.split(" ");
        for (int i = 0; i < p.length; i += 2) SPAWNS.put(p[i].replace('_', ' '), Double.parseDouble(p[i + 1]));
    }

    public static double spawns(String critter) { return SPAWNS.getOrDefault(critter, 1.0); }

    public static String key(Critter c) { return c.name().toUpperCase(Locale.ROOT).replace(' ', '_'); }

    /** @param member o jogador dentro do perfil escolhido */
    public static SafariStats of(Tree member) {
        Set<String> had = new LinkedHashSet<>();
        for (Tree t : member.list("safari.discovered_sparkling_critters")) had.add(t.text());
        Set<String> found = new LinkedHashSet<>();
        Map<String, Long> kills = new LinkedHashMap<>();
        for (Critter c : SafariList.all()) {
            if (had.contains(key(c))) found.add(c.name());
            kills.put(c.name(), member.whole("bestiary.kills." + key(c).toLowerCase(Locale.ROOT) + "_1"));
        }
        long total = member.whole("safari.total_captured_sparkling_critters");
        boolean counted = member.at("bestiary.kills").exists() && (total > 0 || found.isEmpty()) && member.at("player_data.experience.SKILL_HUNTING").exists();
        double weight = -1;
        if (counted) {
            weight = total * 5.0 + (member.number("player_data.experience.SKILL_HUNTING") >= HUNTING_50 ? 100 : 0);
            for (var k : kills.entrySet()) weight += k.getValue() / spawns(k.getKey());
        }
        long biomes = 0;
        for (Biome b : Biome.values()) biomes += member.whole("safari.biome_captures." + b.name().toLowerCase(Locale.ROOT));
        long caught = biomes > 0 ? biomes : kills.values().stream().mapToLong(Long::longValue).sum();
        return new SafariStats(found, List.of(member.whole("safari.tickets.basic"), member.whole("safari.tickets.economy"), member.whole("safari.tickets.premium"), member.whole("safari.tickets.first_class")),
                Math.max(total, found.size()), caught, ONCE.stream().mapToLong(kills::get).max().orElse(0), member.whole("currencies.essence.SAFARI.current"), weight);
    }

    public List<String> missing() { return SafariList.all().stream().map(Critter::name).filter(n -> !found.contains(n)).toList(); }

    public long allTickets() { return tickets.stream().mapToLong(Long::longValue).sum(); }
}
