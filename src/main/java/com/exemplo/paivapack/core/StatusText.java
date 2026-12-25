package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Vida, mana, bônus e flechas, como o Hypixel escreve. Os símbolos novos dele ficam em uma faixa reservada do Unicode. */
public final class StatusText {
    /** @param extra mana a mais, ou zero */
    public record Vitals(long health, long maxHealth, long defense, long mana, long maxMana, long extra) {
        /** Quanto dano aguenta, contando a defesa. */
        public long effective() { return Math.round(health * (1 + defense / 100.0)); }
    }

    public record Arrows(String name, int count) { }

    private static final String N = "([\\d,]+)";
    private static final Pattern HEALTH = Pattern.compile(N + "/" + N + "❤(?:\\+[\\d,]+[▁-▆])?");
    private static final Pattern DEFENSE = Pattern.compile(N + "❈(?: Defense)?");
    private static final Pattern MANA = Pattern.compile(N + "/" + N + "✎(?: Mana)?(?: ?" + N + "ʬ)?");
    private static final Pattern DAMAGE = Pattern.compile("([✧✯]?)([\\d,]+)[✧✯]?([❤+⚔☄♞]?)");
    private static final Pattern ARROWS = Pattern.compile("Active Arrow: (.+) \\(" + N + "\\)");
    private static final Pattern GOD = Pattern.compile("You have a God Potion active! ([\\w ]+)");
    private static final Pattern CAKE = Pattern.compile("Yum! You (?:gain|refresh) .+ for 48 hours!");
    private static final Pattern QUIVER = Pattern.compile("You (?:only have|don't have) .+ left in your Quiver!");
    private static final Pattern JERRY = Pattern.compile("☺ .*\\bJerry\\b.*");

    private static final Pattern GROWN = Pattern.compile("Your (.+) leveled up to level (100|200)!");
    /** Estes vão até o 200. */
    static final Set<String> LONG = Set.of("Golden Dragon", "Jade Dragon", "Rose Dragon");

    private StatusText() { }

    private static long number(String text) { return text == null ? 0 : Digits.large(text); }

    /** Nulo se a barra não diz a vida. */
    public static Vitals vitals(String bar, Vitals before) {
        Matcher h = HEALTH.matcher(bar);
        if (!h.find()) return null;
        Matcher d = DEFENSE.matcher(bar);
        Matcher m = MANA.matcher(bar);
        boolean mana = m.find(); // some por um instante quando uma habilidade é usada
        return new Vitals(number(h.group(1)), number(h.group(2)), d.find() ? number(d.group(1)) : before == null ? 0 : before.defense,
                mana ? number(m.group(1)) : before == null ? 0 : before.mana, mana ? number(m.group(2)) : before == null ? 0 : before.maxMana,
                mana ? number(m.group(3)) : 0);
    }

    /** Os trechos da barra que os medidores já mostram: pares de início e fim, em ordem. */
    public static List<int[]> shown(String bar) {
        List<int[]> cuts = new ArrayList<>();
        for (Pattern p : List.of(HEALTH, DEFENSE, MANA)) {
            Matcher m = p.matcher(bar);
            if (m.find()) cuts.add(new int[] {m.start(), m.end()});
        }
        cuts.sort((a, b) -> a[0] - b[0]);
        return cuts;
    }

    /** O número de dano mais curto, ou nulo se não é um número de dano ou se já é curto. */
    public static String damage(String name) {
        Matcher m = DAMAGE.matcher(name);
        if (!m.matches()) return null;
        String digits = m.group(2).replace(",", "");
        if (digits.length() < 4 || digits.length() > 18) return null;
        return m.group(1) + SkyTime.number(Digits.large(digits)) + m.group(1) + m.group(3);
    }

    /** Nulo se não é um número de dano. */
    public static Boolean critical(String name) {
        Matcher m = DAMAGE.matcher(name);
        return m.matches() ? (Boolean) !m.group(1).isEmpty() : null;
    }

    public static Arrows arrows(List<String> lore) {
        for (String line : lore) {
            Matcher m = ARROWS.matcher(line.strip());
            if (m.matches()) return new Arrows(m.group(1), (int) number(m.group(2)));
        }
        return null;
    }

    /** O tempo da poção, pelo texto embaixo do Tab; nulo se não há. */
    public static String godPotion(List<String> footer) {
        for (String line : footer) {
            Matcher m = GOD.matcher(line.strip());
            if (m.matches()) return m.group(1).strip();
        }
        return null;
    }

    /** A linha depois de "Cookie Buff". Vazio se o jogador está sem o bônus, nulo se o Tab não fala dele. */
    public static String cookie(List<String> footer) {
        for (int i = 0; i + 1 < footer.size(); i++) {
            if (!footer.get(i).strip().equals("Cookie Buff")) continue;
            String next = footer.get(i + 1).strip();
            return next.matches("[\\w, ]*\\d[\\w, ]*") && !next.startsWith("Not") ? next : "";
        }
        return null;
    }

    public static boolean cake(String chat) { return CAKE.matcher(chat.strip()).matches(); }

    public static boolean quiver(String chat) { return QUIVER.matcher(chat.strip()).matches(); }

    /** O pet que chegou ao nível máximo, ou nulo. */
    public static String grown(String chat) {
        Matcher m = GROWN.matcher(chat.strip());
        return m.matches() && LONG.contains(m.group(1)) == m.group(2).equals("200") ? m.group(1) : null;
    }

    /** Um Jerry escondido apareceu; o próximo só vem depois de seis minutos. */
    public static boolean jerry(String chat) { return JERRY.matcher(chat.replaceAll("§.", "").strip()).matches(); }
}
