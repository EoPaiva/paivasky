package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto um BIN está abaixo ou acima do que o item vale. */
public final class Deal {
    private static final Pattern BIN = Pattern.compile("Buy it now: ([\\d,.]+) coins");
    /** O que foi posto em um item nunca volta inteiro na venda. */
    private static final double KEPT = 0.75;
    private static final double SMALL = 0.1;
    private static final double GREAT = 0.25;
    private static final double DEAR = 0.25;

    private Deal() { }

    /** Zero quando é um leilão com lances ou outra coisa. */
    public static double price(List<String> lore) {
        for (String line : lore) {
            Matcher m = BIN.matcher(line.strip());
            if (m.matches()) return Digits.amount(m.group(1));
        }
        return 0;
    }

    /**
     * @param lowest o menor preço à venda do item puro
     * @param usual  a média de três dias dele, ou zero; protege de quando só há um à venda, por um preço absurdo
     * @param full   o item com tudo o que foi posto nele, ou zero se nada foi
     */
    public static double worth(double lowest, double usual, double full) {
        if (lowest <= 0) return 0;
        double base = usual > 0 ? Math.min(lowest, usual) : lowest;
        return base + Math.max(0, full - lowest) * KEPT;
    }

    /** "-32%", "+40%", "3x", ou vazio quando o preço é o normal. */
    public static String text(double price, double worth) {
        if (price <= 0 || worth <= 0) return "";
        double off = price / worth - 1;
        if (off > -SMALL && off < DEAR) return "";
        return off >= 2 ? (off >= 98 ? "99x" : Math.round(off + 1) + "x") : (off < 0 ? "-" : "+") + Math.round(Math.abs(off) * 100) + "%";
    }

    public static boolean great(double price, double worth) { return price > 0 && price <= worth * (1 - GREAT); }
}
