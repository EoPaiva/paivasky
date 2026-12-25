package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que dá para fazer uma vez por dia no SkyBlock, e o que o jogador já fez hoje. */
public final class Daily {
    /** @param done quantas já foram @param back quando volta, ou zero se ainda falta fazer @param command para ir até lá, ou vazio @param own se foi o jogador que criou */
    public record Task(String id, String name, int done, int of, long back, String command, boolean own) {
        public boolean ready() { return done < of; }
    }

    private static final String KEY = "hoje.";
    private static final String OWN = KEY + "meu.";
    private static final long DAY = 24 * 3_600_000L;
    /** O relógio do Hypixel. O dia dele vira à meia-noite de Nova York. */
    private static final ZoneId SERVER = ZoneId.of("America/New_York");
    private static final int COMMISSIONS = 4;
    private static final Pattern FETCHUR = Pattern.compile("\\[NPC] Fetchur: (?:thanks thats probably what i needed|come back another time, maybe tmrw)");
    private static final Pattern PUZZLER = Pattern.compile("Puzzler gave you [\\d,]+ Mithril Powder for solving the puzzle!");
    private static final Pattern EXPERIMENT = Pattern.compile("You claimed the (Superpairs|Chronomatron|Ultrasequencer) rewards!");
    private static final Pattern COMMISSION = Pattern.compile("[^:]+ Commission Complete! Visit the King.*");
    private static final List<String> EXPERIMENTS = List.of("Chronomatron", "Ultrasequencer", "Superpairs");

    private Daily() { }

    /** O começo do dia do servidor em que este instante está. */
    public static long start(long now) { return day(now).atStartOfDay(SERVER).toInstant().toEpochMilli(); }

    private static long next(long now) { return day(now).plusDays(1).atStartOfDay(SERVER).toInstant().toEpochMilli(); }

    private static LocalDate day(long now) { return LocalDate.ofInstant(Instant.ofEpochMilli(now), SERVER); }

    /** Anota o que a mensagem diz que foi feito. */
    public static void hear(Notebook book, String text, long now) {
        String line = text.strip();
        if (FETCHUR.matcher(line).matches()) book.set(KEY + "fetchur", now);
        else if (PUZZLER.matcher(line).matches()) book.set(KEY + "puzzler", now);
        else if (COMMISSION.matcher(line).matches()) {
            if (book.get(KEY + "comissoes.quando") < start(now)) book.set(KEY + "comissoes", 0);
            book.set(KEY + "comissoes.quando", now);
            book.add(KEY + "comissoes", 1);
        } else {
            Matcher m = EXPERIMENT.matcher(line);
            if (m.matches()) book.set(KEY + m.group(1).toLowerCase(Locale.ROOT), now);
        }
    }

    /** Tudo o que há para hoje; o que falta vem primeiro. @param own as tarefas que o jogador criou */
    public static List<Task> tasks(Notebook book, List<String> own, long now) {
        List<Task> all = new ArrayList<>();
        long day = start(now);
        int commissions = book.get(KEY + "comissoes.quando") < day ? 0 : (int) Math.min(COMMISSIONS, book.get(KEY + "comissoes"));
        all.add(new Task("comissoes", t("Comissões com bônus", "Bonus commissions"), commissions, COMMISSIONS, commissions < COMMISSIONS ? 0 : next(now), "warp mines", false));
        all.add(once(book, "fetchur", "Fetchur", day, next(now), "warp mines", false));
        for (String each : EXPERIMENTS) all.add(after(book, each.toLowerCase(Locale.ROOT), each, now));
        Task puzzler = after(book, "puzzler", "Puzzler", now);
        all.add(new Task(puzzler.id, puzzler.name, puzzler.done, 1, puzzler.back, "warp mines", false));
        for (String text : own) all.add(once(book, "meu." + text, text, day, next(now), "", true));
        all.sort((a, b) -> a.ready() == b.ready() ? Long.compare(a.back, b.back) : a.ready() ? -1 : 1);
        return all;
    }

    private static Task once(Notebook book, String id, String name, long day, long next, String command, boolean own) {
        boolean done = book.get(KEY + id) >= day;
        return new Task(id, name, done ? 1 : 0, 1, done ? next : 0, command, own);
    }

    /** O que volta 24 horas depois de feito, e não à meia-noite. */
    private static Task after(Notebook book, String id, String name, long now) {
        long at = book.get(KEY + id);
        boolean done = at > 0 && now < at + DAY;
        return new Task(id, name, done ? 1 : 0, 1, done ? at + DAY : 0, "", false);
    }

    /** O jogador marcou ou desmarcou com um clique. */
    public static void flip(Notebook book, Task task, long now) {
        if (!task.ready()) {
            book.remove(KEY + task.id);
            return;
        }
        if (task.id.equals("comissoes")) {
            book.set(KEY + "comissoes.quando", now);
            book.set(KEY + "comissoes", COMMISSIONS);
        } else book.set(KEY + task.id, now);
    }

    public static void forget(Notebook book, String own) { book.remove(OWN + own); }
}
