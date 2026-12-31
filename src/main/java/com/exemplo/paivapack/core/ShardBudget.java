package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.ToLongFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A melhor compra de níveis que cabe em um orçamento: maior ganho, depois menor gasto, depois menos passos. */
public final class ShardBudget {
    /** Um atributo indo de um nível a outro. @param cost em coins, arredondado para cima; -1 quando não há como conseguir */
    public record Choice(String id, int from, int to, long need, double gain, long cost) {
        public boolean possible() { return cost >= 0; }
    }

    /** @param proven nenhuma outra combinação destas escolhas dá mais ganho pelo mesmo orçamento */
    public record Cart(List<Choice> picks, long spent, double gain, boolean proven) { }

    private record Node(Node before, Choice pick, long cost, double gain, int steps) { }

    private record Try(Cart cart, Set<Choice> banned) { }

    private static final int WIDE = 20_000;
    private static final int TRIES = 40;
    private static final double SAME = 1e-9;
    private static final long MOST = 1_000_000_000_000L;
    private static final Pattern AMOUNT = Pattern.compile("(\\d{1,13})(?:[.,](\\d{1,2}))?([kmb])", Pattern.CASE_INSENSITIVE);
    private static final Pattern WHOLE = Pattern.compile("\\d{1,13}|\\d{1,3}(?:\\.\\d{3})+|\\d{1,3}(?:,\\d{3})+");

    private ShardBudget() { }

    /** "500k", "10m", "1,5m", "1b" ou o número inteiro. @return -1 quando não dá para ter certeza do valor */
    public static long read(String text) {
        String s = text.strip().toLowerCase(java.util.Locale.ROOT).replaceFirst("\\s*coins?$", "").replace(" ", "");
        Matcher m = AMOUNT.matcher(s);
        if (m.matches()) {
            long unit = switch (m.group(3).toLowerCase(java.util.Locale.ROOT)) { case "k" -> 1_000; case "m" -> 1_000_000; default -> 1_000_000_000; };
            double value = Double.parseDouble(m.group(1) + "." + (m.group(2) == null ? "0" : m.group(2))) * unit;
            return value > MOST ? -1 : Math.round(value);
        }
        if (!WHOLE.matcher(s).matches()) return -1;
        long value = Long.parseLong(s.replaceAll("[.,]", ""));
        return value > MOST ? -1 : value;
    }

    /**
     * @param groups as escolhas de cada atributo; no máximo uma de cada entra
     * @param real   o custo do carrinho inteiro, na ordem de fazer: dois passos podem precisar do mesmo shard; -1 se não dá
     * @param apart  nenhuma escolha usa o que outra também usaria
     */
    public static Cart best(List<List<Choice>> groups, long budget, ToLongFunction<List<Choice>> real, boolean apart) {
        PriorityQueue<Try> open = new PriorityQueue<>((a, b) -> better(a.cart, b.cart));
        boolean[] cut = new boolean[1];
        open.add(new Try(solve(groups, budget, Set.of(), cut), Set.of()));
        Set<Set<Choice>> seen = new HashSet<>();
        for (int i = 0; i < TRIES && !open.isEmpty(); i++) {
            Try now = open.poll();
            long cost = now.cart.picks.isEmpty() ? 0 : real.applyAsLong(now.cart.picks);
            if (cost >= 0 && cost <= budget) return new Cart(now.cart.picks, cost, now.cart.gain, apart && !cut[0]);
            // Juntas elas não cabem: qualquer outra resposta deixa de fora pelo menos uma destas
            for (Choice c : now.cart.picks) {
                Set<Choice> banned = new HashSet<>(now.banned);
                banned.add(c);
                if (seen.add(banned)) open.add(new Try(solve(groups, budget, banned, cut), banned));
            }
        }
        // Sem achar uma que caiba junto, a melhor sozinha sempre serve
        Choice alone = groups.stream().flatMap(List::stream).filter(c -> c.possible() && c.gain > 0 && c.cost <= budget)
                .max(Comparator.comparingDouble(Choice::gain).thenComparing(Comparator.comparingLong(Choice::cost).reversed())).orElse(null);
        return alone == null ? new Cart(List.of(), 0, 0, false) : new Cart(List.of(alone), alone.cost, alone.gain, false);
    }

    private static int better(Cart a, Cart b) {
        if (Math.abs(a.gain - b.gain) > SAME) return a.gain > b.gain ? -1 : 1;
        return a.spent != b.spent ? Long.compare(a.spent, b.spent) : Integer.compare(a.picks.size(), b.picks.size());
    }

    private static Cart solve(List<List<Choice>> groups, long budget, Set<Choice> banned, boolean[] cut) {
        List<Node> front = List.of(new Node(null, null, 0, 0, 0));
        for (List<Choice> group : groups) {
            List<Node> next = new ArrayList<>(front);
            for (Choice c : group) {
                if (!c.possible() || c.gain <= 0 || c.cost > budget || banned.contains(c)) continue;
                for (Node n : front) if (n.cost + c.cost <= budget) next.add(new Node(n, c, n.cost + c.cost, n.gain + c.gain, n.steps + 1));
            }
            next.sort(Comparator.comparingLong(Node::cost).thenComparing(Comparator.comparingDouble(Node::gain).reversed()).thenComparingInt(Node::steps));
            List<Node> kept = new ArrayList<>();
            double top = -1;
            for (Node n : next) {
                if (n.gain <= top + SAME) continue; // já existe uma que dá o mesmo por menos
                kept.add(n);
                top = n.gain;
            }
            if (kept.size() > WIDE) {
                cut[0] = true;
                List<Node> some = new ArrayList<>();
                for (int i = 0; i < WIDE; i++) some.add(kept.get((int) ((long) i * (kept.size() - 1) / (WIDE - 1))));
                kept = some;
            }
            front = kept;
        }
        Node best = front.getLast();
        List<Choice> picks = new ArrayList<>();
        for (Node n = best; n.pick != null; n = n.before) picks.addFirst(n.pick);
        return new Cart(picks, best.cost, best.gain, false);
    }

    /** Quanto custa cada ponto de ganho. */
    public static double each(Choice c) { return c.gain <= 0 ? Double.POSITIVE_INFINITY : c.cost / c.gain; }
}
