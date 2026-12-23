package com.exemplo.paivasky.servidor;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.function.LongSupplier;

/** Quantos pedidos cada endereço pode fazer por janela de tempo. */
final class Limits {
    private static final int KNOWN = 20_000;
    private static final String REST = "outros";
    private final int most;
    private final long window;
    private final LongSupplier clock;
    private final int known;
    private final Map<String, Integer> now = new HashMap<>();
    private long start;

    Limits(int most, long window, LongSupplier clock) { this(most, window, clock, KNOWN); }

    /** @param known quantos endereços cabem; os que passam disso dividem um limite só */
    Limits(int most, long window, LongSupplier clock, int known) {
        this.most = most;
        this.window = window;
        this.clock = clock;
        this.known = known;
        start = clock.getAsLong();
    }

    synchronized void count(String address) throws Answer {
        long time = clock.getAsLong();
        if (time - start >= window) {
            now.clear();
            start = time;
        }
        String who = house(address);
        if (!now.containsKey(who) && now.size() >= known) who = REST;
        if (now.merge(who, 1, Integer::sum) > most) throw new Answer(Answer.BUSY, "muitos pedidos; espere um minuto");
    }

    /** Em IPv6 uma casa recebe trilhões de endereços; e quem quer pede mais; o que vale é o começo. */
    static String house(String address) {
        if (!address.contains(":")) return address;
        try {
            InetAddress a = InetAddress.ofLiteral(address);
            return a instanceof Inet6Address ? HexFormat.of().formatHex(Arrays.copyOf(a.getAddress(), 6)) : a.getHostAddress();
        } catch (IllegalArgumentException e) {
            return REST;
        }
    }
}
