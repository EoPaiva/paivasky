package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quanto custa fabricar um item do zero, agora. Cada peça é comprada ou fabricada, o que sair mais barato, e o Bazar é pago oferta por oferta,
 * na quantidade que a receita pede.
 */
public final class RawCost {
    private static final double NEVER = Double.POSITIVE_INFINITY;
    private static final int ROUNDS = 30;
    /** O Bazar não aceita mais que isto em uma ordem; acima disso ninguém compra o material solto. */
    private static final double ORDER = 71_680;

    /** @param coins zero se ninguém vende */
    public record Part(String id, double amount, double coins) { }

    /** @param unknown quantas peças não têm preço  @param parts o que comprar, do mais caro para o mais barato */
    public record Cost(double coins, List<Part> parts, int unknown, boolean forge) { }

    private final Map<String, List<Recipes.Way>> ways;
    private final Prices prices;
    /** O mais barato entre comprar e fabricar uma unidade. */
    private final Map<String, Double> least = new HashMap<>();

    public RawCost(Map<String, List<Recipes.Way>> ways, Prices prices) {
        this.ways = ways;
        this.prices = prices;
        boolean changed = true;
        for (int i = 0; i < ROUNDS && changed; i++) { // cada volta leva o preço das peças um passo adiante
            changed = false;
            for (var item : ways.entrySet()) {
                double made = made(item.getKey());
                if (made < least(item.getKey()) * (1 - 1e-9)) {
                    least.put(item.getKey(), made);
                    changed = true;
                }
            }
        }
    }

    public Cost of(String id) { return of(id, 1); }

    /** @return nulo se o item não se fabrica, ou se nenhuma peça tem preço */
    public Cost of(String id, double amount) {
        Recipes.Way best = null;
        for (Recipes.Way way : ways.getOrDefault(id, List.of())) {
            if (way.kind() != 'N' && (best == null || order(way) < order(best))) best = way;
        }
        if (best == null) return null;
        Map<String, Double> need = new LinkedHashMap<>();
        Set<String> path = new HashSet<>(Set.of(id));
        double times = batches(amount, best);
        double share = amount / (times * best.makes()); // o que sobra de uma receita que faz vários não entra na conta
        for (Recipes.Part part : best.parts()) take(part.id(), part.amount() * times, need, path);
        List<Part> parts = new ArrayList<>();
        double coins = 0;
        int unknown = 0;
        for (var e : need.entrySet()) {
            double price = buy(e.getKey(), e.getValue());
            if (price == NEVER) {
                price = 0;
                unknown++;
            }
            coins += price;
            parts.add(new Part(e.getKey(), e.getValue() * share, price * share));
        }
        if (coins <= 0) return null;
        parts.sort(Comparator.comparingDouble(p -> -p.coins()));
        return new Cost(coins * share, parts, unknown, best.kind() == 'F');
    }

    /** A receita com menos peças sem preço vem primeiro, e entre iguais a mais barata. */
    private double order(Recipes.Way way) {
        double sum = 0;
        for (Recipes.Part part : way.parts()) sum += least(part.id()) == NEVER ? 1e15 : least(part.id()) * part.amount();
        return sum / way.makes();
    }

    private void take(String id, double amount, Map<String, Double> need, Set<String> path) {
        double buy = buy(id, amount);
        Recipes.Way best = null;
        double cost = buy;
        for (Recipes.Way way : path.contains(id) ? List.<Recipes.Way>of() : ways.getOrDefault(id, List.of())) {
            double sum = unit(way) * way.makes() * batches(amount, way);
            if (sum < cost && (buy == NEVER || way.parts().stream().allMatch(p -> p.id().equals(Recipes.COIN) || p.amount() * batches(amount, way) <= ORDER))) {
                cost = sum;
                best = way;
            }
        }
        if (best == null) {
            need.merge(id, amount, Double::sum);
            return;
        }
        path.add(id);
        for (Recipes.Part part : best.parts()) take(part.id(), part.amount() * batches(amount, best), need, path);
        path.remove(id);
    }

    private static double batches(double amount, Recipes.Way way) { return Math.ceil(amount / way.makes() - 1e-9); }

    private double made(String id) {
        double best = NEVER;
        for (Recipes.Way way : ways.getOrDefault(id, List.of())) best = Math.min(best, unit(way));
        return best;
    }

    private double unit(Recipes.Way way) {
        double sum = 0;
        for (Recipes.Part part : way.parts()) sum += least(part.id()) * part.amount();
        return sum / way.makes();
    }

    private double least(String id) {
        Double known = least.get(id);
        if (known == null) least.put(id, known = buy(id, 1));
        return known;
    }

    private double buy(String id, double amount) {
        if (id.equals(Recipes.COIN)) return amount;
        double price = prices.buy(id, amount);
        return price > 0 ? price : NEVER;
    }
}
