package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** As receitas de bancada e de forja, e o que se compra por moedas em lojas. Dados do NotEnoughUpdates-REPO (MIT). */
public final class Recipes {
    public static final String COIN = "COIN";

    public record Part(String id, double amount) { }

    /** @param kind C na bancada, F na forja, N em uma loja  @param makes quantos saem de uma vez */
    public record Way(char kind, double makes, List<Part> parts) { }

    private static Map<String, List<Way>> all;

    private Recipes() { }

    public static synchronized Map<String, List<Way>> all() {
        if (all == null) {
            try (var in = new BufferedReader(new InputStreamReader(Recipes.class.getResourceAsStream("/assets/paivapack/dados/receitas.txt"), StandardCharsets.UTF_8))) {
                all = read(in.lines().toList());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return all;
    }

    /** Cada linha: item, tipo e quantos faz, e as peças como "IRON*8,COIN*50". */
    static Map<String, List<Way>> read(List<String> lines) {
        Map<String, List<Way>> ways = new HashMap<>();
        for (String line : lines) {
            String[] cell = line.split("\t");
            List<Part> parts = new ArrayList<>();
            for (String part : cell[2].split(",")) {
                int star = part.lastIndexOf('*');
                parts.add(new Part(part.substring(0, star), Double.parseDouble(part.substring(star + 1))));
            }
            ways.computeIfAbsent(cell[0], k -> new ArrayList<>(1)).add(new Way(cell[1].charAt(0), Double.parseDouble(cell[1].substring(1)), List.copyOf(parts)));
        }
        return ways;
    }
}
