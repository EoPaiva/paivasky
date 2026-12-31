package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** As 37 criaturas do Critter Safari. Quantidades e lugares conferidos no Sparkling Mutuals (LGPL-2.1) e no CritterMod (MIT). */
public final class SafariList {
    public enum Biome {
        FOREST("Forest", 0x55FF55), CAVERN("Cavern", 0xFFAA00), ICY("Icy", 0x55FFFF), HAUNTED("Haunted", 0xAA00AA);

        public final String label;
        public final int color;

        Biome(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public List<Critter> critters() { return IN.get(this); }
    }

    /**
     * @param least  o mínimo de capturas do Full Clear; zero quando depende da partida
     * @param most   o total que nunca muda, ou zero
     * @param radius de quão perto do lugar dela o jogador vê todas, no Full Clear e no Sparkling; zero se basta estar no bioma
     */
    public record Critter(String name, Biome biome, String tier, int least, int most, double x, double z, double radius, double sparkling) {
        /** O nome dela no perfil. */
        public String key() { return name.toUpperCase(java.util.Locale.ROOT).replace(' ', '_'); }

        /** Daqui dá para dizer que não sobrou nenhuma. */
        public boolean near(double px, double pz, boolean checking) {
            double r = checking ? sparkling : radius;
            return r == 0 || Math.hypot(px - x, pz - z) <= r;
        }
    }

    public static final List<String> BIRDS = List.of("Bluebird", "Parakeet", "Macaw");
    private static final List<Critter> ALL = new ArrayList<>();
    private static final Map<Biome, List<Critter>> IN = new LinkedHashMap<>();
    private static final Map<String, Critter> NAMED = new LinkedHashMap<>();
    private static final List<Map.Entry<Pattern, Critter>> FIND = new ArrayList<>();

    private SafariList() { }

    /** @param rows nome, raridade, mínimo, total fixo, x, z, raio e raio de checagem */
    private static void in(Biome biome, String... rows) {
        List<Critter> here = new ArrayList<>();
        for (String row : rows) {
            String[] p = row.split("\\|");
            double[] at = new double[4];
            if (p.length > 4) for (int i = 0; i < 4; i++) at[i] = Double.parseDouble(p[4 + i]);
            here.add(new Critter(p[0], biome, p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]), at[0], at[1], at[2], at[3]));
        }
        IN.put(biome, List.copyOf(here));
        ALL.addAll(here);
    }

    static {
        in(Biome.FOREST, "Foxtrot|COMMON|6|0|3|47|30|40", "Bluebird|UNCOMMON|0|0|6|51|40|40", "Honeybug|UNCOMMON|3|0", "Treefrog|UNCOMMON|3|0|3|47|50|55", "Woodchucker|UNCOMMON|3|0|3|47|50|55",
                "Fluffling|RARE|1|0|3|47|30|40", "Hideonfloor|RARE|1|0|3|47|50|55", "Parakeet|RARE|0|0|6|51|40|40", "Macaw|LEGENDARY|0|0|6|51|40|40");
        in(Biome.CAVERN, "Cavernfish|COMMON|4|0|-85|81|30|40", "Flitter|COMMON|6|0|-84|62|30|40", "Shyworm|COMMON|4|0|-119|43|30|40", "Driftling|UNCOMMON|3|0|-120|55|40|60",
                "Chuckwalla|RARE|2|0|-100|45|40|60", "Rockmite|RARE|0|0", "Scrappy|RARE|3|3", "Snoozle|RARE|0|0", "Gemzie|EPIC|3|3|-141|51|30|40");
        in(Biome.ICY, "Strongarm|COMMON|4|0|-107|-56|30|40", "Tepid|COMMON|6|0|-73|-46|30|40", "Polaris|UNCOMMON|2|0|-110|-78|30|40", "Shuddersquid|UNCOMMON|3|0|-127|-48|30|40",
                "Billygoat|RARE|2|0|-121|-55|30|40", "Mantis Shrimp|RARE|3|0|-73|-46|30|40", "Nozzlenose|RARE|2|0|-73|-46|30|40", "Troodon|RARE|3|3", "Wumpa|LEGENDARY|1|1|-110|-78|30|40");
        in(Biome.HAUNTED, "Areita|UNCOMMON|3|0|-3|-63|30|40", "Bloodbat|UNCOMMON|3|0|-3|-63|30|40", "Duplico|UNCOMMON|2|0|-3|-63|30|40", "Gazer|UNCOMMON|4|4", "Litterbug|UNCOMMON|4|0|-3|-63|30|40",
                "Solsnatcher|UNCOMMON|4|0|-3|-63|30|40", "Gimmiegold|RARE|3|0|-4|-64|15|15", "Hideonwall|RARE|2|0|-3|-63|30|40", "Hideyho|RARE|1|1", "Doomspiral|LEGENDARY|1|1");
        for (Critter c : ALL) NAMED.put(c.name.toLowerCase(Locale.ROOT), c);
        // O nome mais comprido primeiro: um pode estar dentro do outro
        ALL.stream().sorted((a, b) -> b.name.length() - a.name.length())
                .forEach(c -> FIND.add(Map.entry(Pattern.compile("(?<![A-Za-z])" + Pattern.quote(c.name) + "(?![A-Za-z])", Pattern.CASE_INSENSITIVE), c)));
    }

    public static List<Critter> all() { return List.copyOf(ALL); }

    /** @return nulo se não é uma criatura */
    public static Critter named(String name) { return name == null ? null : NAMED.get(name.strip().toLowerCase(Locale.ROOT)); }

    /** A criatura citada em um texto, ou nulo. */
    public static Critter in(String text) {
        for (var e : FIND) if (e.getKey().matcher(text).find()) return e.getValue();
        return null;
    }

    /** O bioma em que este ponto do mapa está, ou nulo fora dele. */
    public static Biome at(double x, double y, double z) {
        if (x >= -58 && x <= -50 && y >= 89 && y <= 112 && z >= 36 && z <= 56) return Biome.FOREST; // a copa das árvores passa da divisa
        if (x < -200 || x > 100 || z < -150 || z > 150) return null;
        return x >= -50 ? z >= 0 ? Biome.FOREST : Biome.HAUNTED : z >= 0 ? Biome.CAVERN : Biome.ICY;
    }
}
