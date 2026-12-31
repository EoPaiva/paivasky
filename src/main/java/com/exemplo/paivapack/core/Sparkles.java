package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * As criaturas brilhantes do Safari que estão por perto. Uma é reconhecida pelo nome "Sparkling ..." ou pela skin dela. As regras e a
 * lista das 36 skins vêm do Sparkling Mutuals (LGPL-2.1); a Tepid não tem skin conhecida e só vale pelo nome.
 */
public final class Sparkles {
    private static final Pattern NAME = Pattern.compile("(?i)^SPARKLING (.+)");
    /** Do nome ao corpo dela. */
    private static final double REACH = 3;
    /** Estas se escondem: só o nome aparecendo atrás da parede não basta para avisar. */
    private static final Set<String> HIDDEN = Set.of("Hideyho", "Hideonwall", "Duplico", "Bloodbat", "Hideonfloor");
    private static final Map<String, String> SKINS = Map.ofEntries(
            Map.entry("bd22408eaeec1a63165074827d29f5e81d370930875a0e4bd1ec532f524b41c0", "Areita"),
            Map.entry("d410c03e8ad671b282c9934723ac889051bad3779d2523e2d6f4a077ab14ae0", "Billygoat"),
            Map.entry("a1865d354533f7083c0e599c303e85c2f6cb4da52d42acfa763a41cc937e3ffc", "Bloodbat"),
            Map.entry("7200177b6df354ed51e0ce60632ababcfcbf77d64f787902cdc4e5d811c10ca1", "Bluebird"),
            Map.entry("141250732d192fe38494d05e0fc30e61fd740568d96d9c702cbeca1bc34e9df6", "Cavernfish"),
            Map.entry("7abe66bc685731ad2d764bee6d2f3b6ff7c0bb041670f64c21620f014204f385", "Chuckwalla"),
            Map.entry("94e547d7e6e49fdb30e6902441b3233a851df28b0ade5d1b2bb07b638484efb7", "Doomspiral"),
            Map.entry("bede15b78c9a066ccef64a90ff670f95fdfca52d40d5879b1d17929bb632cc31", "Driftling"),
            Map.entry("b6739f6e042359625362fe8f91c1f4ea7ecb5c1e4b1cde5c647d91700946d625", "Duplico"),
            Map.entry("9fc70cceb1e084e6e89c49a6076721158bfbba29cf7fd94da6986d46771f1d11", "Flitter"),
            Map.entry("a11d555d393d73c6caec0eee3eb7af47d418538c0d3357a241730855c1ce8f81", "Fluffling"),
            Map.entry("5a2656ec0fd3b43cc3a98993aa1ddc31f6b1dc2d353b42ad2433dbe3d650abe", "Foxtrot"),
            Map.entry("d60388d1be46adf18a244555e0dc3c21052288ae86134ddd813cabf7510b716a", "Gazer"),
            Map.entry("86bd86d90a52c1cf2a1e3e63fbf007fe1f5d5cf2f411f9aa0010843dfdb95790", "Gemzie"),
            Map.entry("6c4536287a96b1fe19453d4e6b0e466a16fb2a0601eb15472f490d2f9b5834fc", "Gimmiegold"),
            Map.entry("92ef500d2b6e140c8c939dc9b9b84af7f85b98794a3615e3b63a088d52f7278e", "Hideonfloor"),
            Map.entry("225fa519252c9893e467e00511edc16d1bca3e4d132d6d8e4ea14d229943e309", "Hideonwall"),
            Map.entry("4afc2c7bbf0b9b132c330acb3a922b1bd52e9bea56b912f3bd247d3025245fa0", "Hideyho"),
            Map.entry("2c8b43e5d07e18a2ed722cf14d2775dc0abe204895435b2ef815bc8c0858a4a2", "Honeybug"),
            Map.entry("57be7316f9c5bd58ea445e19542477a2e66b0627b889794749819392ac68182c", "Litterbug"),
            Map.entry("3b73f011f64203ae05db5e9ee049d630aee3afd3583b91db0e322796bd7b9700", "Macaw"),
            Map.entry("500813039d216532c456fd6b8478b8dcb503831d337f308506a63d1e645c51f9", "Mantis Shrimp"),
            Map.entry("a0ac505ebe7a7842a052454eb6076a34b7c4208512d0c2dc816608aa49aa990", "Nozzlenose"),
            Map.entry("71fa514543f2a39e3933607807d047a4376d013dc1279f7060d041fd2bd88ce0", "Parakeet"),
            Map.entry("d94e62686aee9f8ef75db317308e711df0a385d5b91af6789c51c158e5fce97d", "Polaris"),
            Map.entry("ca2a103d108246de1935dbdf1a284898c5ffdffee18b65ec97eb01ecdc12fad9", "Rockmite"),
            Map.entry("b36d8122078aff4fda8dc51fb29ae4336d64673edfee651d55c7de9291d98136", "Scrappy"),
            Map.entry("d7d1811c43896ba1c358e59347744694287168c6e962eef51bd06b9f443aabfd", "Shuddersquid"),
            Map.entry("de4c266f3964518e6ba754dc1dc88d9d1e47d8a9c139febfbf22310597898a12", "Shyworm"),
            Map.entry("2144fd153b02c872817eedd5e4cd0a31dba17d9dde0c27eb1a4adeab9c5dbcf7", "Snoozle"),
            Map.entry("7039762f11f3207b1e0a0fe56c2ee8a45733bf01c76151ccd425803403bfc80d", "Solsnatcher"),
            Map.entry("861752317bd4b266a3953f83a2e1b6f4050af9328b871a497a9078cf2df44516", "Strongarm"),
            Map.entry("be16b204a423546e7f7127494a7d76f8cb8b270000f0c54f2caf4253fb7ee357", "Treefrog"),
            Map.entry("5f0ccf4a99ac797806ce0982945f3f35414332f9ef082e08638bf11ed2dbad38", "Troodon"),
            Map.entry("f18086a7f9676353040ee3946019b7c68aaa1137b7d03aa3d185466cef6593d6", "Woodchucker"),
            Map.entry("14ee5220dfeb845e495883241908ff8dea380f23a74522b673db3ae2523367ff", "Wumpa"));

    /** @param skin a espécie da skin, ou nulo @param label o nome escrito nela, ou vazio @param body é um bicho do jogo, e não um desenho */
    public record Thing(int id, double x, double y, double z, String skin, String label, boolean body) {
        double away(Thing o) { return Math.sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z)); }
    }

    /** @param id o corpo dela, ou o nome quando não há corpo @param named o nome dela está escrito no jogo */
    public record Sight(int id, String name, boolean named) {
        /** O jogador tem como saber que ela está ali. @param seen não há parede entre os dois */
        public boolean fair(boolean seen) { return seen || named && !HIDDEN.contains(name); }
    }

    private Sparkles() { }

    public static String skin(String texture) { return SKINS.get(texture); }

    static int skins() { return SKINS.size(); }

    /** @return a espécie, ou nulo se o texto não é o nome de uma brilhante */
    public static String named(String label) {
        var m = NAME.matcher(label.strip());
        SafariList.Critter c = m.matches() ? SafariList.named(m.group(1).replaceFirst("(?i)^Sleeping ", "")) : null;
        return c == null ? null : c.name();
    }

    /** Uma cápsula fechando em cima de uma criatura: o que está ali já é de alguém. */
    private static boolean capturing(String label) { return label.strip().toUpperCase(Locale.ROOT).startsWith("CAPTURING"); }

    /** Vale a pena guardar esta entidade para {@link #find}. */
    public static boolean matters(Thing t) { return t.body || t.skin != null || named(t.label) != null || capturing(t.label); }

    public static List<Sight> find(List<Thing> all) {
        List<Thing> taken = all.stream().filter(t -> capturing(t.label)).toList();
        List<Thing> free = all.stream().filter(t -> taken.stream().noneMatch(c -> Math.hypot(c.x - t.x, c.z - t.z) <= 0.75 && Math.abs(c.y - t.y) <= 2.5)).toList();
        List<Sight> found = new ArrayList<>();
        Set<Integer> used = new HashSet<>();
        for (Thing label : free) {
            String name = named(label.label);
            if (name == null) continue;
            Thing body = label.body || label.skin != null ? label : free.stream()
                    .filter(t -> t != label && (t.body || t.skin != null) && (t.skin == null || t.skin.equals(name)) && t.away(label) < REACH)
                    .min(Comparator.comparing((Thing t) -> !name.equals(t.skin)).thenComparing(t -> t.away(label))).orElse(label);
            if (used.add(body.id)) found.add(new Sight(body.id, name, true));
        }
        for (Thing t : free) {
            if (t.skin == null || used.contains(t.id)) continue;
            // A skin só vale no bioma da criatura: fora dele é um enfeite
            if (SafariList.named(t.skin).biome() != SafariList.at(t.x, t.y, t.z)) continue;
            // O desenho de uma que o nome já apontou não é outra
            if (found.stream().anyMatch(s -> s.name.equals(t.skin) && near(free, s.id, t))) continue;
            used.add(t.id);
            found.add(new Sight(t.id, t.skin, false));
        }
        return found;
    }

    private static boolean near(List<Thing> all, int id, Thing t) { return all.stream().anyMatch(o -> o.id == id && o.away(t) < REACH); }
}
