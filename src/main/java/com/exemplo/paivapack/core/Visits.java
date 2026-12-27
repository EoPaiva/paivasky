package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os visitantes do Garden: o que cada um pede e dá, quanto custa cada moeda do Garden e o histórico do que foi mesmo entregue. */
public final class Visits {
    /** O jogo já chamou a moeda de Copper e hoje a chama de Brass. */
    private static final Pattern COIN = Pattern.compile("\\+?([\\d.,]+[kM]?) (Brass|Copper)(?: [^\\p{L}\\d]*)?");
    private static final Pattern NUMBER = Pattern.compile("\\+?([\\d.,]+[kM]?) (Farming XP|Garden Experience|Garden XP|Bits)(?: [^\\p{L}\\d]*)?");
    private static final Pattern NEED = Pattern.compile("(.+?)(?: x([\\d,]+))?");
    private static final Pattern ACCEPTED = Pattern.compile("OFFER ACCEPTED with (.+?) \\((\\w+)\\).*");
    /** O jogo pode repetir a confirmação; o mesmo visitante não volta tão cedo. */
    private static final long AGAIN = 10_000;
    private static final int MOST = 3000;

    /** Uma oferta aberta. @param odd se alguma linha não foi entendida */
    public record Offer(String name, Map<String, Integer> needs, long coin, String label, long farming, long garden, long bits, List<String> gifts, boolean odd) { }

    /** Os preços de que a conta precisa; o de verdade é o Bazar. */
    public interface Rates {
        /** O total para comprar essa quantidade; zero quando não há preço ou o perfil não pode comprar. */
        double buy(String id, long n);

        /** O total que sobra vendendo essa quantidade. */
        double sell(String id, long n);
    }

    /** @param paid o que falta comprar  @param value o que renderiam os que já são do jogador */
    public record Part(String item, int count, long own, double paid, double value, boolean known) {
        public long left() { return count - own; }
    }

    /** O que uma oferta custa. */
    public record Cost(List<Part> parts, double paid, double value, boolean partial) {
        public double all() { return paid + value; }

        /** Por moeda recebida; NaN sem moeda ou quando falta um preço. */
        public double each(long coin) { return coin > 0 && !partial ? all() / coin : Double.NaN; }

        public double paidEach(long coin) { return coin > 0 && !partial ? paid / coin : Double.NaN; }
    }

    public enum State { ACCEPTED, REFUSED, UNKNOWN }

    /** Uma visita que acabou, com o preço daquele dia. */
    public static final class Visit {
        public long when;
        public String name = "";
        public String rarity = "";
        public State state = State.UNKNOWN;
        public String label = "";
        public long coin;
        public long farming;
        public long garden;
        public long bits;
        public List<String> gifts = new ArrayList<>();
        public Map<String, Integer> needs = new LinkedHashMap<>();
        public double paid;
        public double value;
        /** Sem todos os preços, a conta desta visita não serve para comparar. */
        public boolean partial;

        public double cost() { return paid + value; }

        boolean compares() { return coin > 0 && !partial; }
    }

    /** @param each quanto custou cada moeda, pelo total gasto e recebido  @param median a de cada visita; NaN sem nenhuma */
    public record Sum(int visits, long coin, double cost, double each, double median, long farming, long garden, long bits, Map<String, Integer> gifts) { }

    private Visits() { }

    // ---- ler

    public static Offer read(String name, List<String> lore) {
        Map<String, Integer> needs = new LinkedHashMap<>();
        List<String> gifts = new ArrayList<>();
        long[] n = new long[4];
        String label = "";
        boolean odd = false;
        int part = 0;
        for (String line : lore) {
            String text = line.strip();
            if (text.startsWith("Items Required")) part = 1;
            else if (text.startsWith("Rewards")) part = 2;
            else if (text.isEmpty()) part = part == 1 ? 0 : part == 2 && (n[0] + n[1] + n[2] + n[3] > 0 || !gifts.isEmpty()) ? 3 : part;
            else if (part == 1) {
                Matcher m = NEED.matcher(text);
                if (m.matches()) needs.merge(m.group(1), m.group(2) == null ? 1 : Digits.whole(m.group(2)), Integer::sum);
            } else if (part == 2) {
                Matcher coin = COIN.matcher(text);
                Matcher number = NUMBER.matcher(text);
                if (coin.matches()) {
                    n[0] += (long) Digits.amount(coin.group(1));
                    label = coin.group(2);
                } else if (number.matches()) n[number.group(2).startsWith("Farming") ? 1 : number.group(2).startsWith("Garden") ? 2 : 3] += (long) Digits.amount(number.group(1));
                else if (text.matches("\\+.*\\d.*")) {
                    odd = true;
                    gifts.add(text.substring(1));
                } else gifts.add(text);
            }
        }
        return new Offer(name, needs, n[0], label, n[1], n[2], n[3], List.copyOf(gifts), odd || needs.isEmpty());
    }

    /** O nome e a raridade de quem recebeu, ou nulo. */
    public static String[] accepted(String message) {
        Matcher m = ACCEPTED.matcher(message.strip());
        return m.matches() ? new String[] {m.group(1), m.group(2)} : null;
    }

    // ---- quanto custa

    /** Uma oferta sozinha: é assim que duas se comparam, sem depender da ordem da fila. @param code o código de um item pelo nome */
    public static Cost cost(Offer offer, Function<String, String> code, ToLongFunction<String> stock, Rates rates) {
        return plan(List.of(offer), code, stock, rates).getFirst();
    }

    /** A fila nesta ordem: cada unidade do estoque serve a uma oferta só, e o que se compra junto custa o preço do lote inteiro. */
    public static List<Cost> plan(Collection<Offer> queue, Function<String, String> code, ToLongFunction<String> stock, Rates rates) {
        Map<String, Long> free = new LinkedHashMap<>();
        Map<String, Long> missing = new LinkedHashMap<>();
        Map<String, Long> used = new LinkedHashMap<>();
        List<List<long[]>> shares = new ArrayList<>();
        for (Offer o : queue) {
            List<long[]> mine = new ArrayList<>();
            o.needs.forEach((item, count) -> {
                String id = code.apply(item);
                long own = Math.min(count, free.computeIfAbsent(id, k -> Math.max(0, stock.applyAsLong(k))));
                free.merge(id, -own, Long::sum);
                used.merge(id, own, Long::sum);
                missing.merge(id, count - own, Long::sum);
                mine.add(new long[] {own, count - own});
            });
            shares.add(mine);
        }
        List<Cost> all = new ArrayList<>();
        int at = 0;
        for (Offer o : queue) {
            List<Part> parts = new ArrayList<>();
            int i = 0;
            for (var need : o.needs.entrySet()) {
                String id = code.apply(need.getKey());
                long[] share = shares.get(at).get(i++);
                double lot = missing.get(id) > 0 ? rates.buy(id, missing.get(id)) : 0;
                double sold = used.get(id) > 0 ? rates.sell(id, used.get(id)) : 0;
                boolean known = (share[1] == 0 || lot > 0) && (share[0] == 0 || sold > 0);
                parts.add(new Part(need.getKey(), need.getValue(), share[0], share[1] == 0 ? 0 : lot * share[1] / missing.get(id), share[0] == 0 ? 0 : sold * share[0] / used.get(id), known));
            }
            at++;
            all.add(new Cost(List.copyOf(parts), parts.stream().mapToDouble(Part::paid).sum(), parts.stream().mapToDouble(Part::value).sum(), o.odd && o.needs.isEmpty() || parts.stream().anyMatch(p -> !p.known)));
        }
        return all;
    }

    // ---- o histórico

    /**
     * Guarda uma visita que o jogo confirmou.
     *
     * @param offer nulo quando o mod não viu a oferta: fica a visita, sem conta
     * @return nulo se é a mesma confirmação outra vez
     */
    public static Visit close(List<Visit> book, String name, String rarity, State state, Offer offer, Cost cost, long now) {
        if (offer == null && book.stream().anyMatch(v -> v.name.equals(name) && v.state == state && now - v.when < AGAIN)) return null;
        Visit v = new Visit();
        v.when = now;
        v.name = name;
        v.rarity = rarity;
        v.state = state;
        v.partial = true;
        if (offer != null) {
            v.label = offer.label;
            v.coin = offer.coin;
            v.farming = offer.farming;
            v.garden = offer.garden;
            v.bits = offer.bits;
            v.gifts.addAll(offer.gifts);
            v.needs.putAll(offer.needs);
        }
        if (cost != null) {
            v.paid = cost.paid;
            v.value = cost.value;
            v.partial = cost.partial;
        }
        book.add(v);
        while (book.size() > MOST) book.removeFirst();
        return v;
    }

    public static Sum sum(Collection<Visit> book, Predicate<Visit> which) {
        int n = 0;
        long coin = 0;
        long counted = 0;
        double cost = 0;
        double compared = 0;
        long[] more = new long[3];
        Map<String, Integer> gifts = new LinkedHashMap<>();
        List<Double> each = new ArrayList<>();
        for (Visit v : book) {
            if (v.state != State.ACCEPTED || !which.test(v)) continue;
            n++;
            coin += v.coin;
            cost += v.cost();
            more[0] += v.farming;
            more[1] += v.garden;
            more[2] += v.bits;
            v.gifts.forEach(g -> gifts.merge(g, 1, Integer::sum));
            if (!v.compares()) continue;
            counted += v.coin;
            compared += v.cost();
            each.add(v.cost() / v.coin);
        }
        return new Sum(n, coin, cost, counted == 0 ? Double.NaN : compared / counted, median(each), more[0], more[1], more[2], gifts);
    }

    static double median(List<Double> all) {
        if (all.isEmpty()) return Double.NaN;
        List<Double> in = all.stream().sorted().toList();
        int half = in.size() / 2;
        return in.size() % 2 == 1 ? in.get(half) : (in.get(half - 1) + in.get(half)) / 2;
    }

    // ---- o estoque é um só

    /**
     * Quanto sobra de um item para uma atividade, tirando o que a outra reservou.
     *
     * @param kept quanto a outra atividade já separou
     */
    public static long free(long stock, long kept) { return Math.max(0, stock - Math.max(0, kept)); }
}
