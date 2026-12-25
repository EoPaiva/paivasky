package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToDoubleFunction;

/**
 * O que comprar para revender. O tempo é o do mercado inteiro: vale para quem fica com o melhor preço, então é um teto, não uma promessa.
 */
public final class Flips {
    public enum Kind { ORDER, CRAFT, BOOK, NPC, SHOP, KAT }

    /** INFLATED: bem acima da média de três dias. FALLING: bem abaixo. SLOW: menos de um por hora. WIDE: a diferença é grande demais para durar. */
    public enum Risk { INFLATED, FALLING, SLOW, WIDE }

    public record Part(String id, double amount, double each) { }

    /**
     * @param buyAt o preço a digitar na ordem de compra; zero quando se compra na hora ou são várias peças
     * @param sellAt o preço a digitar na oferta de venda, ou o que o NPC paga
     * @param cost quanto custa cada um  @param back quanto volta de cada um, sem a taxa  @param amount quantos cabem nesse tempo e nesse dinheiro
     * @param hours quanto a rodada inteira demora
     */
    public record Flip(Kind kind, String id, double buyAt, double sellAt, double cost, double back, long amount, double hours, List<Part> parts, Set<Risk> risks) {
        public double each() { return back - cost; }

        public double profit() { return each() * amount; }

        public double invest() { return cost * amount; }

        public double hourly() { return profit() / hours; }

        public double margin() { return each() / cost; }

        public boolean steady() { return !risks.contains(Risk.INFLATED) && !risks.contains(Risk.WIDE) && !risks.contains(Risk.FALLING); }
    }

    /** @param budget quanto dá para gastar  @param turn quantas horas uma rodada pode demorar  @param tax de 0 a 1  @param fast comprar na hora */
    public record Want(double budget, double turn, double tax, boolean fast) { }

    /** O mais que cabe em uma ordem. */
    static final long ORDER = 71_680;
    /** Livros não empilham. */
    static final long BOOKS = 256;
    /** O que uma loja de NPC vende do mesmo item por dia. */
    static final long SHOP = 640;
    /** Abrir os menus, digitar e pegar: nenhuma rodada sai em menos que isto. */
    static final double HANDS = 3 / 60.0;
    /** Comprar o pet, ir até a Kat, voltar para buscar e pôr à venda. */
    static final double ERRAND = 0.5;
    private static final double HIGH = 1.3;
    private static final double LOW = 0.8;
    private static final String BOOK = "ENCHANTMENT_";
    /** Encantamentos em que dois livros iguais viram um do nível seguinte. Os da mesa de encantar ficam fora: quase nunca compensam. */
    private static final Set<String> JOINS = Set.of("HARDENED_MANA", "FEROCIOUS_MANA", "STRONG_MANA", "MANA_VAMPIRE", "OVERLOAD", "SMARTY_PANTS", "REJUVENATE",
            "GREEN_THUMB", "PESTERMINATOR", "REFLECTION", "BIG_BRAIN", "SMALL_BRAIN", "VICIOUS", "COUNTER_STRIKE", "TRANSYLVANIAN");

    private Flips() { }

    /** @param raw quanto custa fabricar, com os preços de quem compra na hora ou por ordem  @param npc quanto o NPC paga */
    public static List<Flip> find(Kind kind, Prices prices, RawCost raw, Map<String, List<Recipes.Way>> ways, ToDoubleFunction<String> npc, Want want) {
        List<Flip> all = new ArrayList<>();
        switch (kind) {
            case ORDER -> { for (String id : prices.products()) add(all, order(id, prices, want)); }
            case CRAFT -> { for (String id : prices.products()) if (ways.containsKey(id)) add(all, craft(id, prices, raw, want)); }
            case BOOK -> books(all, prices, want);
            case NPC -> { for (String id : prices.products()) add(all, npc(id, prices, npc.applyAsDouble(id), want)); }
            case KAT -> { for (Kat.Step step : Kat.all()) add(all, kat(step, prices, want)); }
            case SHOP -> { for (String id : prices.products()) add(all, shop(id, prices, ways.getOrDefault(id, List.of()), want)); }
        }
        all.sort(Comparator.comparingDouble(f -> -f.hourly()));
        return all;
    }

    private static void add(List<Flip> all, Flip flip) {
        if (flip != null && flip.amount >= 1 && flip.each() > 0) all.add(flip);
    }

    private static long most(String id) { return id.startsWith(BOOK) ? BOOKS : ORDER; }

    private static double wait(double perHour) { return perHour > 0 ? 1 / perHour : Double.POSITIVE_INFINITY; }

    /** @param each quantas horas cada unidade demora */
    private static Flip make(Kind kind, String id, double buyAt, double sellAt, double cost, double back, double each, double most, List<Part> parts, Set<Risk> risks, Want want) {
        if (cost <= 0 || back <= cost || each == Double.POSITIVE_INFINITY) return null;
        long amount = (long) Math.floor(Math.min(Math.min(want.turn / Math.max(each, 1e-12), want.budget / cost), most) + 1e-9);
        return new Flip(kind, id, buyAt, sellAt, cost, back, amount, Math.max(HANDS, amount * each), parts, risks);
    }

    static Flip order(String id, Prices prices, Want want) {
        double bid = prices.bid(id);
        double ask = prices.ask(id);
        if (bid <= 0 || ask <= 0) return null;
        double buy = tidy(bid + Prices.STEP);
        double sell = tidy(ask - Prices.STEP);
        double each = wait(prices.soldPerHour(id)) + wait(prices.boughtPerHour(id));
        return make(Kind.ORDER, id, buy, sell, buy, sell * (1 - want.tax), each, most(id), List.of(), risks(id, prices, buy, sell), want);
    }

    static Flip craft(String id, Prices prices, RawCost raw, Want want) {
        RawCost.Cost cost = raw.of(id);
        double ask = prices.ask(id);
        if (cost == null || cost.unknown() > 0 || ask <= 0) return null;
        double slowest = 0;
        double most = most(id);
        List<Part> parts = new ArrayList<>();
        for (RawCost.Part p : cost.parts()) {
            if (!p.id().equals(Recipes.COIN) && !prices.bazaar(p.id())) return null; // peça de leilão não vem em quantidade
            if (!want.fast && !p.id().equals(Recipes.COIN)) slowest = Math.max(slowest, p.amount() * wait(prices.soldPerHour(p.id())));
            if (!p.id().equals(Recipes.COIN)) most = Math.min(most, most(p.id()) / p.amount()); // cada peça cabe em uma ordem
            parts.add(new Part(p.id(), p.amount(), p.coins() / p.amount()));
        }
        double sell = tidy(ask - Prices.STEP);
        Flip flip = make(Kind.CRAFT, id, 0, sell, cost.coins(), sell * (1 - want.tax), slowest + wait(prices.boughtPerHour(id)), most, parts, risks(id, prices, cost.coins(), sell), want);
        if (flip == null || !want.fast || flip.amount < 2) return flip;
        Flip best = null;
        for (long amount = flip.amount; amount > 0; amount /= 2) { // comprando na hora, as últimas peças saem mais caras: às vezes menos rende mais
            RawCost.Cost all = raw.of(id, amount);
            Flip now = all == null || all.unknown() > 0 ? null : new Flip(Kind.CRAFT, id, 0, sell, all.coins() / amount, flip.back, amount,
                    Math.max(HANDS, flip.hours * amount / flip.amount), parts, flip.risks);
            if (now != null && (best == null || now.profit() > best.profit())) best = now;
        }
        return best;
    }

    private static boolean joins(String enchant) {
        return enchant.startsWith("ULTIMATE_") && !enchant.equals("ULTIMATE_ONE_FOR_ALL") || enchant.startsWith("TURBO_") || JOINS.contains(enchant);
    }

    private static void books(List<Flip> all, Prices prices, Want want) {
        Map<String, TreeSet<Integer>> levels = new HashMap<>();
        for (String id : prices.products()) {
            int cut = id.lastIndexOf('_');
            if (!id.startsWith(BOOK) || cut < BOOK.length() || !joins(id.substring(BOOK.length(), cut))) continue;
            levels.computeIfAbsent(id.substring(0, cut), k -> new TreeSet<>()).add(Digits.whole(id.substring(cut + 1)));
        }
        levels.forEach((name, has) -> {
            for (int to : has) {
                Flip best = null;
                for (int from : has.headSet(to)) {
                    Flip now = book(name + "_" + from, name + "_" + to, 1L << to - from, prices, want);
                    if (now != null && now.amount > 0 && (best == null || now.hourly() > best.hourly())) best = now;
                }
                add(all, best);
            }
        });
    }

    private static Flip book(String from, String to, long need, Prices prices, Want want) {
        double each = want.fast ? prices.ask(from) : prices.bid(from) <= 0 ? 0 : tidy(prices.bid(from) + Prices.STEP);
        double ask = prices.ask(to);
        if (each <= 0 || ask <= 0) return null;
        double sell = tidy(ask - Prices.STEP);
        double time = (want.fast ? 0 : need * wait(prices.soldPerHour(from))) + wait(prices.boughtPerHour(to));
        return make(Kind.BOOK, to, want.fast ? 0 : each, sell, each * need, sell * (1 - want.tax), time, (double) BOOKS / need, List.of(new Part(from, need, each)),
                risks(to, prices, each * need, sell), want);
    }

    static Flip npc(String id, Prices prices, double pays, Want want) {
        if (pays <= 0) return null;
        if (!want.fast) {
            double bid = prices.bid(id);
            double buy = tidy(bid + Prices.STEP);
            return bid <= 0 ? null : make(Kind.NPC, id, buy, pays, buy, pays, wait(prices.soldPerHour(id)), most(id), List.of(), Set.of(), want);
        }
        double[] cheap = prices.upTo(id, pays - Prices.STEP);
        return cheap[0] < 1 ? null : make(Kind.NPC, id, 0, pays, cheap[1] / cheap[0], pays, 0, Math.min(cheap[0], ORDER), List.of(), Set.of(), want);
    }

    static Flip shop(String id, Prices prices, List<Recipes.Way> ways, Want want) {
        double coins = Double.POSITIVE_INFINITY;
        for (Recipes.Way way : ways) {
            if (way.kind() == 'N' && way.parts().stream().allMatch(p -> p.id().equals(Recipes.COIN))) {
                coins = Math.min(coins, way.parts().stream().mapToDouble(Recipes.Part::amount).sum() / way.makes());
            }
        }
        double ask = prices.ask(id);
        if (coins == Double.POSITIVE_INFINITY || ask <= 0) return null;
        double sell = tidy(ask - Prices.STEP);
        return make(Kind.SHOP, id, coins, sell, coins, sell * (1 - want.tax), wait(prices.boughtPerHour(id)), SHOP, List.of(), risks(id, prices, coins, sell), want);
    }

    /** Um pet de cada vez: ela só cuida de um. Sem venda nos últimos três dias não há preço em que confiar. */
    static Flip kat(Kat.Step step, Prices prices, Want want) {
        double pet = prices.buy(step.from());
        double asked = prices.of(step.to());
        double usual = prices.average(step.to());
        if (pet <= 0 || asked <= 0 || usual <= 0) return null;
        List<Part> parts = new ArrayList<>(List.of(new Part(step.from(), 1, pet)));
        double cost = pet + step.coins();
        for (Recipes.Part p : step.items()) {
            double each = prices.buy(p.id());
            if (each <= 0) return null;
            cost += each * p.amount();
            parts.add(new Part(p.id(), p.amount(), each));
        }
        parts.add(new Part(Recipes.COIN, step.coins(), 1));
        if (cost > want.budget) return null;
        double sell = BinPrice.under(Math.min(asked, usual)); // um leilão sozinho pode pedir qualquer preço
        Set<Risk> risks = asked < usual * LOW ? Set.of(Risk.FALLING) : Set.of();
        return new Flip(Kind.KAT, step.to(), 0, sell, cost, BinPrice.left(sell, false), 1, step.seconds() / 3600.0 + ERRAND, List.copyOf(parts), risks);
    }

    private static Set<Risk> risks(String id, Prices prices, double buy, double sell) {
        Set<Risk> all = new java.util.HashSet<>();
        double usual = prices.average(id);
        if (usual > 0 && sell > usual * HIGH) all.add(Risk.INFLATED);
        if (usual > 0 && sell < usual * LOW) all.add(Risk.FALLING);
        if (prices.boughtPerHour(id) < 1) all.add(Risk.SLOW);
        if (sell > buy * 3) all.add(Risk.WIDE);
        return Set.copyOf(all);
    }

    /** O Bazar só aceita uma casa depois da vírgula. */
    public static double tidy(double coins) { return Math.round(coins * 10) / 10.0; }
}
