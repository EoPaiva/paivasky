package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto o jogador tem à venda, pela descrição de cada ordem do Bazar e de cada leilão. */
public final class Selling {
    /**
     * @param open  o que ainda está à venda, em moedas; numa ordem de compra, o que está parado nela
     * @param ready o que já vendeu e falta pegar
     * @param net   as duas coisas já sem a taxa
     */
    public record Sale(String name, boolean buying, double open, double ready, double net) { }

    private static final Pattern AMOUNT = Pattern.compile("(?:Offer|Order) amount: ([\\d,]+)x");
    private static final Pattern UNIT = Pattern.compile("Price per unit: ([\\d,.]+) coins");
    private static final Pattern FILLED = Pattern.compile("Filled: \\S+ \\(?([\\d.]+)%\\)?!*");
    private static final Pattern CLAIM = Pattern.compile("You have ([\\d,.]+) coins to claim!");
    private static final Pattern BIN = Pattern.compile("Buy it now: ([\\d,.]+) coins");
    private static final Pattern BID = Pattern.compile("(?:Top|Highest) bid: ([\\d,.]+) coins");
    private static final Pattern START = Pattern.compile("Starting bid: ([\\d,.]+) coins");
    private static final Pattern SOLD = Pattern.compile("Sold for: ([\\d,.]+) coins");

    private Selling() { }

    /** Nulo se não é uma ordem. */
    public static Sale order(String name, List<String> lore) {
        boolean sell = name.startsWith("SELL ");
        if (!sell && !name.startsWith("BUY ")) return null;
        double all = find(AMOUNT, lore) * find(UNIT, lore);
        double open = all * (1 - Math.min(100, find(FILLED, lore)) / 100);
        double ready = sell ? find(CLAIM, lore) : 0;
        return new Sale(name.substring(name.indexOf(' ') + 1), !sell, open, ready, sell ? open * (1 - Prices.BAZAAR_FEE) + ready : 0); // o que falta pegar já veio sem a taxa
    }

    /** Nulo se não é um leilão. Um que venceu sem comprador não conta. */
    public static Sale auction(String name, List<String> lore) {
        MenuText.Auction state = MenuText.auction(lore);
        if (state == null) return null;
        double sold = find(SOLD, lore);
        double bid = find(BID, lore);
        double price = switch (state) {
            case SOLD -> sold > 0 ? sold : bid > 0 ? bid : find(BIN, lore);
            case ACTIVE -> Math.max(find(BIN, lore), bid > 0 ? bid : find(START, lore));
            case EXPIRED -> 0;
        };
        boolean ready = state == MenuText.Auction.SOLD;
        return new Sale(name, false, ready ? 0 : price, ready ? price : 0, price - BinPrice.claiming(price, false));
    }

    private static double find(Pattern what, List<String> lore) {
        for (String line : lore) {
            Matcher m = what.matcher(line.strip());
            if (m.matches()) return Digits.real(m.group(1));
        }
        return 0;
    }
}
