package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma meta de moedas: um item para comprar, ou uma quantia. */
public final class Goal {
    public static final int SPAN = 7;
    /** Mais que isto não é previsão. */
    private static final double FAR = 3650;
    private static final Pattern BANK = Pattern.compile("You have (?:withdrawn|deposited) .+ You now have ([\\d,.]+[kKmMbB]?) coins in your account!.*");

    /** Vazio se a meta é só uma quantia. */
    public String id = "";
    public int amount = 1;
    /** A quantia, quando não há item. */
    public double coins;
    /** Quando o jogador a criou; zero nas antigas. */
    public long since;

    Goal() { }

    public Goal(String id, int amount) {
        this.id = id;
        this.amount = amount;
        since = System.currentTimeMillis();
    }

    public Goal(String id, double coins) {
        this.id = id;
        this.coins = coins;
        since = System.currentTimeMillis();
    }

    boolean fix() {
        if (id == null) id = "";
        amount = Math.clamp(amount, 1, CraftGoal.MOST);
        return id.isEmpty() ? coins > 0 && !Double.isInfinite(coins) : Cofl.known(id);
    }

    /** Quanto o jogador guarda por dia. Dia parado conta zero, e dia de compra grande também: gastar não é ganhar menos. */
    public static double pace(Notebook book, long today) {
        long first = -1;
        double sum = 0;
        for (long day = today - SPAN + 1; day <= today; day++) {
            var flows = Ledger.sum(book, day, day);
            if (flows.isEmpty()) continue;
            if (first < 0) first = day;
            sum += Math.max(0, Ledger.total(flows).net());
        }
        return first < 0 ? 0 : sum / (today - first + 1);
    }

    /** Em quantos dias, ou -1 se não dá para dizer. */
    public static int days(double missing, double pace) {
        if (missing <= 0) return 0;
        double days = pace <= 0 ? FAR + 1 : missing / pace;
        return days > FAR ? -1 : (int) Math.ceil(days);
    }

    /** Quantos dias a mais a meta leva se o jogador gastar isto agora; zero se não atrasa ou não dá para dizer. */
    public static int delay(double price, double coins, double spend, double pace) {
        if (price <= 0 || pace <= 0) return 0;
        double more = Math.max(0, price - coins + spend) - Math.max(0, price - coins);
        return more <= 0 ? 0 : Math.max(0, days(more, pace));
    }

    /** "50m" em moedas; zero desliga e -1 é o que não dá para ler. */
    public static double reserve(String text) {
        String clean = text.strip();
        return clean.matches("(?i)[\\d.,]*\\d[\\d.,]*[kmb]?") ? Digits.amount(clean) : -1;
    }

    /** Se gastar isto deixa a bolsa abaixo do que o jogador quer guardar. */
    public static boolean breaks(double purse, double spend, double reserve) { return reserve > 0 && purse > 0 && purse - spend < reserve; }

    /** O saldo do banco que a mensagem do jogo diz, ou -1. */
    public static double bank(String text) {
        Matcher m = BANK.matcher(text.strip());
        return m.matches() ? Digits.amount(m.group(1)) : -1;
    }
}
