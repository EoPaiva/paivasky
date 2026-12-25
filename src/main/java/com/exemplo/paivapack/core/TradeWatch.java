package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma troca aberta: o que cada lado vale, e o que o outro jogador tirou depois de ter mostrado. */
public final class TradeWatch {
    /** @param key o que torna o item único: outro com o mesmo nome e outra chave não é o mesmo; @param worth zero se não há preço */
    public record Thing(String key, String name, long count, double worth) { }

    public record Side(List<Thing> things, double coins) {
        public double worth() { return coins + things.stream().mapToDouble(Thing::worth).sum(); }

        /** Quantos itens não têm preço e ficaram fora da conta. */
        public long unknown() { return things.stream().filter(t -> t.worth <= 0).count(); }
    }

    /** @param below quantos por cento abaixo do que os itens valem */
    public record Offer(int below, double coins) { }

    /** @param most o máximo que já esteve na troca */
    private record Gone(String name, double most) { }

    /** O nome do menu é "You", espaços e o nome do outro jogador. */
    private static final Pattern TITLE = Pattern.compile("You {5,}(\\w{1,16})");
    private static final Pattern LUMP = Pattern.compile("\\(?([\\d,.]+[kMBT]?)\\)?");
    private static final String COINS = "";
    public static final int NO_OFFER = Integer.MIN_VALUE;
    private static final int[] BELOW = {10, 15, 20};
    /** Itens baratos não se negociam. */
    private static final double WORTH_IT = 1_000_000;

    private Map<String, Double> before = new LinkedHashMap<>();
    private Map<String, String> names = new LinkedHashMap<>();
    private final Map<String, Gone> gone = new LinkedHashMap<>();

    public static String partner(String title) {
        Matcher m = TITLE.matcher(title.strip());
        return m.matches() ? m.group(1) : null;
    }

    public static boolean mine(int slot) { return slot < 36 && slot % 9 < 4; }

    public static boolean theirs(int slot) { return slot < 36 && slot % 9 > 4; }

    /** As moedas postas na troca são um item com a quantia na última linha; zero se não é esse item. */
    public static double coins(List<String> lore) {
        if (lore.isEmpty() || !lore.getFirst().strip().equals("Lump-sum amount")) return 0;
        Matcher m = LUMP.matcher(lore.getLast().strip());
        return m.matches() ? Digits.amount(m.group(1)) : 0;
    }

    private static double items(Side side) { return side.worth() - side.coins; }

    /** Quanto oferecer pelos itens do outro, com desconto; vazio se não há o que comprar. */
    public static List<Offer> offers(Side theirs) {
        double worth = items(theirs);
        if (worth < WORTH_IT) return List.of();
        List<Offer> all = new ArrayList<>();
        for (int below : BELOW) all.add(new Offer(below, Math.round(worth * (100 - below) / 100)));
        return all;
    }

    /** Quantos por cento a oferta de moedas está abaixo do que os itens valem; negativo é acima. {@link #NO_OFFER} se não é uma compra. */
    public static int below(Side mine, Side theirs) {
        double worth = items(theirs);
        return worth < WORTH_IT || mine.coins <= 0 || items(mine) > 0 ? NO_OFFER : (int) Math.round(100 - 100 * mine.coins / worth);
    }

    /** Lê o lado do outro. Devolve o que saiu agora, já escrito para o jogador. */
    public List<String> look(Side other) {
        Map<String, Double> counts = new LinkedHashMap<>();
        Map<String, String> called = new LinkedHashMap<>();
        for (Thing t : other.things) {
            counts.merge(t.key, (double) t.count, Double::sum);
            called.put(t.key, t.name);
        }
        if (other.coins > 0) counts.put(COINS, other.coins);
        List<String> left = new ArrayList<>();
        before.forEach((key, n) -> {
            double has = counts.getOrDefault(key, 0D);
            if (has >= n) return;
            Gone known = gone.get(key);
            // Guarda o máximo que ele mostrou: devolver só uma parte não apaga o aviso
            gone.put(key, new Gone(known == null ? names.get(key) : known.name, known == null ? n : Math.max(known.most, n)));
            left.add(written(key, names.get(key), n - has));
        });
        gone.entrySet().removeIf(e -> counts.getOrDefault(e.getKey(), 0D) >= e.getValue().most);
        before = counts;
        names = called;
        return left;
    }

    /** O que saiu e ainda não voltou inteiro. */
    public List<String> warnings() {
        List<String> all = new ArrayList<>();
        gone.forEach((key, g) -> all.add(written(key, g.name, g.most - before.getOrDefault(key, 0D))));
        return all;
    }

    private static String written(String key, String name, double missing) {
        if (key.equals(COINS)) return Prices.format(missing) + Words.t(" moedas", " coins");
        return (missing > 1 ? (long) missing + "x " : "") + name;
    }
}
