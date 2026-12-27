package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.Compost.Excess;
import com.exemplo.paivapack.core.Compost.Machine;
import com.exemplo.paivapack.core.Compost.Mix;
import com.exemplo.paivapack.core.Compost.Source;
import com.exemplo.paivapack.core.Compost.Step;
import com.exemplo.paivapack.core.Compost.Up;
import com.exemplo.paivapack.core.Compost.Yield;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que pôr na máquina para ela durar até o jogador voltar, e o que isso rende.
 *
 * @param after  a máquina depois de abastecida
 * @param asked  quanto ela deve durar, em ms
 * @param yield  o que sai nesse tempo; a margem é NaN quando falta algum preço
 * @param matter e {@code fuel} o que comprar de cada tipo
 */
public record CompostPlan(Machine now, Machine after, long asked, Mix matter, Mix fuel, Yield yield, List<Raise> raises) {
    /** Encher até o último ponto pediria itens minúsculos e caros. */
    private static final double FULL = 0.98;
    private static final Pattern SPAN = Pattern.compile("(?:(\\d{1,3})\\s*h)?\\s*(?:(\\d{1,4})\\s*(?:m|min)?)?");
    private static final Pattern CLOCK = Pattern.compile("(\\d{1,2}):(\\d{2})");

    /**
     * Uma melhoria comparada com o que a máquina é hoje.
     *
     * @param coins   os itens, em moedas; NaN sem preço
     * @param perHour quanto a margem aumenta por hora; NaN sem preço
     * @param back    em quantas horas volta, sem contar o Brass; NaN se não volta
     */
    public record Raise(Up up, Step step, double coins, double perHour, double back) { }

    /** Quanto o jogador vai ficar fora: "8h", "1h30", "45m" ou a hora de voltar, "22:30". @return em ms, ou -1 */
    public static long span(String text, LocalTime now) {
        String clean = text.strip().toLowerCase(java.util.Locale.ROOT);
        Matcher clock = CLOCK.matcher(clean);
        if (clock.matches()) {
            int hour = Integer.parseInt(clock.group(1));
            int minute = Integer.parseInt(clock.group(2));
            if (hour > 23 || minute > 59) return -1;
            long ms = now.until(LocalTime.of(hour, minute), ChronoUnit.MILLIS);
            return ms <= 0 ? ms + 86_400_000 : ms;
        }
        if (clean.matches("\\d{1,3}")) clean += "h"; // só um número são horas
        Matcher m = SPAN.matcher(clean);
        if (clean.isEmpty() || !m.matches()) return -1;
        long ms = (m.group(1) == null ? 0 : Long.parseLong(m.group(1)) * 3_600_000) + (m.group(2) == null ? 0 : Long.parseLong(m.group(2)) * 60_000);
        return ms > 0 ? ms : -1;
    }

    /**
     * @param fill  encher, em vez de cobrir só o tempo pedido
     * @param stock o que está livre, já sem o que os visitantes pedem
     * @param mine  gastar primeiro o que já é do jogador
     * @param code  o código de um item pelo nome
     */
    public static CompostPlan of(Machine m, long asked, boolean fill, Map<String, Long> stock, Visits.Rates rates, boolean mine, Map<Up, Step> steps, Function<String, String> code) {
        Mix matter = mix(m, Compost.MATTER, asked, fill, stock, rates, mine);
        Mix fuel = mix(m, Compost.FUEL, asked, fill, stock, rates, mine);
        Machine after = new Machine(m.speed(), m.multi(), m.fuelCap(), m.matterCap(), m.saving(), m.matter() + matter.gives(), m.fuel() + fuel.gives(), m.left(), m.seen());
        double each = Math.max(rates.sell("COMPOST", 64), 0) / 64;
        double dirt = unit(matter, Compost.MATTER, rates);
        double burn = unit(fuel, Compost.FUEL, rates);
        double sale = each > 0 ? each : Double.NaN;
        List<Raise> raises = new ArrayList<>();
        steps.forEach((up, step) -> {
            double coins = 0;
            for (var need : step.items.entrySet()) {
                double price = rates.buy(code.apply(need.getKey()), need.getValue());
                coins += price > 0 ? price : Double.NaN;
            }
            double more = Compost.gain(m, up, asked, dirt, burn, sale);
            raises.add(new Raise(up, step, coins, more, Compost.payback(coins, more)));
        });
        return new CompostPlan(m, after, asked, matter, fuel, Compost.crop(after, asked, dirt, burn, sale), List.copyOf(raises));
    }

    private static Mix mix(Machine m, String kind, long asked, boolean fill, Map<String, Long> stock, Visits.Rates rates, boolean mine) {
        double room = Math.max(0, m.most(kind) - m.has(kind));
        double need = fill ? room * FULL : Math.min(m.missing(kind, asked), room * FULL);
        List<Source> all = new ArrayList<>();
        Compost.gives(kind).forEach((id, gives) -> {
            long have = stock.getOrDefault(id, 0L);
            all.add(new Source(id, gives, have, n -> rates.buy(id, n), rates.sell(id, 1)));
        });
        return Compost.cover(all, need, room, Excess.REFUSED, mine);
    }

    /** Quanto custa um ponto: pelo que foi escolhido ou, com a máquina já abastecida, pelo mais barato à venda. */
    private static double unit(Mix mix, String kind, Visits.Rates rates) {
        if (mix.gives() > 0 && mix.cost() > 0) return mix.cost() / mix.gives();
        double least = Double.NaN;
        for (var e : Compost.gives(kind).entrySet()) {
            long n = (long) Math.ceil(20_000 / e.getValue());
            double price = rates.buy(e.getKey(), n) / (n * e.getValue());
            if (price > 0 && !(price >= least)) least = price;
        }
        return least;
    }

    public double paid() { return matter.paid() + fuel.paid(); }

    /** A capacidade não deixa durar o tempo pedido, ou não há item que baste. */
    public boolean falls() { return after.lasts() < asked; }

    /** O que pôr, na ordem do que mais rende. */
    public Map<String, Compost.Pick> picks() {
        Map<String, Compost.Pick> all = new LinkedHashMap<>();
        for (Mix m : List.of(matter, fuel)) for (Compost.Pick p : m.picks()) all.put(p.id(), p);
        return all;
    }
}
