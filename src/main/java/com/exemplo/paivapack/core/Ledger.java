package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** O extrato da bolsa: cada mudança vai para o lugar de onde veio, somada por dia. */
public final class Ledger {
    public enum Kind { PLAY, BAZAAR, AUCTION, TRADE, SHOP, DEATH, BANK }

    /** O que entrou e o que saiu, os dois positivos. */
    public record Flow(long in, long out) {
        public long net() { return in - out; }

        Flow plus(Flow o) { return new Flow(in + o.in, out + o.out); }
    }

    private record Change(long coins, Kind menu, long at) { }

    private record Hint(Kind kind, long at) { }

    private static final String KEY = "extrato.";
    public static final int DAYS = 30;
    /** A mensagem pode chegar um pouco antes ou depois do placar. */
    private static final long WAIT = 3000;
    private static final long NEAR = 5000;
    private static final Pattern AUCTION = Pattern.compile("You (?:purchased .+ for [\\d,]+ coins!|collected [\\d,]+ coins from selling .+)|\\[Auction] .+|(?:Bid of|You claimed) [\\d,]+ coins.*");
    private static final Pattern SHOP = Pattern.compile("You (?:sold|bought) .+!");
    private static final Pattern BANK = Pattern.compile("You have (?:withdrawn|deposited) .+");

    private final List<Change> waiting = new ArrayList<>();
    private final List<Hint> hints = new ArrayList<>();
    private long last = -1;

    /** De onde vem o dinheiro, pela mensagem do jogo; nulo se ela não fala disso. */
    static Kind chat(String text) {
        String line = text.strip();
        if (line.startsWith("[Bazaar] ")) return Kind.BAZAAR;
        if (line.startsWith("Trade completed with ")) return Kind.TRADE;
        if (line.startsWith("You died and lost ")) return Kind.DEATH;
        if (BANK.matcher(line).matches()) return Kind.BANK;
        if (AUCTION.matcher(line).matches()) return Kind.AUCTION;
        return SHOP.matcher(line).matches() ? Kind.SHOP : null;
    }

    /** O menu aberto na hora, para quando não veio mensagem. */
    static Kind menu(String title) {
        if (title.isEmpty()) return Kind.PLAY;
        if (title.contains("Bazaar")) return Kind.BAZAAR;
        if (title.contains("Auction")) return Kind.AUCTION;
        return title.contains("Bank") ? Kind.BANK : TradeWatch.partner(title) != null ? Kind.TRADE : Kind.PLAY;
    }

    public void message(String text, long now) {
        Kind kind = chat(text);
        if (kind != null) hints.add(new Hint(kind, now));
    }

    /** @param coins a bolsa agora, ou negativo se o placar não diz; @param title o menu aberto, ou vazio */
    public void purse(double coins, String title, long now) {
        if (coins < 0 || last < 0 && coins == 0) return; // ao entrar o placar mostra zero por um instante
        long whole = Math.round(coins);
        if (last >= 0 && whole != last) waiting.add(new Change(whole - last, menu(title), now));
        last = whole;
    }

    /** Anota o que já esperou a mensagem dele. */
    public void settle(Notebook book, long day, long now, boolean all) {
        waiting.removeIf(c -> {
            if (!all && now - c.at < WAIT) return false;
            Kind kind = hints.stream().filter(h -> Math.abs(h.at - c.at) <= NEAR).min((a, b) -> Long.compare(Math.abs(a.at - c.at), Math.abs(b.at - c.at)))
                    .map(Hint::kind).orElse(c.menu);
            book.add(KEY + day + "." + kind + (c.coins > 0 ? ".in" : ".out"), Math.abs(c.coins));
            return true;
        });
        hints.removeIf(h -> now - h.at > WAIT + NEAR);
    }

    /** Saiu do servidor: o que mudar enquanto isso não é visto e não entra na conta. */
    public void leave() { last = -1; }

    /** Tira os dias que nem o extrato nem a retrospectiva mostram. */
    public static void prune(Notebook book, long today) {
        for (String key : book.under(KEY).keySet()) if (day(key) <= today - MonthRecap.KEPT) book.remove(KEY + key);
    }

    public static Map<Kind, Flow> sum(Notebook book, long from, long to) {
        Map<Kind, Flow> all = new EnumMap<>(Kind.class);
        book.under(KEY).forEach((key, coins) -> {
            long day = day(key);
            if (day < from || day > to) return;
            String[] parts = key.split("\\.");
            all.merge(Kind.valueOf(parts[1]), parts[2].equals("in") ? new Flow(coins, 0) : new Flow(0, coins), Flow::plus);
        });
        return all;
    }

    /** Pôr no banco ou tirar dele não é ganhar nem gastar. */
    public static Flow total(Map<Kind, Flow> all) {
        return all.entrySet().stream().filter(e -> e.getKey() != Kind.BANK).map(Map.Entry::getValue).reduce(new Flow(0, 0), Flow::plus);
    }

    private static long day(String key) { return Long.parseLong(key.substring(0, key.indexOf('.'))); }
}
