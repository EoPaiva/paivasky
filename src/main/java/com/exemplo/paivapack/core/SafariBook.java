package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O histórico do Safari. As partidas ficam uma a uma até {@link #MOST}; os totais e as sequências são somados na hora, então
 * apagar uma partida velha não muda nada. As regras de cada conta vêm do Sparkling Mutuals (LGPL-2.1).
 */
public final class SafariBook {
    public static final int MOST = 400;
    private static final int SPARKLES = 600;
    /** Mais que isto é alguém parado no Safari, não uma partida. */
    public static final long LONGEST = 30 * 60_000;
    /** Só uma partida maior que isto conta para as do dia. */
    private static final long DAILY = 120_000;
    /** Abaixo disto, o tempo só pode ser um erro. */
    public static final long LEAST = 25_000;
    public static final long LEAST_DOOM = 31_000;

    private static final Pattern SPARKLING = Pattern.compile("^SPARKLING!\\s+(?:\\[[^]]* head]\\s*)?(?:\\[[^]]+]\\s*)*(\\w{1,16})\\s+(?:caught|found) a SPARKLING (.+?)!$", Pattern.CASE_INSENSITIVE);
    private static final Pattern FEATHER = Pattern.compile("(?:(\\d+)x |an? )Rainbow Feather");
    private static final Pattern REWARD = Pattern.compile("^\\+([\\d,]+) (Shards|Safari Essence|Hunting Exp)$");
    private static final Pattern DYE = Pattern.compile("(\\w{1,16}) found (?:an? )?Emerald Dye\\b", Pattern.CASE_INSENSITIVE);
    private static final String DYE_STASH = "Since you're in the Critter Safari, the Emerald Dye was sent to your stash!";

    /** Uma brilhante anunciada no chat. @param critter o nome da criatura */
    public record Sparkling(String player, String critter) { }

    public static final class Run {
        public long start;
        public long time;
        public int mode;
        public int size = 1;
        public String hotspot = "";
        /** O que você capturou, com as repetidas. */
        public Map<String, Integer> own = new TreeMap<>();
        /** Tudo o que o grupo garantiu para você: as suas e as divididas. */
        public Map<String, Integer> all = new TreeMap<>();
        public Map<String, Integer> shards = new TreeMap<>();
        public List<String> sparklings = new ArrayList<>();
        public int mine;
        public int feathers;
        /** Bioma -> tempo até ficar pronto no modo jogado. */
        public Map<String, Long> splits = new LinkedHashMap<>();
        /** Quando as 37 estavam garantidas; zero se não ficaram. */
        public long full;
        public long essence;
        public long xp;
        /** Quanto rendeu; negativo sem preço. */
        public double coins = -1;
        /** As nove comidas do chão foram usadas: só assim dá para dizer que não veio Macaw. */
        public boolean fed;
        /** Veio de um log: não se sabe o modo, e ela não entra nas sequências. */
        public boolean old;

        public int caught() { return own.values().stream().mapToInt(Integer::intValue).sum(); }

        public int macaws() { return all.getOrDefault("Macaw", 0); }
    }

    public static final class Sparkle {
        public long at;
        public String player = "";
        public String critter = "";
        public boolean mine;
        /** A primeira desta criatura para o grupo. */
        public boolean fresh;
    }

    /** O que nunca é apagado. */
    public static final class Totals {
        public long runs;
        public long time;
        public long caught;
        public double coins;
        public long mine;
        public int dry;
        public int driest;
        public int noMacaw;
        public int noMacawMost;
        public int same;
        public int sameMost;
        /** Partidas desde a sua última brilhante; negativo enquanto não houve nenhuma. */
        public int since = -1;
        public boolean lastMine;
        /** Uma brilhante sua até cinco partidas depois da anterior, e em duas partidas seguidas. */
        public boolean soon;
        public boolean twice;
        public long day;
        public int today;
        public int dayMost;
        public Map<String, Integer> sparklings = new TreeMap<>();
        public Map<String, Integer> species = new TreeMap<>();
        public Map<String, Double> worth = new TreeMap<>();
        public int dyes;
        public int contests;
        public long lastContest = -1;
    }

    /** O que fica no disco. */
    public static final class Book {
        public List<Run> runs = new ArrayList<>();
        public List<Sparkle> sparkles = new ArrayList<>();
        public Totals totals = new Totals();
        public Map<String, Long> goals = new LinkedHashMap<>();
        /** O perfil já foi somado uma vez: o que ele prova de novo passa a ter aviso. */
        public boolean profiled;
        /** Recompensas por pegar na Miria; negativo antes de ver o menu dela. */
        public int rewards = -1;
        public long rewardAt = -1;
        /** Quando começou cada partida já somada, mesmo as que saíram da lista. */
        public java.util.TreeSet<Long> known = new java.util.TreeSet<>();
    }

    private SafariBook() { }

    // ---- frases

    public static Sparkling sparkling(String text) {
        Matcher m = SPARKLING.matcher(text);
        if (!m.matches()) return null;
        Critter c = SafariList.named(m.group(2));
        return c == null ? null : new Sparkling(m.group(1), c.name());
    }

    /** Quantas Rainbow Feathers vieram nesta frase. */
    public static int feathers(String text) {
        if (text.equals("MACAW! You found a bonus Rainbow Feather!")) return 1;
        if (!text.startsWith("CAPTURE! ") && !text.startsWith("LOOT SHARE! ")) return 0;
        Matcher m = FEATHER.matcher(text);
        return m.find() ? m.group(1) == null ? 1 : Digits.whole(m.group(1)) : 0;
    }

    /** Uma linha do resumo do fim da partida. @return falso se não é uma delas */
    public static boolean summary(Run run, String text) {
        Matcher m = REWARD.matcher(text);
        if (!m.matches()) return false;
        long n = Long.parseLong(m.group(1).replace(",", ""));
        switch (m.group(2)) {
            case "Safari Essence" -> run.essence = n;
            case "Hunting Exp" -> run.xp = n;
            default -> { }
        }
        return true;
    }

    /** O Emerald Dye é seu? O aviso do servidor sobre outra pessoa não vale. */
    public static boolean dye(String text, String me) {
        if (text.equals(DYE_STASH)) return true;
        if (!text.toLowerCase(Locale.ROOT).contains("emerald dye") || !text.matches("(?i)^(?:[A-Z!' ]*DROP!|WOW!|RNG METER|NICE!|You found ).*")) return false;
        Matcher m = DYE.matcher(text);
        if (m.find()) return m.group(1).equalsIgnoreCase("You") || m.group(1).equalsIgnoreCase(me);
        return !text.toLowerCase(Locale.ROOT).contains(" found ") && !text.startsWith("WOW!");
    }

    // ---- guardar

    /** @param known o grupo inteiro já tinha essa brilhante; nulo quando não se sabe */
    public static Sparkle sparkle(Book b, Sparkling of, boolean mine, Boolean known, long now) {
        Sparkle s = new Sparkle();
        s.at = now;
        s.player = of.player();
        s.critter = of.critter();
        s.mine = mine;
        s.fresh = Boolean.FALSE.equals(known) && !b.totals.sparklings.containsKey(of.critter());
        b.sparkles.add(s);
        while (b.sparkles.size() > SPARKLES) b.sparkles.removeFirst();
        Totals t = b.totals;
        t.sparklings.merge(of.critter(), 1, Integer::sum);
        t.same = s.fresh ? 0 : t.same + 1;
        t.sameMost = Math.max(t.sameMost, t.same);
        if (mine) t.mine++;
        return s;
    }

    /** @return falso se a partida não conta: vazia, longa demais ou já guardada */
    public static boolean add(Book b, Run r, ZoneId zone) {
        if (r.time > LONGEST || r.all.isEmpty() && r.essence == 0 || b.runs.stream().anyMatch(o -> o.start == r.start)) return false;
        b.runs.add(r);
        b.known.add(r.start);
        while (b.runs.size() > MOST) b.runs.removeFirst();
        Totals t = b.totals;
        t.runs++;
        t.time += r.time;
        t.caught += r.caught();
        t.dry = r.sparklings.isEmpty() ? t.dry + 1 : 0;
        t.driest = Math.max(t.driest, t.dry);
        // Sem ter usado as nove comidas, não dá para saber se um Macaw viria: a sequência recomeça
        t.noMacaw = r.macaws() == 0 && r.fed ? t.noMacaw + 1 : 0;
        t.noMacawMost = Math.max(t.noMacawMost, t.noMacaw);
        r.own.forEach((c, n) -> t.species.merge(c, n, Integer::sum));
        if (r.time > DAILY) {
            long day = LocalDate.ofInstant(Instant.ofEpochMilli(r.start + r.time), zone).toEpochDay();
            t.today = t.day == day ? t.today + 1 : 1;
            t.day = day;
            t.dayMost = Math.max(t.dayMost, t.today);
        }
        t.soon |= r.mine > 1 || r.mine > 0 && t.since >= 0 && t.since < 5;
        t.twice |= r.mine > 0 && t.lastMine;
        t.since = r.mine > 0 ? 0 : t.since < 0 ? -1 : t.since + 1;
        t.lastMine = r.mine > 0;
        return true;
    }

    /** Dois relógios nunca marcam o começo no mesmo instante. */
    private static final long SAME = 90_000;

    /** Quais destas partidas ainda não estão no histórico. */
    public static List<Run> fresh(Book b, List<Run> found) {
        java.util.TreeSet<Long> known = new java.util.TreeSet<>(b.known);
        for (Run r : b.runs) known.add(r.start);
        List<Run> all = new ArrayList<>();
        for (Run r : found) {
            if (r.time > LONGEST || !known.subSet(r.start - SAME, true, r.start + SAME, true).isEmpty()) continue;
            known.add(r.start);
            all.add(r);
        }
        return all;
    }

    /** Soma partidas tiradas de logs. As sequências ficam como estão: entre uma e outra pode haver partidas que ninguém viu. @return quantas entraram */
    public static int load(Book b, List<Run> found, List<Sparkle> sparkles) {
        List<Run> all = fresh(b, found);
        for (Run r : b.runs) b.known.add(r.start);
        Totals t = b.totals;
        for (Run r : all) {
            b.known.add(r.start);
            b.runs.add(r);
            t.runs++;
            t.time += r.time;
            t.caught += r.caught();
            t.mine += r.mine;
            r.own.forEach((c, n) -> t.species.merge(c, n, Integer::sum));
            for (String s : r.sparklings) t.sparklings.merge(s.substring(s.indexOf(':') + 1), 1, Integer::sum);
        }
        for (Sparkle s : sparkles)
            if (all.stream().anyMatch(r -> s.at >= r.start && s.at <= r.start + LONGEST && r.sparklings.contains(s.player + ":" + s.critter)) && b.sparkles.stream().noneMatch(o -> Math.abs(o.at - s.at) < 10_000 && o.critter.equals(s.critter) && o.player.equals(s.player)))
                b.sparkles.add(s);
        b.runs.sort(java.util.Comparator.comparingLong(r -> r.start));
        b.sparkles.sort(java.util.Comparator.comparingLong(s -> s.at));
        while (b.runs.size() > MOST) b.runs.removeFirst();
        while (b.sparkles.size() > SPARKLES) b.sparkles.removeFirst();
        return all.size();
    }

    /** Soma o valor de uma partida que ainda estava sem preço. @param price o preço de uma unidade: o nome de uma criatura, "feather" ou "essence" */
    public static void price(Book b, Run r, java.util.function.ToDoubleFunction<String> price) {
        if (r.coins >= 0) return;
        Map<String, Double> lines = new HashMap<>();
        double sum = 0;
        for (var e : r.shards.entrySet()) {
            double each = price.applyAsDouble(e.getKey());
            if (each <= 0) return; // falta um preço: tenta de novo depois, em vez de dizer menos do que rendeu
            lines.put(e.getKey(), each * e.getValue());
            sum += each * e.getValue();
        }
        double feather = r.feathers == 0 ? 0 : price.applyAsDouble("feather");
        if (r.feathers > 0 && feather <= 0) return;
        r.coins = sum + feather * r.feathers + Math.max(0, price.applyAsDouble("essence")) * r.essence;
        b.totals.coins += r.coins;
        lines.forEach((c, v) -> b.totals.worth.merge(c, v, Double::sum));
    }

    // ---- contas

    /** Quantas vezes há a coleção inteira. @param found o que o perfil já tinha: prova uma de cada, nunca mais que isso */
    public static int sets(Book b, Set<String> found) { return SafariList.all().stream().mapToInt(c -> times(b, found, c.name())).min().orElse(0); }

    public static int times(Book b, Set<String> found, String critter) { return Math.max(b.totals.sparklings.getOrDefault(critter, 0), found.contains(critter) ? 1 : 0); }

    /** As partidas de um trecho: 0 esta sessão, 1 hoje, 2 a semana, 3 todas as guardadas. */
    public static List<Run> within(Book b, int span, long session, long now, ZoneId zone) {
        long from = switch (span) {
            case 0 -> session;
            case 1 -> LocalDate.ofInstant(Instant.ofEpochMilli(now), zone).atStartOfDay(zone).toInstant().toEpochMilli();
            case 2 -> now - 7 * 86_400_000L;
            default -> 0;
        };
        return b.runs.stream().filter(r -> r.start + r.time >= from).toList();
    }

    /** @param hour moedas por hora de Safari, só das partidas com preço */
    public record Sum(int runs, long time, long average, int caught, int sparklings, int mine, double coins, double hour, int unpriced) { }

    public static Sum sum(List<Run> runs) {
        long time = 0;
        long valid = 0;
        int counted = 0;
        long priced = 0;
        int caught = 0;
        int sparklings = 0;
        int mine = 0;
        int without = 0;
        double coins = 0;
        for (Run r : runs) {
            time += r.time;
            if (r.time > 0 && r.time < 600_000) {
                valid += r.time;
                counted++;
            }
            caught += r.caught();
            sparklings += r.sparklings.size();
            mine += r.mine;
            if (r.coins < 0) without++;
            else {
                coins += r.coins;
                priced += r.time;
            }
        }
        return new Sum(runs.size(), time, counted == 0 ? 0 : valid / counted, caught, sparklings, mine, coins, priced < 60_000 ? Double.NaN : coins * 3_600_000 / priced, without);
    }
}
