package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.Terminal.Cell;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chocolate Factory: qual melhoria rende mais por chocolate gasto. Conta e lugares conferidos com o Skyblocker (LGPL-3.0). */
public final class Chocolate {
    public record Upgrade(int slot, double cost, double gain) { }

    private static final Pattern OWNED = Pattern.compile("([\\d,]+) Chocolate");
    private static final Pattern PER_SECOND = Pattern.compile("([\\d,.]+) Chocolate per second");
    private static final Pattern RABBIT = Pattern.compile("\\+([\\d,.]+) Chocolate per second");
    private static final Pattern COACH = Pattern.compile("\\+([\\d.]+)x Chocolate per second");
    private static final Pattern MULTIPLIER = Pattern.compile("Total Multiplier: ([\\d.]+)x");
    private static final Pattern COST = Pattern.compile("Cost\\s+([\\d,]+) Chocolate");
    private static final int COACH_SLOT = 41;

    private Chocolate() { }

    /** Da melhor para a pior. O texto de cada quadrado é o nome e, embaixo, a descrição. */
    public static List<Upgrade> upgrades(List<Cell> cells) {
        String production = text(cells, 45);
        double multiplier = first(MULTIPLIER, production, 1);
        double perSecond = first(PER_SECOND, production, 0);
        List<Upgrade> all = new ArrayList<>();
        for (Cell c : cells) {
            boolean coach = c.slot() == COACH_SLOT;
            if (!coach && (c.slot() < 28 || c.slot() > 34) || !c.item().equals("player_head")) continue;
            double cost = first(COST, c.name(), 0);
            // A descrição diz quanto dá agora e quanto dará; quem ainda não foi contratado só tem o segundo número
            List<Double> gains = numbers(coach ? COACH : RABBIT, c.name());
            if (cost <= 0 || gains.isEmpty()) continue;
            double more = gains.size() == 1 ? gains.getFirst() : gains.get(1) - gains.getFirst();
            double gain = coach ? perSecond / multiplier * more : more * multiplier;
            if (gain > 0) all.add(new Upgrade(c.slot(), cost, gain));
        }
        all.sort(Comparator.comparingDouble(u -> u.cost / u.gain));
        return all;
    }

    public static double owned(List<Cell> cells) { return first(OWNED, text(cells, 13), 0); }

    /** Coelhos perdidos, que somem se ninguém clicar. */
    public static List<Integer> strays(List<Cell> cells) {
        return cells.stream().filter(c -> c.slot() < 27 && c.item().equals("player_head")
                && (c.name().startsWith("CLICK ME!") || c.name().startsWith("Golden Rabbit"))).map(Cell::slot).toList();
    }

    /** Quanto falta para poder pagar. */
    public static double seconds(double cost, List<Cell> cells) {
        double perSecond = first(PER_SECOND, text(cells, 45), 0);
        return perSecond <= 0 ? -1 : Math.max(0, (cost - owned(cells)) / perSecond);
    }

    private static String text(List<Cell> cells, int slot) {
        return cells.stream().filter(c -> c.slot() == slot).map(Cell::name).findFirst().orElse("");
    }

    private static double first(Pattern p, String text, double other) {
        List<Double> all = numbers(p, text);
        return all.isEmpty() ? other : all.getFirst();
    }

    private static List<Double> numbers(Pattern p, String text) {
        List<Double> all = new ArrayList<>();
        for (Matcher m = p.matcher(text); m.find();) all.add(Digits.real(m.group(1)));
        return all;
    }
}
