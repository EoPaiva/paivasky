package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cada peixe e sapo troféu: onde vem, quantos já foram e quanto falta para o garantido.
 * Onde pescar cada um e os limites vieram do I Hate Trophy Fishing (CC0-1.0), que os tirou do repositório do NEU (MIT). Modificado por uPaiva em 2026-12-31: traduzido e reescrito.
 */
public final class TrophyBook {
    /** @param rank de 0, comum, a 4, lendário @param gold o ouro garantido depois de tantos sem ele */
    public record Fish(String name, boolean frog, int rank, int gold, int diamond, String portuguese, String english) {
        public String where() { return t(portuguese, english); }
    }

    public record Pity(String tier, long now, int most) {
        public long left() { return Math.max(0, most - now); }
    }

    private static final Map<String, Fish> ALL = new LinkedHashMap<>();

    static {
        fish("Blobfish", 0, "Em qualquer lava", "Anywhere");
        fish("Gusher", 0, "De 7 a 16 min depois de uma erupção", "7-16 min after an eruption");
        fish("Obfuscated 1", 0, "Com Corrupted Bait", "With Corrupted Bait");
        fish("Steaming-Hot Flounder", 0, "Perto de um gêiser", "Next to a geyser");
        fish("Sulphur Skitter", 0, "A 4 blocos do enxofre", "Within 4 blocks of sulphur");
        fish("Flyfish", 1, "8 blocos acima da lava, no Blazing Volcano", "8+ blocks above, Blazing Volcano");
        fish("Obfuscated 2", 1, "Com o Obfuscated 1 de isca", "Obfuscated 1 as bait");
        fish("Slugfish", 1, "Boia 20s na lava (10s com o Slug)", "Bobber out for 20s (10s with Slug)");
        fish("Lavahorse", 2, "Em qualquer lava", "Anywhere");
        fish("Mana Ray", 2, "Com 1.200 de mana ou mais", "With 1,200+ mana");
        fish("Obfuscated 3", 2, "Com o Obfuscated 2 de isca", "Obfuscated 2 as bait");
        fish("Vanille", 2, "Com a Starter Lava Rod", "With the Starter Lava Rod");
        fish("Volcanic Stonefish", 2, "No Blazing Volcano", "Blazing Volcano");
        fish("Karate Fish", 3, "No Dojo", "Dojo");
        fish("Moldfin", 3, "No Mystic Marsh", "Mystic Marsh");
        fish("Skeleton Fish", 3, "No Burning Desert", "Burning Desert");
        fish("Soul Fish", 3, "Na Stronghold", "Stronghold");
        fish("Golden Fish", 4, "Depois de 8 min pescando na lava", "After 8+ min of lava fishing");
        frog("Common Frog", 0, 100, "Em qualquer lugar do Atoll", "Anywhere");
        frog("Exploding Frog", 1, 50, "Juntando vitórias-régias", "Combining lily pads");
        frog("Leap Frog", 1, 100, "No ar, pulando", "While midair");
        frog("Reality Hopper", 1, 100, "Dentro de um Wormhole", "In a Wormhole");
        frog("Wetlands Frog", 1, 100, "Enquanto chove", "While it's raining");
        frog("Blessed Frog", 2, 100, "Com uma bênção de Frogcoin ativa", "With an active Frogcoin blessing");
        frog("Bullfrog", 2, 100, "Vestindo um Red Sweater", "Wearing a Red Sweater");
        frog("Sea Frog", 2, 100, "Debaixo d'água", "While underwater");
        frog("Cave Frog", 3, 100, "Na Lotus Eater's Cave", "Lotus Eater's Cave");
        frog("Highlands Frog", 3, 100, "Nas Lotus Highlands", "Lotus Highlands");
        frog("Tree Frog", 3, 100, "Em cima de folhas", "Standing on leaves");
        frog("Puddle Jumper", 4, 50, "Voando pelo Atoll com ele", "Flying around the Atoll");
    }

    private TrophyBook() { }

    private static void fish(String name, int rank, String pt, String en) { ALL.put(key(name), new Fish(name, false, rank, FishingText.GOLD_PITY, FishingText.DIAMOND_PITY, pt, en)); }

    private static void frog(String name, int rank, int gold, String pt, String en) { ALL.put(key(name), new Fish(name, true, rank, gold, gold * 6, pt, en)); }

    /** O jogo escreve "Lavahorse" em um lugar e "Lava Horse" em outro. */
    static String key(String name) { return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    public static Fish find(String name) { return ALL.get(key(name)); }

    /** O nome de sempre, ou o mesmo se não está na lista. */
    static String name(String name) {
        Fish f = find(name);
        return f == null ? name : f.name;
    }

    public static List<Fish> all(boolean frog) { return ALL.values().stream().filter(f -> f.frog == frog).toList(); }

    /** Bronze, prata, ouro e diamante. */
    public static long[] counts(Notebook book, Fish f) { return FishingText.TIERS.stream().mapToLong(tier -> book.get("trophy." + tier + "." + f.name)).toArray(); }

    /** O que falta agora: o ouro até ter um, depois o diamante. @return nulo se já tem os dois */
    public static Pity next(Notebook book, Fish f) {
        for (String tier : new String[] {"GOLD", "DIAMOND"}) {
            if (book.get("trophy." + tier + "." + f.name) == 0) return new Pity(tier, book.get("pity." + tier + "." + f.name), tier.equals("GOLD") ? f.gold : f.diamond);
        }
        return null;
    }

    public static List<Fish> missing(Notebook book, boolean frog, String tier) { return all(frog).stream().filter(f -> book.get("trophy." + tier + "." + f.name) == 0).toList(); }

    /** Junta o que foi guardado com outra grafia do mesmo peixe. */
    public static void tidy(Notebook book) {
        List<String> prefixes = new ArrayList<>(List.of("pity.GOLD.", "pity.DIAMOND."));
        for (String tier : FishingText.TIERS) prefixes.add("trophy." + tier + ".");
        for (String p : prefixes) {
            book.under(p).forEach((name, n) -> {
                if (name(name).equals(name)) return;
                book.add(p + name(name), n);
                book.remove(p + name);
            });
        }
    }
}
