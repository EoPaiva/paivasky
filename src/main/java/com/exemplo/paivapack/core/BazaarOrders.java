package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As ordens que o jogador tem no Bazar: o chat conta as novas, e o menu das ordens corrige tudo. */
public final class BazaarOrders {
    /** TOP: na frente. TIED: empatada com outras. BEATEN: alguém passou. READY: tem o que pegar. NEWER: o preço que temos é de antes dela. */
    public enum Standing { TOP, TIED, BEATEN, READY, NEWER }

    /** @param price o preço de cada um  @param filled de 0 a 100  @param since quando apareceu, em milissegundos */
    public record Order(boolean sell, String id, long amount, double price, int filled, long since) {
        /** A mesma ordem, não importa quanto dela já saiu. */
        public Order fresh() { return with(0); }

        Order with(int part) { return new Order(sell, id, amount, price, part, since); }

        public double left() { return amount * (100 - filled) / 100.0; }

        boolean same(Order o) { return sell == o.sell && id.equals(o.id) && amount == o.amount && Math.abs(price - o.price) < 0.06; }
    }

    /** O que uma mensagem mudou. @param cost quanto custou cada um dos que viraram oferta de venda sem passar pela mão */
    public record News(What what, Order order, double cost) { }

    public enum What { PLACED, FILLED, FLIPPED }

    private static final Pattern PLACED = Pattern.compile("\\[Bazaar] (Buy Order|Sell Offer) Setup! ([\\d,]+)x (.+) for ([\\d,.]+) coins\\.?");
    private static final Pattern FILLED = Pattern.compile("\\[Bazaar] Your (Buy Order|Sell Offer) for ([\\d,]+)x (.+) was filled!.*");
    private static final Pattern FLIPPED = Pattern.compile("\\[Bazaar] Order Flipped! ([\\d,]+)x (.+) for ([\\d,.]+) coins of total expected profit\\.?");
    private static final Pattern AMOUNT = Pattern.compile("(?:Order|Offer) amount: ([\\d,]+)x?");
    private static final String KEY = "bz.ordem.";

    private final List<Order> orders = new ArrayList<>();
    private boolean changed;

    public List<Order> all() { return List.copyOf(orders); }

    /** @param ids do nome para o código do item; nulo se não conhece  @param tax a taxa de quem vende */
    public News chat(String line, java.util.function.UnaryOperator<String> ids, double tax, long now) {
        Matcher m = PLACED.matcher(line);
        if (m.matches()) {
            String id = ids.apply(m.group(3));
            if (id == null) return null;
            boolean sell = m.group(1).equals("Sell Offer");
            long amount = Digits.large(m.group(2));
            if (amount <= 0) return null;
            double each = Digits.real(m.group(4)) / amount;
            Order o = new Order(sell, id, amount, Flips.tidy(each), 0, now); // o total é preço vezes quantidade, antes da taxa
            put(o);
            return new News(What.PLACED, o, 0);
        }
        m = FILLED.matcher(line);
        if (m.matches()) {
            String id = ids.apply(m.group(3));
            Order o = find(m.group(1).equals("Sell Offer"), id, Digits.large(m.group(2)));
            if (o == null) return id == null ? null : new News(What.FILLED, new Order(m.group(1).equals("Sell Offer"), id, Digits.large(m.group(2)), 0, 100, now), 0);
            Order full = o.with(100);
            orders.set(orders.indexOf(o), full);
            changed = true;
            return new News(What.FILLED, full, 0);
        }
        m = FLIPPED.matcher(line);
        if (m.matches()) {
            String id = ids.apply(m.group(2));
            long amount = Digits.large(m.group(1));
            if (id == null || amount <= 0) return null;
            Order bought = orders.stream().filter(o -> !o.sell && o.id.equals(id)).max(Comparator.comparingInt(Order::filled)).orElse(null);
            double cost = bought == null ? 0 : bought.price;
            if (bought != null) orders.remove(bought);
            double sold = cost == 0 ? 0 : Flips.tidy((cost + Digits.real(m.group(3)) / amount) / (1 - tax));
            Order o = new Order(true, id, amount, sold, 0, now);
            if (sold > 0) put(o);
            return new News(What.FLIPPED, o, cost);
        }
        return null;
    }

    private void put(Order o) {
        orders.add(o);
        changed = true;
    }

    private Order find(boolean sell, String id, long amount) {
        Order near = null;
        for (Order o : orders) {
            if (o.sell != sell || !o.id.equals(id) || o.filled >= 100) continue;
            if (o.amount == amount) return o;
            near = o;
        }
        return near;
    }

    /** O menu das ordens está aberto: ele vale mais que o chat. */
    public void sync(List<Order> seen) {
        List<Order> now = new ArrayList<>();
        for (Order s : seen) {
            Order old = orders.stream().filter(o -> o.same(s) && now.stream().noneMatch(n -> n.since == o.since && n.same(o))).findFirst().orElse(null);
            now.add(old == null ? s : new Order(s.sell, s.id, s.amount, s.price, s.filled, old.since));
        }
        if (now.equals(orders)) return;
        orders.clear();
        orders.addAll(now);
        changed = true;
    }

    /** Uma ordem como o menu mostra, ou nulo. */
    public static Order read(String id, String name, List<String> lore, long now) {
        MenuText.Order o = MenuText.order(name, lore);
        if (o == null || id == null || o.price() <= 0) return null;
        long amount = 0;
        for (String line : lore) {
            Matcher m = AMOUNT.matcher(line.strip());
            if (m.matches()) amount = Digits.large(m.group(1));
        }
        return amount <= 0 ? null : new Order(o.sell(), id, amount, o.price(), Math.clamp(o.filled(), 0, 100), now);
    }

    /** @param at de quando são os preços */
    public static Standing standing(Order o, Prices prices, long at) {
        if (o.filled >= 100) return Standing.READY;
        double best = o.sell ? prices.ask(o.id) : prices.bid(o.id);
        if (best <= 0 || at < o.since) return Standing.NEWER;
        if (o.sell ? best < o.price - Prices.STEP / 2 : best > o.price + Prices.STEP / 2) return Standing.BEATEN;
        return Math.abs(best - o.price) < Prices.STEP / 2 && prices.crowd(o.id, o.sell) > 1 ? Standing.TIED : Standing.TOP;
    }

    /** Quantas horas até acabar, contando quem está na frente. Infinito se nada anda. */
    public static double hours(Order o, Prices prices) {
        double flow = o.sell ? prices.boughtPerHour(o.id) : prices.soldPerHour(o.id);
        return flow <= 0 ? Double.POSITIVE_INFINITY : (prices.ahead(o.id, o.sell, o.price) + o.left()) / flow;
    }

    /** As anotações só guardam números, então o código do item vai no nome. */
    public void save(Notebook book) {
        if (!changed) return;
        changed = false;
        for (String old : List.copyOf(book.under(KEY).keySet())) book.remove(KEY + old);
        int n = 0;
        for (Order o : orders) {
            String key = KEY + n++ + "." + (o.sell ? "v" : "c") + "." + o.id + ".";
            book.set(key + "quantos", o.amount);
            book.set(key + "preco", Math.round(o.price * 10));
            book.set(key + "feito", o.filled);
            book.set(key + "desde", o.since);
        }
    }

    public void load(Notebook book) {
        orders.clear();
        changed = false;
        for (String key : book.under(KEY).keySet()) {
            if (!key.endsWith(".quantos")) continue;
            String base = key.substring(0, key.length() - "quantos".length());
            String[] part = base.split("\\.", 3);
            if (part.length < 3) continue;
            String at = KEY + base;
            orders.add(new Order(part[1].equals("v"), part[2].substring(0, part[2].length() - 1), book.get(at + "quantos"), book.get(at + "preco") / 10.0,
                    (int) book.get(at + "feito"), book.get(at + "desde")));
        }
        orders.sort(Comparator.comparingLong(Order::since));
    }
}
