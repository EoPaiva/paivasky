package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As moedas da ilha que o jogo só mostra em um menu ou no Tab, como o Brass do Garden. */
public final class Wallet {
    private static final Map<String, List<String>> PLACES = Map.of("Garden", List.of("Brass", "Copper"), "The Farming Islands", List.of("Pelts"));
    private static final Pattern LINE = Pattern.compile("(?:Your |Total |Current )?(Brass|Copper|Pelts): ([\\d,]+)");
    private static final String KEY = "carteira.";

    private Wallet() { }

    static void register() {
        Hud.add(new Panel("carteira", "Moedas da ilha", "Island currencies", Stack.Side.LEFT, () -> PaivaPack.config().wallet, Wallet::rows,
                () -> List.of(Row.of("Brass", "1,240"), Row.of("Copper", "8,421"))));
    }

    /** Uma linha de um menu aberto. */
    public static void read(String line) {
        Matcher m = LINE.matcher(line.strip());
        if (m.matches()) keep(m.group(1), m.group(2));
    }

    private static void keep(String name, String amount) {
        if (!amount.matches("[\\d,]+")) return;
        long n = (long) Digits.amount(amount);
        if (!Notes.book().has(KEY + name) || Notes.book().get(KEY + name) != n) Notes.book().set(KEY + name, n);
    }

    private static List<Row> rows() {
        List<String> names = SkyBlock.active() ? PLACES.getOrDefault(SkyBlock.area(), List.of()) : List.of();
        List<Row> rows = new ArrayList<>();
        for (String name : names) {
            if (SkyBlock.board().stream().anyMatch(l -> l.contains(name + ":"))) continue; // o placar já mostra
            String now = SkyBlock.tab().value(name);
            if (now != null) keep(name, now);
            if (now != null) rows.add(Row.of(name, now));
            else if (Notes.book().has(KEY + name)) rows.add(Row.of(name, "~" + String.format(Locale.ROOT, "%,d", Notes.book().get(KEY + name)), Colors.DIM));
        }
        return rows;
    }
}
