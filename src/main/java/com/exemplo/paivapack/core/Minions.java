package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto um minion rende. Os números de cada minion vêm do Minion_Calculator, de Herodirk (GPL-3.0). */
public final class Minions {
    /**
     * @param parts   os códigos do combustível e das melhorias
     * @param seconds o tempo entre ações que o menu mostra; zero se não se sabe. Igual ao do nível, ele ainda não traz os bônus
     */
    public record Setup(String kind, int tier, List<String> parts, double seconds) { }

    /**
     * Por dia.
     * @param items o que ele junta, já compactado
     * @param coins por quanto isso é vendido
     * @param fuel  quanto custa o combustível que acaba
     * @param full  em quantos dias os espaços dele enchem
     */
    public record Yield(Map<String, Double> items, double coins, double fuel, double full) {
        public double net() { return coins - fuel; }
    }

    private record Kind(double[] speeds, Map<String, Double> drops, boolean harvests, boolean combat, int[] slots) { }

    private record Part(double speed, double times, double lasts, Map<String, Double> adds, Map<String, Double> spreads, Map<String, Map<String, Double>> swaps, Map<String, Double> timed) { }

    private record Pack(String makes, double per) { }

    private static final Pattern TITLE = Pattern.compile("(.+) Minion ([IVX]+)");
    private static final Pattern TIME = Pattern.compile("Time Between Actions: ([\\d.,]+)s");
    private static final int[] SLOTS = {1, 3, 3, 6, 6, 9, 9, 12, 12, 15, 15, 15};
    private static final double DAY = 86_400;
    private static final int STACK = 64;
    private static final Map<String, Kind> KINDS = new HashMap<>();
    private static final Map<String, Part> PARTS = new HashMap<>();
    private static final Map<String, Pack> SUPER = new HashMap<>();
    private static final Map<String, Pack> BLOCKS = new HashMap<>();

    private Minions() { }

    /** @return o minion e o nível escritos no título do menu dele, ou nulo */
    public static Setup titled(String title) {
        Matcher m = TITLE.matcher(title);
        if (!m.matches() || !kinds().containsKey(m.group(1))) return null;
        int tier = Roman.of(m.group(2));
        return tier < 1 || tier > kinds().get(m.group(1)).speeds.length ? null : new Setup(m.group(1), tier, List.of(), 0);
    }

    /** O tempo entre ações escrito na descrição; zero se ela não diz. */
    public static double seconds(List<String> lore) {
        for (String line : lore) {
            Matcher m = TIME.matcher(line.strip());
            if (m.find()) return Digits.real(m.group(1).replace(",", ""));
        }
        return 0;
    }

    public static boolean part(String id) {
        kinds();
        return PARTS.containsKey(id);
    }

    /**
     * @param sell por quanto se vende um item
     * @param buy  quanto custa comprar um
     * @return nulo se o minion não é conhecido
     */
    public static Yield perDay(Setup s, ToDoubleFunction<String> sell, ToDoubleFunction<String> buy) {
        Kind kind = kinds().get(s.kind);
        if (kind == null || s.tier < 1 || s.tier > kind.speeds.length) return null;
        double faster = 0;
        double times = 1;
        double fuel = 0;
        for (String id : s.parts) {
            Part p = PARTS.get(id);
            if (p == null) continue;
            faster += p.speed + (id.equals("EVERBURNING_FLAME") && kind.combat ? 5 : 0);
            times *= p.times;
            if (p.lasts > 0) fuel += DAY / p.lasts * buy.applyAsDouble(id);
        }
        double plain = kind.speeds[s.tier - 1];
        double seconds = s.seconds > 0 && s.seconds < plain * 0.995 ? s.seconds : plain / (1 + faster / 100);
        double harvests = DAY / seconds / (kind.harvests ? 1 : 2);
        Map<String, Double> raw = new LinkedHashMap<>();
        for (var d : kind.drops.entrySet()) drop(raw, s.parts, d.getKey(), d.getValue() * harvests * times);
        for (String id : s.parts) {
            Part p = PARTS.get(id);
            if (p == null) continue;
            p.adds.forEach((item, n) -> drop(raw, s.parts, item, n * harvests));
            p.timed.forEach((item, every) -> raw.merge(item, DAY / every, Double::sum));
        }
        boolean top = s.parts.contains("SUPER_COMPACTOR_3000") || s.parts.contains("DWARVEN_COMPACTOR");
        boolean blocks = s.parts.contains("COMPACTOR");
        Map<String, Double> items = new LinkedHashMap<>();
        raw.forEach((item, n) -> {
            String now = item;
            double left = n;
            for (Pack p; (p = top ? SUPER.get(now) : blocks ? BLOCKS.get(now) : null) != null; now = p.makes) left /= p.per;
            items.merge(now, left, Double::sum);
        });
        double coins = 0;
        double slots = 0;
        for (var e : items.entrySet()) {
            coins += e.getValue() * sell.applyAsDouble(e.getKey());
            slots += e.getValue() / STACK;
        }
        int room = s.tier <= kind.slots.length ? kind.slots[s.tier - 1] : SLOTS[s.tier - 1];
        return new Yield(items, coins, fuel, slots <= 0 ? 0 : room / slots);
    }

    /** O mesmo minion um nível acima, com tudo o que está nele; nulo se já é o último. */
    public static Setup up(Setup s) {
        Kind kind = kinds().get(s.kind);
        if (kind == null || s.tier < 1 || s.tier >= kind.speeds.length) return null;
        return new Setup(s.kind, s.tier + 1, s.parts, s.seconds * kind.speeds[s.tier] / kind.speeds[s.tier - 1]);
    }

    /** O que falta juntar para subir para este nível, sem contar o minion que já existe; vazio quando ele não se fabrica. */
    public static List<Recipes.Part> materials(List<Recipes.Way> ways) {
        for (Recipes.Way way : ways) {
            if (way.kind() == 'C' && way.parts().stream().anyMatch(p -> p.id().contains("_GENERATOR_"))) return way.parts().stream().filter(p -> !p.id().contains("_GENERATOR_")).toList();
        }
        return List.of();
    }

    /** Põe um item na conta, com o que as melhorias trocam e com o que elas espalham. */
    private static void drop(Map<String, Double> to, List<String> parts, String item, double n) {
        for (String id : parts) {
            Part p = PARTS.get(id);
            if (p != null) p.spreads.forEach((extra, rate) -> to.merge(extra, n * rate, Double::sum));
        }
        for (String id : parts) {
            Map<String, Double> swap = PARTS.containsKey(id) ? PARTS.get(id).swaps.get(item) : null;
            if (swap == null) continue;
            swap.forEach((other, each) -> to.merge(other, n * each, Double::sum));
            return;
        }
        to.merge(item, n, Double::sum);
    }

    private static synchronized Map<String, Kind> kinds() {
        if (!KINDS.isEmpty()) return KINDS;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Minions.class.getResourceAsStream("/assets/paivapack/dados/minions.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] p = line.split("\\|", -1);
                switch (p[0]) {
                    case "M" -> KINDS.put(p[1], new Kind(java.util.Arrays.stream(p[2].split(",")).mapToDouble(Double::parseDouble).toArray(), amounts(p[3]), p[4].contains("h"),
                            p[4].contains("c"), p[5].isEmpty() ? new int[0] : java.util.Arrays.stream(p[5].split(",")).mapToInt(Integer::parseInt).toArray()));
                    case "U" -> {
                        Map<String, Map<String, Double>> swaps = new HashMap<>();
                        for (String s : p[7].split(";")) if (!s.isEmpty()) swaps.put(s.substring(0, s.indexOf('>')), amounts(s.substring(s.indexOf('>') + 1)));
                        PARTS.put(p[1], new Part(Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4]), amounts(p[5]), amounts(p[6]), swaps, amounts(p[8])));
                    }
                    case "P" -> SUPER.put(p[1], new Pack(p[2], Double.parseDouble(p[3])));
                    case "B" -> BLOCKS.put(p[1], new Pack(p[2], Double.parseDouble(p[3])));
                    default -> { }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return KINDS;
    }

    private static Map<String, Double> amounts(String text) {
        Map<String, Double> all = new LinkedHashMap<>();
        for (String s : text.split(",")) if (!s.isEmpty()) all.put(s.substring(0, s.lastIndexOf('=')), Double.parseDouble(s.substring(s.lastIndexOf('=') + 1)));
        return all;
    }
}
