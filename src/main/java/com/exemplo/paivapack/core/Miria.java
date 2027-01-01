package com.exemplo.paivapack.core;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O concurso da Miria: a janela de 20 minutos, a pontuação do quadro e as recompensas guardadas. Conferido no Sparkling Mutuals (LGPL-2.1). */
public final class Miria {
    public static final int WINDOW = 1200;
    private static final int FIRST = 15 * 60;
    /** Os últimos segundos da janela, em que um acabou e o outro não começou. */
    private static final int GAP = 30;
    /** O quadro ainda pode mostrar o concurso anterior. */
    private static final int STALE = 10;
    public static final int FULL = 28;
    private static final int NEAR = 26;
    /** Com isto o concurso rende uma recompensa. */
    public static final int LEAST = 50;
    /** A faixa Uncommon, a primeira que dá o ticket. */
    private static final int TICKET = 250;
    private static final int FIRST_CLASS = 5000;
    private static final Set<String> TIERS = Set.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL");
    private static final Set<String> TOP = Set.of("LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL");
    private static final Pattern HEADER = Pattern.compile("^miria['’]s contest(?=\\s|:|$)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROW = Pattern.compile("^\\s*([A-Za-z]+)\\s+with\\s+([\\d.,]+)([kKmM]?)\\b.*");
    private static final Pattern RESULT = Pattern.compile("^\\[NPC] Miria: You earned a total of ([\\d,]+) points!$");
    private static final Pattern AWARDS = Pattern.compile("You have (\\d+) unclaimed awards?!");

    public record Score(String tier, int points) {
        /** Já garante o ticket. @param best o de primeira classe, e não o comum */
        public boolean ticket(boolean best) { return best ? TOP.contains(tier) || points >= FIRST_CLASS : !tier.equals("COMMON"); }

        /** Já garante a medalha Common, a primeira que rende recompensa. */
        public boolean medal() { return !tier.equals("COMMON") || points >= LEAST; }

        /** Quantos pontos faltam para o ticket. @param best o de primeira classe, e não o comum */
        public int toTicket(boolean best) { return ticket(best) ? 0 : Math.max(0, (best ? FIRST_CLASS : TICKET) - points); }
    }

    private Miria() { }

    /** Um número por concurso, diferente em cada dia. @param now a hora do computador */
    public static long window(LocalDateTime now) { return Math.floorDiv(now.toEpochSecond(ZoneOffset.UTC) - FIRST, WINDOW); }

    private static int into(LocalDateTime now) { return (int) Math.floorMod(now.toEpochSecond(ZoneOffset.UTC) - FIRST, (long) WINDOW); }

    /** Quanto falta para acabar; zero entre um e outro. */
    public static int left(LocalDateTime now) { return Math.max(0, WINDOW - GAP - into(now)); }

    public static int next(LocalDateTime now) { return WINDOW - into(now); }

    public static boolean fresh(LocalDateTime now) { return into(now) >= STALE && left(now) > 0; }

    /** @param lines o quadro do lado ou o Tab, de cima para baixo @return nulo sem o concurso */
    public static Score score(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (!HEADER.matcher(lines.get(i).strip()).find()) continue;
            for (int j = i + 1; j < Math.min(lines.size(), i + 3); j++) {
                String line = lines.get(j);
                if (line.toLowerCase(Locale.ROOT).contains("contest")) break;
                Matcher m = ROW.matcher(line);
                if (!m.matches() || !TIERS.contains(m.group(1).toUpperCase(Locale.ROOT))) continue;
                double n;
                try {
                    n = Double.parseDouble(m.group(2).replace(",", ""));
                } catch (NumberFormatException wrong) {
                    continue;
                }
                n *= switch (m.group(3).toLowerCase(Locale.ROOT)) { case "k" -> 1000; case "m" -> 1_000_000; default -> 1; };
                return new Score(m.group(1).toUpperCase(Locale.ROOT), (int) Math.round(n));
            }
            return null;
        }
        return null;
    }

    /** O resultado que a Miria diz; negativo se não é a frase. */
    public static int result(String text) {
        Matcher m = RESULT.matcher(text);
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** O concurso de que ela fala: o que acabou agora ou o de antes. Negativo longe do fim de um. */
    public static long resultWindow(LocalDateTime now) { return left(now) == 0 ? window(now) : into(now) < 30 ? window(now) - 1 : -1; }

    /** Quantas recompensas o menu dela mostra; negativo se o item não é esse. */
    public static int rewards(String name, List<String> lore) {
        if (!name.strip().equals("Claim your rewards!") || !lore.contains("Previous contests") || lore.stream().noneMatch(l -> l.startsWith("Daily Bonus claimed:"))) return -1;
        boolean none = lore.contains("You don't have any rewards to claim!");
        int found = -1;
        for (String l : lore) {
            Matcher m = AWARDS.matcher(l);
            if (!m.matches()) continue;
            if (none || found >= 0) return -1;
            found = Integer.parseInt(m.group(1));
        }
        return none ? 0 : found;
    }

    /** Este número pede um aviso? Um em 26 ou 27, outro em 28, e nenhum repetido enquanto não descer. @param before o número anterior, ou negativo */
    public static boolean warns(int before, int now) { return now >= FULL ? before < FULL : now >= NEAR && before < NEAR; }

    /** Mais um concurso feito, uma vez só. */
    public static void count(SafariBook.Book b, long window, int points) {
        if (points < LEAST || window <= b.totals.lastContest) return;
        b.totals.lastContest = window;
        b.totals.contests++;
    }

    /** O concurso acabou com pontos: mais uma recompensa, uma vez só. @return verdadeiro se o número mudou */
    public static boolean finished(SafariBook.Book b, long window, int points) {
        if (window < 0 || window <= b.rewardAt) return false;
        b.rewardAt = window;
        if (points < LEAST || b.rewards < 0 || b.rewards >= FULL) return false;
        b.rewards++;
        return true;
    }
}
