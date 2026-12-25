package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** O que a Kat cobra para subir a raridade de cada pet. Fonte: NotEnoughUpdates-REPO (MIT). */
public final class Kat {
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");

    /**
     * @param pet     "TIGER"
     * @param tier    a raridade antes
     * @param coins   o que ela cobra por um pet no nível 1
     * @param seconds quanto demora
     */
    public record Step(String pet, String tier, double coins, long seconds, List<Recipes.Part> items) {
        public String from() { return "PET-" + pet + "-" + tier; }

        public String to() { return "PET-" + pet + "-" + TIERS.get(TIERS.indexOf(tier) + 1); }
    }

    private static List<Step> all;

    private Kat() { }

    public static synchronized List<Step> all() {
        if (all != null) return all;
        List<Step> read = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Kat.class.getResourceAsStream("/assets/paivapack/dados/kat.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.isBlank()) read.add(step(line));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all = List.copyOf(read);
    }

    static Step step(String line) {
        String[] p = line.split("\t", -1);
        List<Recipes.Part> items = new ArrayList<>();
        for (String part : p[4].split(",")) {
            int cut = part.lastIndexOf(':');
            if (cut > 0) items.add(new Recipes.Part(part.substring(0, cut), Double.parseDouble(part.substring(cut + 1))));
        }
        return new Step(p[0], p[1], Double.parseDouble(p[2]), Long.parseLong(p[3]), List.copyOf(items));
    }
}
