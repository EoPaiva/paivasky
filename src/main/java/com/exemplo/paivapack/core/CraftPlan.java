package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** O que falta para fabricar um item, descontando o que o jogador já tem em cada etapa da receita. */
public final class CraftPlan {
    private static final int DEEPEST = 6;
    private static final int MOST = 200;

    /** @param depth 0 é um ingrediente direto; @param have quanto do que se precisa já existe; @param crafted se dá para abrir a receita dele */
    public record Step(String id, int depth, long need, long have, boolean crafted, boolean open) {
        public long missing() { return need - have; }
    }

    private final List<Step> steps = new ArrayList<>();
    private final Map<String, Long> missing = new LinkedHashMap<>();
    private boolean waiting;
    private boolean cut;
    private final Function<String, Cofl.Recipe> recipes;
    private final Map<String, Long> pool;
    private final Predicate<String> crafted;
    private final Predicate<String> open;

    private CraftPlan(Function<String, Cofl.Recipe> recipes, Map<String, Long> have, Predicate<String> crafted, Predicate<String> open) {
        this.recipes = recipes;
        this.pool = new HashMap<>(have);
        this.crafted = crafted;
        this.open = open;
    }

    /** @param recipes nulo enquanto a receita não chegou ou não existe; @param crafted o que tem receita; @param open quais ingredientes se fabricam em vez de comprar */
    public static CraftPlan of(String target, long amount, Function<String, Cofl.Recipe> recipes, Map<String, Long> have, Predicate<String> crafted, Predicate<String> open) {
        CraftPlan plan = new CraftPlan(recipes, have, crafted, open);
        Set<String> path = new HashSet<>();
        path.add(target);
        plan.waiting = !plan.parts(target, amount, 0, path);
        return plan;
    }

    private boolean parts(String id, long amount, int depth, Set<String> path) {
        Cofl.Recipe recipe = recipes.apply(id);
        if (recipe == null) return false;
        long times = Math.ceilDiv(amount, Math.max(1, recipe.makes()));
        recipe.total().forEach((part, count) -> visit(part, count * times, depth, path));
        return true;
    }

    private void visit(String id, long need, int depth, Set<String> path) {
        if (steps.size() >= MOST) {
            cut = true;
            return;
        }
        long have = Math.min(pool.getOrDefault(id, 0L), need);
        if (have > 0) pool.merge(id, -have, Long::sum);
        boolean can = crafted.test(id) && !path.contains(id) && depth < DEEPEST;
        boolean opened = can && open.test(id);
        int at = steps.size();
        steps.add(new Step(id, depth, need, have, can, opened));
        long left = need - have;
        if (left <= 0) return;
        if (opened && path.add(id)) {
            boolean known = parts(id, left, depth + 1, path);
            path.remove(id);
            if (known) return;
            steps.set(at, new Step(id, depth, need, have, can, false));
        }
        missing.merge(id, left, Long::sum);
    }

    public List<Step> steps() { return steps; }

    /** O que ainda é preciso comprar ou juntar. */
    public Map<String, Long> missing() { return missing; }

    /** A receita do próprio item ainda não chegou, ou não existe. */
    public boolean waiting() { return waiting; }

    /** A receita é grande demais e parou no meio: o que falta pode ser mais do que aparece. */
    public boolean cut() { return cut; }

    /** Quantas das coisas que faltam estão sem preço. */
    public int unpriced(ToDoubleFunction<String> price) { return (int) missing.keySet().stream().filter(id -> price.applyAsDouble(id) <= 0).count(); }

    public boolean ready() { return !waiting && !cut && missing.isEmpty(); }

    public double cost(ToDoubleFunction<String> price) {
        double all = 0;
        for (var e : missing.entrySet()) all += price.applyAsDouble(e.getKey()) * e.getValue();
        return all;
    }

    /** Quanto do valor já foi juntado, de 0 a 1. O que não tem preço conta como uma moeda. */
    public static double progress(CraftPlan now, CraftPlan fromNothing, ToDoubleFunction<String> price) {
        ToDoubleFunction<String> weight = id -> Math.max(1, price.applyAsDouble(id));
        double all = fromNothing.cost(weight);
        return now.waiting || all <= 0 ? 0 : Math.clamp(1 - now.cost(weight) / all, 0, now.cut ? 0.99 : 1);
    }
}
