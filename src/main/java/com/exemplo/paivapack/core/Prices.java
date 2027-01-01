package com.exemplo.paivapack.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Preços do Bazaar (venda na hora) e, para o resto, o menor preço do leilão. */
public final class Prices {
    /** Por quanto se vende na hora. */
    private final Map<String, Double> sell = new HashMap<>();
    /** Por quanto se compra na hora; no leilão é o mesmo preço. */
    private final Map<String, Double> buy = new HashMap<>();
    private final Set<String> bazaar = new HashSet<>();
    private final Map<String, Integer> levels = new HashMap<>();
    private final Map<String, Double> average = new HashMap<>();
    /** As ofertas de quem vende e de quem compra no Bazar. */
    private final Map<String, double[]> offers = new HashMap<>();
    private final Map<String, double[]> orders = new HashMap<>();

    /** Quantos itens trocam de mão por hora no Bazar: vendidos na hora e comprados na hora, na média da semana. */
    private final Map<String, double[]> flow = new HashMap<>();
    /** Quantas ordens dividem o melhor preço: de compra e de venda. */
    private final Map<String, double[]> crowd = new HashMap<>();

    /** Quantos por semana são comprados de quem anuncia, sem contar o que está à venda agora. */
    private final Map<String, Double> demand = new HashMap<>();
    private long updated;

    private static final double DEEP = 100_000;
    private static final double WEEK = 7 * 24;
    /** Menos que isto por dia, até um só demora. */
    private static final int FEW = 10;
    /** O menor passo de preço no Bazar. */
    public static final double STEP = 0.1;

    /** A taxa de quem não melhorou a conta com a Elizabeth. */
    static final double BAZAAR_FEE = 0.0125;

    private Prices() { }

    public static Prices parse(String bazaar, String auctions) { return parse(bazaar, auctions, "{}"); }

    /** @param averages a média de três dias do menor leilão e da compra no Bazar, por item */
    public static Prices parse(String bazaar, String auctions, String averages) {
        Prices all = new Prices();
        JsonParser.parseString(auctions).getAsJsonObject().entrySet().forEach(e -> {
            all.sell.put(e.getKey(), e.getValue().getAsDouble());
            all.buy.put(e.getKey(), e.getValue().getAsDouble());
        });
        try {
            JsonParser.parseString(averages).getAsJsonObject().entrySet().forEach(e -> all.average.put(e.getKey(), e.getValue().getAsDouble()));
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
            all.average.clear(); // sem a média, os preços de agora ainda servem
        }
        try (JsonReader in = new JsonReader(new StringReader(bazaar))) { // a lista é grande; lida aos poucos, não enche a memória
            in.beginObject();
            while (in.hasNext()) {
                String part = in.nextName();
                if (part.equals("lastUpdated")) {
                    all.updated = in.nextLong();
                    continue;
                }
                if (!part.equals("products")) {
                    in.skipValue();
                    continue;
                }
                in.beginObject();
                while (in.hasNext()) all.product(in.nextName(), in);
                in.endObject();
            }
            in.endObject();
        } catch (IOException e) {
            throw new JsonParseException(e);
        }
        return all;
    }

    private void product(String key, JsonReader in) throws IOException {
        double sells = 0;
        double buys = 0;
        double sold = 0;
        double bought = 0;
        double week = Double.NaN;
        double waiting = Double.NaN;
        in.beginObject();
        while (in.hasNext()) {
            switch (in.nextName()) {
                case "quick_status" -> {
                    in.beginObject();
                    while (in.hasNext()) {
                        switch (in.nextName()) {
                            case "sellPrice" -> sells = in.nextDouble();
                            case "buyPrice" -> buys = in.nextDouble();
                            case "sellMovingWeek" -> sold = in.nextDouble();
                            case "buyMovingWeek" -> week = bought = in.nextDouble();
                            case "buyVolume" -> waiting = in.nextDouble();
                            default -> in.skipValue();
                        }
                    }
                    in.endObject();
                }
                case "buy_summary" -> offers(offers, key, 1, in);
                case "sell_summary" -> offers(orders, key, 0, in);
                default -> in.skipValue();
            }
        }
        in.endObject();
        if (sells > 0 || buys > 0) bazaar.add(key);
        if (sold > 0 || bought > 0) flow.put(key, new double[] {sold / WEEK, bought / WEEK});
        if (!Double.isNaN(week - waiting)) demand.put(key, Math.max(0, week - waiting));
        if (sells > 0) sell.put(key, sells);
        if (sells > 0 || buys > 0) buy.put(key, buys > 0 ? buys : sells);
        int level = key.lastIndexOf('_');
        if (key.startsWith("ENCHANTMENT_") && key.substring(level + 1).matches("\\d{1,2}")) {
            levels.merge(key.substring("ENCHANTMENT_".length(), level), Digits.whole(key.substring(level + 1)), Math::max);
        }
    }

    /** Quantidade e preço, um depois do outro, da melhor oferta para a pior. Para quando já passa do que alguém compra de uma vez. */
    private void offers(Map<String, double[]> to, String key, int side, JsonReader in) throws IOException {
        double[] all = new double[8];
        int n = 0;
        double sum = 0;
        in.beginArray();
        while (in.hasNext()) {
            double amount = 0;
            double price = 0;
            double people = 0;
            in.beginObject();
            while (in.hasNext()) {
                switch (in.nextName()) {
                    case "amount" -> amount = in.nextDouble();
                    case "pricePerUnit" -> price = in.nextDouble();
                    case "orders" -> people = in.nextDouble();
                    default -> in.skipValue();
                }
            }
            in.endObject();
            if (n == 0) crowd.computeIfAbsent(key, k -> new double[2])[side] = people;
            if (sum >= DEEP) continue;
            if (n == all.length) all = Arrays.copyOf(all, n * 2);
            all[n++] = amount;
            all[n++] = price;
            sum += amount;
        }
        in.endArray();
        if (n > 0) to.put(key, Arrays.copyOf(all, n));
    }

    /**
     * O que sobra para quem vende.
     * @param wait no bazar, o preço de quem anuncia e espera, em vez de vender na hora
     * @param fees já sem as taxas do bazar e do leilão
     */
    public Prices kept(boolean wait, boolean fees) {
        Prices all = new Prices();
        all.buy.putAll(buy);
        all.bazaar.addAll(bazaar);
        all.levels.putAll(levels);
        all.average.putAll(average);
        all.offers.putAll(offers);
        sell.forEach((key, now) -> {
            boolean on = bazaar.contains(key);
            double price = on && wait ? buy.getOrDefault(key, now) : now;
            all.sell.put(key, !fees ? price : on ? price * (1 - BAZAAR_FEE) : BinPrice.left(price, false));
        });
        return all;
    }

    /** Por quanto se vende na hora. Zero se não houver preço. */
    public double of(String key) { return find(sell, key); }

    /** Por quanto se compra na hora. Zero se não houver preço. */
    public double buy(String key) { return find(buy, key); }

    /** Por quanto se compra essa quantidade agora, oferta por oferta. */
    public double buy(String key, double amount) { return walk(offers.get(key), amount, buy(key)); }

    /** Por quanto se vende essa quantidade agora, pedido por pedido. */
    public double sell(String key, double amount) { return walk(orders.get(key), amount, of(key)); }

    /** O que sobra de vender essa quantidade agora, já sem a taxa. */
    public double left(String key, double amount) { return bazaar.contains(key) ? sell(key, amount) * (1 - BAZAAR_FEE) : BinPrice.left(of(key), false) * amount; }

    /** Quantos os compradores que o Bazar mostra ainda querem. */
    public double bids(String key) {
        double[] steps = orders.get(key);
        double all = 0;
        for (int i = 0; steps != null && i < steps.length; i += 2) all += steps[i];
        return all;
    }

    /** Se as ofertas que o Bazar mostra bastam para essa quantidade; sem elas, o total é uma estimativa. */
    public boolean deep(String key, double amount) {
        double[] steps = offers.get(key);
        for (int i = 0; steps != null && i < steps.length; i += 2) amount -= steps[i];
        return !bazaar.contains(key) ? amount <= 1 : amount <= 0;
    }

    private static double walk(double[] steps, double amount, double each) {
        if (steps == null) return each * amount;
        double coins = 0;
        for (int i = 0; i < steps.length && amount > 0; i += 2) {
            double now = i + 2 >= steps.length ? amount : Math.min(amount, steps[i]);
            coins += now * steps[i + 1];
            amount -= now;
        }
        return coins;
    }

    /** O melhor preço de quem espera para comprar no Bazar. Zero se ninguém espera. */
    public double bid(String key) { return best(orders.get(key)); }

    /** O melhor preço de quem espera para vender no Bazar. Zero se ninguém vende. */
    public double ask(String key) { return best(offers.get(key)); }

    private static double best(double[] steps) { return steps == null ? 0 : steps[1]; }

    /** Quantos por semana são comprados de quem anuncia; NaN se o Bazar não disse. */
    public double demand(String key) { return demand.getOrDefault(key, Double.NaN); }

    /** Quando o Hypixel tirou este retrato do Bazar; zero se ele não disse. */
    public long updated() { return updated; }

    /** Quantos por hora chegam a quem espera para comprar. */
    public double soldPerHour(String key) { return flow.containsKey(key) ? flow.get(key)[0] : 0; }

    /** Quantos por hora saem de quem espera para vender. */
    public double boughtPerHour(String key) { return flow.containsKey(key) ? flow.get(key)[1] : 0; }

    /**
     * Quantos por dia o Bazar negocia deste item, quando é tão pouco que vender esta quantidade leva mais de um dia; senão, um número negativo.
     * Vale o lado mais parado: quem põe oferta depende de quem compra na hora, e quem vende na hora, de quem espera para comprar.
     */
    public double slow(String key, int n) {
        if (flow.isEmpty() || !bazaar(key)) return -1;
        double day = 24 * Math.min(soldPerHour(key), boughtPerHour(key));
        return day < n || day < FEW ? day : -1;
    }

    /** Quantas ordens estão no melhor preço. */
    public int crowd(String key, boolean sell) { return crowd.containsKey(key) ? (int) crowd.get(key)[sell ? 1 : 0] : 0; }

    /** Quantos itens estão na frente de uma ordem com esse preço. */
    public double ahead(String key, boolean sell, double price) {
        double[] steps = (sell ? offers : orders).get(key);
        double sum = 0;
        for (int i = 0; steps != null && i < steps.length; i += 2) {
            if (sell ? steps[i + 1] < price - STEP / 2 : steps[i + 1] > price + STEP / 2) sum += steps[i];
        }
        return sum;
    }

    /** Quantos dá para comprar agora pagando até esse preço, e quanto custam juntos. */
    public double[] upTo(String key, double price) {
        double[] steps = offers.get(key);
        double[] sum = new double[2];
        for (int i = 0; steps != null && i < steps.length && steps[i + 1] <= price; i += 2) {
            sum[0] += steps[i];
            sum[1] += steps[i] * steps[i + 1];
        }
        return sum;
    }

    public Set<String> products() { return bazaar; }

    /** Os mesmos preços para quem compra por ordem, um passo acima da melhor, em vez de comprar na hora. */
    public Prices patient() {
        Prices all = new Prices();
        all.sell.putAll(sell);
        all.buy.putAll(buy);
        all.bazaar.addAll(bazaar);
        for (String key : bazaar) if (bid(key) > 0) all.buy.put(key, bid(key) + STEP);
        return all;
    }

    /** A média dos últimos três dias. Zero se não há. */
    public double average(String key) { return find(average, key); }

    /** Tudo o que já foi visto no leilão, pelo menor preço ou pela média. */
    public Set<String> auctions() {
        Set<String> all = new HashSet<>(sell.keySet());
        all.addAll(average.keySet());
        all.removeAll(bazaar);
        return all;
    }

    public boolean bazaar(String key) { return bazaar.contains(key); }

    /** O maior nível que existe desse encantamento; zero se não é conhecido. */
    public int highest(String enchant) { return levels.getOrDefault(enchant.toUpperCase(Locale.ROOT), 0); }

    private static double find(Map<String, Double> values, String key) {
        if (key == null) return 0;
        Double value = values.get(key);
        int level = key.lastIndexOf('_');
        if (value == null && key.startsWith("ENCHANTMENT_") && level >= "ENCHANTMENT_".length()) { // a mesa de encantar é "ENCHANTMENT_TABLE"
            value = values.get("ENCHANTED_BOOK-" + key.substring("ENCHANTMENT_".length(), level) + "-" + key.substring(level + 1));
        }
        return value == null ? 0 : value;
    }

    /** O nome do item na lista de preços. Pets e livros usam o mesmo id para todos, então entram os detalhes. */
    public static String key(String id, String petInfo, Map<String, Integer> enchants) {
        if (id.isEmpty()) return null;
        if (id.equals("PET")) {
            try {
                JsonObject pet = JsonParser.parseString(petInfo).getAsJsonObject();
                return "PET-" + pet.get("type").getAsString() + "-" + pet.get("tier").getAsString();
            } catch (JsonParseException | IllegalStateException | NullPointerException e) {
                return null;
            }
        }
        if (id.equals("ENCHANTED_BOOK") && enchants.size() == 1) {
            var e = enchants.entrySet().iterator().next();
            return "ENCHANTMENT_" + e.getKey().toUpperCase(Locale.ROOT) + "_" + e.getValue();
        }
        return id;
    }

    public static String format(double coins) {
        if (coins < 0) return "-" + format(-coins);
        if (coins >= 999_950_000) return shorten(coins / 1e9) + "B";
        if (coins >= 999_950) return shorten(coins / 1e6) + "M";
        if (coins >= 1000) return shorten(coins / 1e3) + "k";
        return String.valueOf(Math.round(coins));
    }

    private static String shorten(double n) { return String.format(Locale.ROOT, "%.1f", n).replace(".0", ""); }
}
