package com.exemplo.paivapack.core;

import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que uma compra em loja rende por unidade da moeda dela: Copper, Bits, medalhas, cupons, fichas.
 * @param each moedas por unidade
 */
public record ShopDeal(String currency, double amount, double profit, double each) {
    private static final Pattern BEFORE = Pattern.compile("([\\d,.]+)x? (.+)");
    private static final Pattern AFTER = Pattern.compile("(.+) x([\\d,]+)");
    private static final Pattern MEDAL = Pattern.compile("(?i)(gold|silver|bronze) medals?");

    /**
     * @param sell por quanto se vende o que a loja entrega
     * @param price quanto custa um item pelo nome; zero se ele não tem preço
     * @return nulo quando não se paga em uma moeda especial
     */
    public static ShopDeal of(List<String> lore, double sell, ToDoubleFunction<String> price) {
        int at = lore.indexOf("Cost");
        if (at < 0 || sell <= 0) return null;
        String currency = null;
        double amount = 0;
        double cost = 0;
        for (int i = at + 1; i < lore.size() && !lore.get(i).isBlank(); i++) {
            String line = lore.get(i).strip();
            Matcher before = BEFORE.matcher(line);
            Matcher after = AFTER.matcher(line);
            boolean front = before.matches();
            if (!front && !after.matches()) {
                if (line.startsWith("Click") || price.applyAsDouble(line) <= 0) return null;
                cost += price.applyAsDouble(line);
                continue;
            }
            double n = Digits.real((front ? before.group(1) : after.group(2)).replace(",", ""));
            String what = front ? before.group(2) : after.group(1);
            if (what.equalsIgnoreCase("coins")) {
                cost += n;
                continue;
            }
            Matcher medal = MEDAL.matcher(what);
            if (medal.matches()) {
                n *= medal.group(1).equalsIgnoreCase("gold") ? 8 : medal.group(1).equalsIgnoreCase("silver") ? 2 : 1;
                what = "Bronze Medal";
            }
            double each = price.applyAsDouble(what);
            if (each > 0) cost += n * each;
            else if ((currency == null || currency.equals(what)) && n > 0) {
                currency = what;
                amount += n;
            } else {
                return null; // duas moedas sem preço: não há como comparar
            }
        }
        return currency == null ? null : new ShopDeal(currency, amount, sell - cost, (sell - cost) / amount);
    }
}
