package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Há quantas rodadas principais da Experimentation Table não sai um ultrarraro. Só o que o jogo mostrou vale: a carta virada é vista,
 * o resumo da rodada é obtido. A sequência é sempre refeita das rodadas, então uma confirmação atrasada corrige tudo.
 */
public final class Superpairs {
    private static final Pattern BOARD = Pattern.compile("Superpairs \\((\\w+)\\)");
    private static final Pattern STAKES = Pattern.compile("Stakes: (\\w+)");
    private static final Pattern XP = Pattern.compile("([\\d,.]+[kKmM]?) Enchanting Exp");
    private static final Pattern PROGRESS = Pattern.compile("([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?)");
    private static final Pattern CLAIM = Pattern.compile("You claimed the (\\w+) rewards!");
    /** Depois disso, o mesmo tabuleiro aberto já é outra rodada. */
    private static final long LONG = 10 * 60_000;
    /** As linhas do chat com o que veio chegam logo depois do aviso. */
    private static final long LINES = 3000;
    private static final int MOST = 2000;

    /** As dificuldades que podem dar um ultrarraro e os nomes deles. */
    public record Rules(Set<String> stakes, Set<String> ultra, Set<String> other, Map<String, String> codes) {
        public static Rules parse(String text) {
            Rules r = new Rules(new LinkedHashSet<>(), new TreeSet<>(), new TreeSet<>(), new HashMap<>());
            for (String line : text.split("\\R")) {
                String[] f = line.split("\\|", -1);
                if (f[0].equals("E")) r.stakes.add(f[1]);
                else if (f[0].equals("U") || f[0].equals("R")) {
                    (f[0].equals("U") ? r.ultra : r.other).add(f[1]);
                    if (!f[2].isEmpty()) r.codes.put(f[2], f[1]);
                }
            }
            return r;
        }

        /** O nome da lista, ou nulo se não está nela. */
        public String name(String shown, String code) {
            if (codes.containsKey(code)) return codes.get(code);
            return ultra.contains(shown) || other.contains(shown) ? shown : null;
        }
    }

    public static final class Round {
        public long start;
        public String stake = "";
        /** O resultado apareceu. */
        public boolean done;
        /** Acabou sem o mod ver como. */
        public boolean lost;
        /** De Superpairs, ou -1 se não deu para ler. */
        public long xp = -1;
        public boolean exact;
        /** Raros que o tabuleiro mostrou e os que foram recebidos. */
        public Set<String> seen = new LinkedHashSet<>();
        public Set<String> got = new LinkedHashSet<>();
        /** O medidor cheio garantia este. */
        public String sure = "";
        /** O resumo, para o mesmo aberto de novo não virar outra rodada. */
        public int page;
    }

    public static final class Book {
        public List<Round> rounds = new ArrayList<>();
        /** Quando o jogador mandou recomeçar. */
        public List<Long> resets = new ArrayList<>();
        /** O medidor de RNG da mesa, como o menu mostrou. */
        public String pick = "";
        public double stored = -1;
        public double needed = -1;
        public long metered;
        /** Recordes de rodadas antigas demais para guardar. */
        public int oldMisses;
        public long oldXp;
    }

    /** O que a tela quer ver: uma dificuldade e um alvo, vazios para todos. */
    public record View(String stake, String target) {
        public static final View ALL = new View("", "");
    }

    /** Uma seca que acabou. A rodada premiada não é uma das falhas. */
    public record End(Round round, int misses, long xp, int known, boolean sure) { }

    /**
     * @param misses rodadas sem obter e {@code xp} o que elas deram, lido em {@code known} delas
     * @param unseen rodadas desde o último raro que o tabuleiro mostrou
     * @param before falhas de antes de uma rodada que o mod não viu acabar e que pode ter dado o raro
     * @param gaps   rodadas perdidas dentro desta sequência
     */
    public record Streak(int misses, long xp, int known, int unseen, long unseenXp, int before, int gaps, long since) { }

    /** @param attempts todas as que contam, com o XP de todas */
    public record Report(Streak now, List<End> ends, int mostMisses, long mostXp, Round seen, Round got, int attempts, long xp, int known) { }

    private final Rules rules;
    private final Map<Integer, String> cards = new HashMap<>();
    private long touched;
    private long claimed;
    private boolean mine;
    private long told;

    public Superpairs(Rules rules) { this.rules = rules; }

    public static String board(String title) {
        Matcher m = BOARD.matcher(title);
        return m.matches() ? m.group(1) : null;
    }

    private static Round last(Book b) { return b.rounds.isEmpty() ? null : b.rounds.getLast(); }

    private static Round open(Book b) {
        Round r = last(b);
        return r == null || r.done || r.lost ? null : r;
    }

    private Round begin(Book b, String stake, long now) {
        Round before = open(b);
        if (before != null) before.lost = true;
        Round r = new Round();
        r.start = now;
        r.stake = stake;
        if (b.needed > 0 && b.stored >= b.needed) r.sure = b.pick;
        b.rounds.add(r);
        cards.clear();
        while (b.rounds.size() > MOST) {
            Report all = report(b, View.ALL);
            b.oldMisses = all.mostMisses;
            b.oldXp = all.mostXp;
            b.rounds.removeFirst();
        }
        return r;
    }

    /**
     * O tabuleiro aberto, com as cartas viradas que o servidor mandou.
     *
     * @param faces o que cada espaço mostra
     * @param rare  os que são raros; o jogo também avisa por conta própria
     * @return se algo mudou
     */
    public boolean board(Book b, String stake, Map<Integer, String> faces, Set<String> rare, long now) {
        Round r = open(b);
        boolean other = r != null && faces.entrySet().stream().anyMatch(e -> cards.containsKey(e.getKey()) && !cards.get(e.getKey()).equals(e.getValue()));
        boolean fresh = r == null || !r.stake.equals(stake) || other || now - Math.max(touched, r.start) > LONG;
        if (fresh) r = begin(b, stake, now);
        touched = now;
        cards.putAll(faces);
        return r.seen.addAll(rare) || fresh;
    }

    /** Outro minijogo começou: a rodada aberta acabou sem resultado. */
    public boolean other(Book b) {
        Round r = open(b);
        if (r == null) return false;
        r.lost = true;
        return true;
    }

    /** O resumo da rodada. Aberto de novo, ou lido também no chat, continua sendo o mesmo. */
    public boolean result(Book b, List<String> lore, long now) {
        String stake = null;
        long xp = -1;
        Set<String> got = new LinkedHashSet<>();
        boolean rewards = false;
        for (String line : lore) {
            String clean = line.strip();
            Matcher m = STAKES.matcher(clean);
            if (m.matches()) stake = m.group(1);
            else if (clean.equals("Rewards:")) rewards = true;
            else if (rewards && clean.startsWith("+")) {
                long one = xp(clean);
                if (one >= 0) xp = Math.max(xp, 0) + one;
                else got.add(prize(clean));
            }
        }
        if (stake == null || !rewards) return false;
        int page = lore.hashCode();
        Round r = last(b);
        if (r != null && r.page == page && now - Math.max(touched, r.start) < LONG) return false;
        if (r == null || r.done && r.page != 0 || !r.stake.equals(stake)) r = begin(b, stake, now);
        touched = now;
        r.page = page;
        r.done = true;
        r.lost = false;
        if (xp >= 0) {
            r.xp = xp;
            r.exact = true;
        }
        return take(r, got) || true;
    }

    private static long xp(String line) {
        Matcher m = XP.matcher(line);
        return m.find() ? Math.round(Digits.amount(m.group(1))) : -1;
    }

    private static String prize(String line) { return line.substring(1).strip().replaceFirst("^\\[Lvl \\d+] ", "").replaceFirst(" \\((?:Stakes|Pairs)\\)$", ""); }

    /** Quem recebeu também viu, mesmo que a leitura da carta tenha faltado. */
    private boolean take(Round r, Set<String> prizes) {
        boolean news = false;
        for (String p : prizes) {
            String name = rules.name(p, "");
            if (name == null) name = r.seen.contains(p) ? p : null;
            if (name == null) continue;
            news |= r.got.add(name);
            r.seen.add(name);
        }
        return news;
    }

    /** @return se o chat contou algo novo */
    public boolean chat(Book b, String text, long now) {
        String line = text.strip();
        Matcher m = CLAIM.matcher(line);
        if (m.matches()) {
            mine = m.group(1).equals("Superpairs");
            claimed = now;
            told = 0;
            Round r = last(b);
            if (!mine || r == null || r.done || now - Math.max(touched, r.start) > LONG) return false;
            r.done = true;
            r.lost = false;
            return true;
        }
        if (!mine || now - claimed > LINES || !line.startsWith("+")) return false;
        Round r = last(b);
        if (r == null || !r.done || now - Math.max(touched, r.start) > LONG) return false;
        long xp = xp(line);
        if (xp < 0) return take(r, Set.of(prize(line)));
        if (r.exact) return false; // o resumo já disse, e sem arredondar
        told += xp;
        r.xp = told;
        return true;
    }

    /** O ganho da barra de ação, só para uma rodada sem outra leitura. */
    public boolean bar(Book b, String skill, double gained, long now) {
        Round r = last(b);
        if (!mine || !"Enchanting".equals(skill) || gained <= 0 || now - claimed > LINES || r == null || !r.done || r.xp >= 0) return false;
        r.xp = Math.round(gained);
        return true;
    }

    /** O medidor de RNG do menu da mesa. */
    public static boolean meter(Book b, List<String> lore, long now) {
        String pick = "";
        double[] progress = null;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).strip();
            if (line.equals("Selected Drop") && i + 1 < lore.size()) pick = lore.get(i + 1).strip();
            Matcher m = PROGRESS.matcher(line);
            if (progress == null && m.find()) progress = new double[] {Digits.amount(m.group(1)), Digits.amount(m.group(2))};
        }
        if (pick.isEmpty() || progress == null || pick.equals(b.pick) && progress[0] == b.stored && progress[1] == b.needed) return false;
        b.pick = pick;
        b.stored = progress[0];
        b.needed = progress[1];
        b.metered = now;
        return true;
    }

    // ---- a sequência

    private boolean counts(Round r, View v) { return rules.stakes.contains(r.stake) && (v.stake.isEmpty() || v.stake.equals(r.stake)); }

    private boolean hit(Set<String> names, String target) {
        return target.isEmpty() ? names.stream().anyMatch(n -> !rules.other.contains(n)) : names.contains(target);
    }

    public Report report(Book b, View v) {
        int misses = 0, known = 0, unseen = 0, before = 0, gaps = 0, attempts = 0, allKnown = 0;
        long xp = 0, unseenXp = 0, since = 0, all = 0;
        boolean plain = v.equals(View.ALL);
        int mostMisses = plain ? b.oldMisses : 0;
        long mostXp = plain ? b.oldXp : 0;
        List<End> ends = new ArrayList<>();
        Round seen = null, got = null;
        List<Long> resets = b.resets.stream().sorted().toList();
        int reset = 0;
        for (Round r : b.rounds) {
            while (reset < resets.size() && resets.get(reset) <= r.start) {
                misses = known = unseen = before = gaps = 0;
                xp = unseenXp = 0;
                since = resets.get(reset++);
            }
            if (!counts(r, v)) continue;
            boolean showed = hit(r.seen, v.target);
            if (showed) seen = r;
            if (!r.done) {
                if (!r.lost) continue; // ainda em jogo
                gaps++;
                if (showed) { // o raro estava na mesa: pode ter saído
                    before += misses;
                    misses = known = unseen = 0;
                    xp = unseenXp = 0;
                    since = r.start;
                }
                continue;
            }
            attempts++;
            long mine = Math.max(0, r.xp);
            if (r.xp >= 0) allKnown++;
            all += mine;
            if (since == 0) since = r.start;
            if (hit(r.got, v.target)) {
                got = r;
                ends.add(new End(r, misses, xp, known, !r.sure.isEmpty() && r.got.contains(r.sure)));
                misses = known = unseen = before = gaps = 0;
                xp = unseenXp = 0;
                since = 0;
                continue;
            }
            misses++;
            xp += mine;
            if (r.xp >= 0) known++;
            unseen = showed ? 0 : unseen + 1;
            unseenXp = showed ? 0 : unseenXp + mine;
            mostMisses = Math.max(mostMisses, misses);
            mostXp = Math.max(mostXp, xp);
        }
        for (; reset < resets.size(); reset++) {
            misses = known = unseen = before = gaps = 0;
            xp = unseenXp = 0;
            since = resets.get(reset);
        }
        return new Report(new Streak(misses, xp, known, unseen, unseenXp, before, gaps, since), ends, mostMisses, mostXp, seen, got, attempts, all, allKnown);
    }
}
