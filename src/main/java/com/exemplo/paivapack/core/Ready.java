package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dá para passar? A conta usa só o que o jogador já fez: o dano que ele deu nos bosses e as notas que tirou nas dungeons. */
public final class Ready {
    public enum Verdict { EASY, CAREFUL, NOT_YET, UNKNOWN }

    /** @param hit quanto ele tira por segundo, ou zero se o menu não disse */
    public record Boss(String name, double health, double hit) { }

    /** @param time quanto a luta leva, em segundos; @param alive quantos segundos o jogador aguenta sem se curar, ou zero se não se sabe */
    public record Fight(Verdict verdict, double time, double alive) { }

    /** @param from o andar de onde a conta saiu; @param score a média das últimas; @param deaths mortes do jogador por corrida */
    public record Floor(Verdict verdict, String from, int runs, double score, long time, double deaths) { }

    public static final List<String> SLAYERS = List.of("Revenant Horror", "Tarantula Broodfather", "Sven Packmaster", "Voidgloom Seraph", "Inferno Demonlord", "Riftstalker Bloodfiend");
    public static final List<String> FLOORS = List.of("F1", "F2", "F3", "F4", "F5", "F6", "F7", "M1", "M2", "M3", "M4", "M5", "M6", "M7");
    private static final Pattern NAME = Pattern.compile("(?:" + String.join("|", SLAYERS) + ") (?:IV|V|I{1,3})");
    private static final Pattern HEALTH = Pattern.compile("Health: ([\\d,.]+[kKmMbB]?)❤?");
    private static final Pattern HIT = Pattern.compile("Damage: ([\\d,.]+[kKmMbB]?)(?: per second|/s)?");
    private static final double QUICK = 60;
    private static final double LONG = 150;
    private static final double FRAIL = 4;
    private static final double SAFE = 10;
    private static final int LAST = 5;
    private static final int ENOUGH = 3;

    private Ready() { }

    /** @return o boss que este botão do menu de slayer descreve, ou nulo */
    public static Boss boss(String name, List<String> lore) {
        if (!NAME.matcher(name.strip()).matches()) return null;
        double health = 0;
        double hit = 0;
        for (String line : lore) {
            Matcher h = HEALTH.matcher(line.strip());
            Matcher d = HIT.matcher(line.strip());
            if (h.matches()) health = Digits.amount(h.group(1).toLowerCase(java.util.Locale.ROOT));
            else if (d.matches()) hit = Digits.amount(d.group(1).toLowerCase(java.util.Locale.ROOT));
        }
        return health <= 0 ? null : new Boss(name.strip(), health, hit);
    }

    /** @param damage o que o jogador tira deste tipo de boss por segundo; @param life a vida efetiva dele, ou zero */
    public static Fight fight(double health, double hit, double damage, double life) {
        if (health <= 0 || damage <= 0) return new Fight(Verdict.UNKNOWN, 0, 0);
        double time = health / damage;
        double alive = hit > 0 && life > 0 ? life / hit : 0;
        boolean known = alive > 0;
        Verdict v = time > LONG || known && alive < FRAIL ? Verdict.NOT_YET : time > QUICK || known && alive < SAFE ? Verdict.CAREFUL : Verdict.EASY;
        return new Fight(v, time, alive);
    }

    /** O dano novo pesa mais, porque o equipamento melhora. */
    public static double learn(double before, double now) { return before <= 0 ? now : before * 0.6 + now * 0.4; }

    /** @param me o nome do jogador, para contar só as mortes dele */
    public static Floor floor(List<RunLog.Run> runs, String floor, String me) {
        Floor here = of(runs, floor, me);
        if (here != null) return here;
        int at = FLOORS.indexOf(floor);
        Floor before = at <= 0 ? null : of(runs, FLOORS.get(at - 1), me);
        if (before == null) return new Floor(Verdict.UNKNOWN, "", 0, 0, 0, 0);
        return new Floor(before.verdict == Verdict.EASY ? Verdict.CAREFUL : Verdict.NOT_YET, before.from, before.runs, before.score, before.time, before.deaths);
    }

    private static Floor of(List<RunLog.Run> all, String floor, String me) {
        List<RunLog.Run> runs = all.stream().filter(r -> r.floor.equals(floor) && r.score > 0).toList();
        if (runs.size() < ENOUGH) return null;
        List<RunLog.Run> last = runs.subList(Math.max(0, runs.size() - LAST), runs.size());
        double score = last.stream().mapToInt(r -> r.score).average().orElse(0);
        double deaths = last.stream().mapToLong(r -> r.falls.stream().filter(f -> f.who().equals(me)).count()).average().orElse(0);
        long time = (long) last.stream().mapToLong(r -> r.time).average().orElse(0);
        Verdict v = score >= 270 && deaths <= 1 ? Verdict.EASY : score >= 230 && deaths <= 2 ? Verdict.CAREFUL : Verdict.NOT_YET;
        return new Floor(v, floor, runs.size(), score, time, deaths);
    }
}
