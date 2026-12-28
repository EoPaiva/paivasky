package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Acha o cliente certo em cada coisa que acontece no jogo. */
public final class CarryBook {
    private static final Pattern ASK = Pattern.compile("(\\w{1,16})(?: (\\d{1,3}))?(?: ([\\d.,]+[kKmMbB]?))?");
    private static final Pattern TRADED = Pattern.compile("Trade completed with (?:\\[[^]]+] )?(\\w{1,16})!");
    private static final Pattern GOT = Pattern.compile("\\+ ([\\d,.]+[kMB]?) coins");
    /** O mesmo boss pode sumir em duas partes. */
    private static final long SAME = 4000;

    private final Map<String, Long> counted = new HashMap<>();
    private String partner;

    /** "Bia 5 1.2m": nome, quantas e o preço de cada. Nulo se não dá para entender. */
    public static Carry read(String text) {
        Matcher m = ASK.matcher(text.strip());
        if (!m.matches()) return null;
        int asked = m.group(2) == null ? 1 : Digits.whole(m.group(2));
        return asked < 1 ? null : new Carry(m.group(1), asked, m.group(3) == null ? 0 : Digits.amount(m.group(3)));
    }

    public static Carry find(List<Carry> all, String name) {
        return all.stream().filter(c -> c.name.equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    /** Se ainda falta fazer alguma para esta pessoa. */
    public static boolean waits(List<Carry> all, String name) {
        Carry c = find(all, name);
        return c != null && !c.finished();
    }

    /** Quem já é cliente ganha mais vezes, em vez de aparecer duas vezes. */
    public static Carry add(List<Carry> all, Carry fresh) {
        Carry known = find(all, fresh.name);
        if (known == null) {
            all.add(fresh);
            return fresh;
        }
        known.asked = Math.min(Carry.MOST, known.asked + fresh.asked);
        if (fresh.price > 0) known.price = fresh.price;
        return known;
    }

    /** Mais uma feita para este jogador. Nulo se ele não é cliente ou se esta já foi contada. */
    public Carry did(List<Carry> all, String name, long now) {
        Carry c = find(all, name);
        if (c == null || c.finished()) return null;
        Long before = counted.get(c.name);
        if (before != null && now - before < SAME) return null;
        counted.put(c.name, now);
        c.done++;
        return c;
    }

    /** As linhas de uma troca: quem foi, e depois o que entrou. Devolve o cliente que pagou. */
    public Carry chat(List<Carry> all, String text) {
        Matcher m = TRADED.matcher(text.strip());
        if (m.matches()) {
            partner = m.group(1);
            return null;
        }
        m = GOT.matcher(text.strip());
        if (partner == null) return null;
        if (!m.matches()) {
            // As linhas da troca começam com + ou -; qualquer outra encerra a lista
            if (!text.strip().startsWith("+ ") && !text.strip().startsWith("- ")) partner = null;
            return null;
        }
        Carry c = find(all, partner);
        if (c != null) c.paid += Digits.amount(m.group(1));
        return c;
    }
}
