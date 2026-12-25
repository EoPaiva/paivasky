package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As mensagens do leilão que pedem alguma coisa do jogador. */
public final class AuctionText {
    /** @param who o outro jogador; @param coins quanto a mais, ou por quanto vendeu */
    public record News(boolean sold, String who, double coins, String item) { }

    private static final String WHO = "(?:\\[[^]]+] )?(\\w{1,16})";
    private static final Pattern OUTBID = Pattern.compile("\\[Auction] " + WHO + " outbid you by ([\\d,.]+) coins? for (.+?)(?: CLICK)?");
    private static final Pattern SOLD = Pattern.compile("\\[Auction] " + WHO + " bought (.+) for ([\\d,.]+) coins?(?: CLICK)?");

    private AuctionText() { }

    /** Nulo se a mensagem é outra. */
    public static News read(String text) {
        Matcher m = OUTBID.matcher(text.strip());
        if (m.matches()) return new News(false, m.group(1), Digits.amount(m.group(2)), m.group(3));
        m = SOLD.matcher(text.strip());
        return m.matches() ? new News(true, m.group(1), Digits.amount(m.group(3)), m.group(2)) : null;
    }
}
