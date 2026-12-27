package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O lucro de verdade: o que entrou na venda menos o que o jogador pagou por aqueles itens. O que ele mesmo juntou não conta como flip. */
public final class FlipLog {
    private static final Pattern GOT = Pattern.compile("\\[Bazaar] Claimed ([\\d,]+)x (.+) worth .+ coins bought for ([\\d,.]+[kKmMbB]?) each!");
    private static final Pattern BOUGHT = Pattern.compile("\\[Bazaar] Bought ([\\d,]+)x (.+) for ([\\d,.]+) coins!");
    private static final Pattern SOLD = Pattern.compile("\\[Bazaar] Claimed ([\\d,.]+) coins from selling ([\\d,]+)x (.+) at .+ each!");
    private static final Pattern DUMPED = Pattern.compile("\\[Bazaar] Sold ([\\d,]+)x (.+) for ([\\d,.]+) coins!");
    private static final String STOCK = "flip.tem.";
    private static final String PAID = "flip.pago.";
    private static final String DAY = "flip.dia.";
    private static final String ITEM = "flip.item.";
    private static final String HOPED = "flip.promessa.";
    private static final String HOPED_ON = "flip.promessadia.";
    private static final String ALL_HOPED = "flip.previsto";
    private static final String ALL_GOT = "flip.real";
    /** Por quantos dias a promessa de um flip ainda diz algo sobre a venda. */
    private static final int FRESH = 3;
    private static final int DAYS = 60;

    public record Line(String id, long coins) { }

    private FlipLog() { }

    /** Uma venda de algo que o jogador tinha comprado. @param coins o que entrou por estas unidades, já sem a taxa @param paid o que elas custaram */
    public record Sale(String id, long amount, double coins, double paid) {
        public double gain() { return coins - paid; }
    }

    /** @return quanto essa venda rendeu, ou nulo se a mensagem não é uma venda de algo comprado */
    public static Double chat(Notebook book, String line, UnaryOperator<String> ids, long day) {
        Sale sale = sale(book, line, ids, day);
        return sale == null ? null : sale.gain();
    }

    /** @return a venda, ou nulo se a mensagem não é uma venda de algo comprado */
    public static Sale sale(Notebook book, String line, UnaryOperator<String> ids, long day) {
        Matcher m = GOT.matcher(line);
        if (m.matches()) {
            long amount = Digits.large(m.group(1));
            take(book, ids.apply(m.group(2)), amount, amount * Digits.amount(m.group(3)));
            return null;
        }
        m = BOUGHT.matcher(line);
        if (m.matches()) {
            take(book, ids.apply(m.group(2)), Digits.large(m.group(1)), Digits.real(m.group(3)));
            return null;
        }
        m = SOLD.matcher(line);
        if (m.matches()) return give(book, ids.apply(m.group(3)), Digits.large(m.group(2)), Digits.real(m.group(1)), day);
        m = DUMPED.matcher(line);
        return m.matches() ? give(book, ids.apply(m.group(2)), Digits.large(m.group(1)), Digits.real(m.group(3)), day) : null;
    }

    /** Entrou no estoque, com o que foi pago. */
    public static void take(Notebook book, String id, long amount, double coins) {
        if (id == null || amount <= 0 || coins <= 0) return;
        book.add(STOCK + id, amount);
        book.add(PAID + id, Math.round(coins));
    }

    private static Sale give(Notebook book, String id, long amount, double coins, long day) {
        long have = id == null ? 0 : book.get(STOCK + id);
        if (have <= 0 || amount <= 0) return null;
        long out = Math.min(have, amount);
        long paid = Math.round((double) book.get(PAID + id) * out / have);
        Sale sale = new Sale(id, out, coins * out / amount, paid);
        double gain = sale.gain();
        if (out == have) {
            book.remove(STOCK + id);
            book.remove(PAID + id);
        } else {
            book.add(STOCK + id, -out);
            book.add(PAID + id, -paid);
        }
        book.add(DAY + day, Math.round(gain));
        book.add(ITEM + id, Math.round(gain));
        for (String old : List.copyOf(book.under(DAY).keySet())) if (Digits.large(old) < day - DAYS) book.remove(DAY + old);
        return sale;
    }

    /** O jogador escolheu este flip: o que ele prometia por unidade fica guardado para comparar na venda. */
    public static void promise(Notebook book, String id, double each, long day) {
        book.set(HOPED + id, Math.round(each * 1000));
        book.set(HOPED_ON + id, day);
    }

    /** Quanto a venda devia ter rendido pela conta do flip, somado ao total; nulo se o item não veio de um flip recente. */
    public static Double hoped(Notebook book, Sale sale, long day) {
        long each = book.get(HOPED + sale.id());
        if (each <= 0 || day - book.get(HOPED_ON + sale.id()) > FRESH) return null;
        double hoped = each / 1000.0 * sale.amount();
        book.add(ALL_HOPED, Math.round(hoped));
        book.add(ALL_GOT, Math.round(sale.gain()));
        return hoped;
    }

    /** De 0 para cima: quanto do lucro previsto virou lucro de verdade. Negativo enquanto não há venda para comparar. */
    public static double kept(Notebook book) {
        long hoped = book.get(ALL_HOPED);
        return hoped <= 0 ? -1 : Math.max(0, (double) book.get(ALL_GOT) / hoped);
    }

    public static long day(Notebook book, long day) { return book.get(DAY + day); }

    public static long total(Notebook book) { return book.under(ITEM).values().stream().mapToLong(Long::longValue).sum(); }

    /** O que mais rendeu, do maior para o menor. */
    public static List<Line> items(Notebook book) { return lines(book, ITEM); }

    /** O que foi comprado e ainda não saiu, pelo que custou. */
    public static List<Line> stock(Notebook book) { return lines(book, PAID); }

    private static List<Line> lines(Notebook book, String prefix) {
        List<Line> all = new ArrayList<>();
        book.under(prefix).forEach((id, coins) -> all.add(new Line(id, coins)));
        all.sort(Comparator.comparingLong(l -> -l.coins()));
        return all;
    }
}
