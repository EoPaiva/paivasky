package com.exemplo.paivapack.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto o jogador pagou por cada item que comprou no leilão, pelo número único que o jogo dá a cada um. */
public final class PaidBook {
    public record Paid(long coins, long when) { }

    /** Uma compra pronta: o nome como o jogo o escreveu e o preço. */
    public record Bought(String item, long coins) { }

    private static final Pattern BOUGHT = Pattern.compile("You purchased (.+) for ([\\d,]+) coins!");
    private static final int KEPT = 2000;

    private final Map<String, Paid> all = new LinkedHashMap<>();

    /** Nulo se a mensagem é outra. */
    public static Bought read(String line) {
        Matcher m = BOUGHT.matcher(line.strip());
        return m.matches() ? new Bought(m.group(1).strip(), Digits.whole(m.group(2))) : null;
    }

    public void put(String uuid, long coins, long when) {
        all.remove(uuid); // comprado de novo, vai para o fim da fila
        all.put(uuid, new Paid(coins, when));
        while (all.size() > KEPT) all.remove(all.keySet().iterator().next());
    }

    public Paid get(String uuid) { return uuid.isEmpty() ? null : all.get(uuid); }

    public int size() { return all.size(); }

    public String toText() {
        StringBuilder out = new StringBuilder();
        all.forEach((id, p) -> out.append(id).append('\t').append(p.coins).append('\t').append(p.when).append('\n'));
        return out.toString();
    }

    public static PaidBook fromText(String text) {
        PaidBook book = new PaidBook();
        for (String line : text.split("\n")) {
            String[] p = line.split("\t");
            if (p.length != 3) continue;
            try {
                book.put(p[0], Long.parseLong(p[1]), Long.parseLong(p[2].strip()));
            } catch (NumberFormatException e) {
                // uma linha estragada não derruba as outras
            }
        }
        return book;
    }
}
