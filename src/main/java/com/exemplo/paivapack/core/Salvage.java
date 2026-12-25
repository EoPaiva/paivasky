package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Quanta essência cada item vira ao ser desmanchado. Os números são da lista de itens do Hypixel; veja ferramentas/aberto.py. */
public final class Salvage {
    /** @param kind como no bazar: "WITHER" */
    public record Essence(String kind, int amount) {
        public String id() { return "ESSENCE_" + kind; }

        /** "Wither". */
        public String name() { return kind.charAt(0) + kind.substring(1).toLowerCase(java.util.Locale.ROOT); }
    }

    private static final int BEST_BOOST = 50;
    private static final int BOOST_BONUS = 10;
    private static final int PER_STAR = 2;
    private static Map<String, Essence> all;

    private Salvage() { }

    /** @param name o nome sem reforge nem estrelas @return nulo se ele não vira essência */
    public static Essence of(String name, int boost, int stars) {
        Essence base = all().get(name);
        return base == null ? null : new Essence(base.kind, base.amount + (boost >= BEST_BOOST ? BOOST_BONUS : 0) + stars * PER_STAR);
    }

    private static Map<String, Essence> all() {
        if (all != null) return all;
        Map<String, Essence> read = new HashMap<>();
        try (var in = new BufferedReader(new InputStreamReader(Salvage.class.getResourceAsStream("/assets/paivapack/dados/essencias.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] parts = line.split("\t");
                read.put(parts[0], new Essence(parts[1], Integer.parseInt(parts[2])));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all = read;
    }
}
