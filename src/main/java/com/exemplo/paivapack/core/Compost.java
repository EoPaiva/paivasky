package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O Composter do Garden: até quando ele trabalha, o que falta para durar mais, como abastecer gastando menos e em quanto tempo uma melhoria se paga.
 * As regras são as de 27/12/2026: 10 minutos, 4.000 de matéria e 2.000 de combustível por ciclo, gastos aos poucos.
 */
public final class Compost {
    public static final String MATTER = "M";
    public static final String FUEL = "F";
    public static final int TOP = 25;
    private static final double HOUR = 3_600_000;
    private static final Pattern METER = Pattern.compile(".*?([\\d.,]+[kM]?)/([\\d.,]+[kM]?)");
    private static final Pattern SPAN = Pattern.compile("(\\d+)([hms])");
    private static final Pattern READY = Pattern.compile("Compost Available: ([\\d,]+)");
    private static final Pattern COST = Pattern.compile("([\\d,]+)x (.+)|(.+?) x([\\d,]+)|([\\d,]+) (Brass|Copper)|(.+)");
    /** Depois de tantos passos a busca fica com a melhor que achou. */
    private static final int STEPS = 40_000;

    /** As cinco melhorias, com o nome do menu. */
    public enum Up {
        SPEED("Composter Speed"), MULTI("Multi Drop"), FUEL_CAP("Fuel Cap"), MATTER_CAP("Organic Matter Cap"), SAVING("Cost Reduction");

        public final String title;

        Up(String title) { this.title = title; }
    }

    /**
     * @param left quanto falta do ciclo em andamento, em ms; zero se nenhum
     * @param seen quando isto foi lido
     */
    public record Machine(int speed, int multi, int fuelCap, int matterCap, int saving, double matter, double fuel, long left, long seen) {
        public long cycle() { return Math.round(600_000 / (1 + 0.2 * speed)); }

        public double per(String kind) { return (kind.equals(FUEL) ? 2000 : 4000) * (1 - saving / 100.0); }

        public double has(String kind) { return kind.equals(FUEL) ? fuel : matter; }

        public double most(String kind) { return kind.equals(FUEL) ? 100_000 + 30_000.0 * fuelCap : 40_000 + 30_000.0 * matterCap; }

        /** A chance de sair um a mais por ciclo. */
        public double extra() { return 0.03 * multi; }

        public int level(Up up) {
            return switch (up) {
                case SPEED -> speed;
                case MULTI -> multi;
                case FUEL_CAP -> fuelCap;
                case MATTER_CAP -> matterCap;
                case SAVING -> saving;
            };
        }

        public Machine up(Up up) {
            return new Machine(speed + (up == Up.SPEED ? 1 : 0), multi + (up == Up.MULTI ? 1 : 0), fuelCap + (up == Up.FUEL_CAP ? 1 : 0), matterCap + (up == Up.MATTER_CAP ? 1 : 0),
                    saving + (up == Up.SAVING ? 1 : 0), matter, fuel, left, seen);
        }

        public Machine full() { return new Machine(speed, multi, fuelCap, matterCap, saving, most(MATTER), most(FUEL), 0, seen); }

        /** Quanto tempo ela ainda trabalha sem ninguém mexer. */
        public long lasts() { return left + cycle() * Math.min(whole(MATTER), whole(FUEL)); }

        /** Ciclos inteiros que um dos dois ainda paga, depois do que está em andamento. */
        private long whole(String kind) { return (long) Math.max(0, Math.floor((has(kind) - per(kind) * left / cycle()) / per(kind) + 1e-9)); }

        /** O que acaba primeiro. */
        public String limit() { return whole(FUEL) <= whole(MATTER) ? FUEL : MATTER; }

        /** Como ela deve estar agora, se ninguém mexeu desde a leitura. */
        public Machine at(long now) {
            long ran = Math.min(Math.max(0, now - seen), lasts());
            if (ran == 0) return this;
            double cycles = ran / (double) cycle();
            long rest = ran >= lasts() ? 0 : ran < left ? left - ran : cycle() - (ran - left) % cycle();
            return new Machine(speed, multi, fuelCap, matterCap, saving, Math.max(0, matter - cycles * per(MATTER)), Math.max(0, fuel - cycles * per(FUEL)), rest, now);
        }

        /** Quantos ciclos terminam nesse tempo. */
        public long cycles(long ms) {
            long t = Math.min(ms, lasts());
            if (left > 0) return t < left ? 0 : 1 + (t - left) / cycle();
            return t / cycle();
        }

        /** Quanto falta pôr para ela não parar antes desse tempo. */
        public double missing(String kind, long ms) {
            long starts = (long) Math.ceil(Math.max(0, ms - left) / (double) cycle() - 1e-9);
            return Math.max(0, per(kind) * (left / (double) cycle() + starts) - has(kind));
        }

        /** O maior tempo que a capacidade permite, com ela cheia agora. */
        public long longest() {
            double f = left / (double) cycle();
            return left + cycle() * (long) Math.max(0, Math.floor(Math.min((most(MATTER) - f * per(MATTER)) / per(MATTER), (most(FUEL) - f * per(FUEL)) / per(FUEL)) + 1e-9));
        }
    }

    /**
     * Um item que serve para abastecer.
     *
     * @param have  quantos o jogador tem livres
     * @param buy   quanto custa comprar essa quantidade; zero ou menos quando não dá para comprar
     * @param worth o que uma unidade dele renderia se fosse vendida
     */
    public record Source(String id, double gives, long have, LongToDoubleFunction buy, double worth) { }

    /** @param paid o que se gasta comprando  @param value o que valiam os que já eram do jogador */
    public record Pick(String id, long n, long own, double paid, double value) { }

    /** @param proven se todas as combinações foram vistas  @param complete se cobre o que foi pedido */
    public record Mix(List<Pick> picks, double gives, double paid, double value, boolean complete, boolean proven) {
        public double cost() { return paid + value; }
    }

    /** O que o jogo faz com o que passa da capacidade. No Composter, o item que não cabe não entra. */
    public enum Excess { REFUSED, LOST }

    /** O próximo nível, como o menu mostra. */
    public static final class Step {
        public int level;
        public long coin;
        public String label = "Brass";
        public Map<String, Integer> items = new LinkedHashMap<>();
    }

    private static Map<String, Map<String, Double>> table;

    private Compost() { }

    /** Quanto cada item vale, por código, de um dos dois tipos. Valores conferidos na wiki em 27/12/2026. */
    public static synchronized Map<String, Double> gives(String kind) {
        if (table == null) {
            table = Map.of(MATTER, new LinkedHashMap<>(), FUEL, new LinkedHashMap<>());
            try (var in = new BufferedReader(new InputStreamReader(Compost.class.getResourceAsStream("/assets/paivapack/dados/composter.txt"), StandardCharsets.UTF_8))) {
                in.lines().map(l -> l.split("\t")).forEach(c -> table.get(c[1]).put(c[0], Double.parseDouble(c[2])));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return table.get(kind);
    }

    // ---- o menu

    /** "9m 12s" ou "42s", em ms; zero para qualquer outra coisa, como "INACTIVE". */
    public static long time(String text) {
        long ms = 0;
        for (Matcher m = SPAN.matcher(text); m.find();) ms += Long.parseLong(m.group(1)) * (m.group(2).equals("h") ? 3_600_000 : m.group(2).equals("m") ? 60_000 : 1000);
        return ms;
    }

    /** O que há e o quanto cabe, de uma barra do menu; nulo se não é uma. */
    public static double[] meter(List<String> lore) {
        for (String line : lore) {
            Matcher m = METER.matcher(line.strip());
            if (m.matches()) return new double[] {Digits.amount(m.group(1)), Digits.amount(m.group(2))};
        }
        return null;
    }

    /** Quantos estão prontos para pegar, ou -1. */
    public static int ready(List<String> lore) {
        for (String line : lore) {
            Matcher m = READY.matcher(line.strip());
            if (m.matches()) return Digits.whole(m.group(1));
        }
        return -1;
    }

    /** A melhoria com esse nome, "Multi Drop III", e o nível; nulo se não é uma. */
    public static Map.Entry<Up, Integer> up(String name) {
        for (Up u : Up.values()) {
            if (name.equals(u.title)) return Map.entry(u, 0);
            if (!name.startsWith(u.title + " ")) continue;
            String level = name.substring(u.title.length() + 1);
            int n = level.matches("\\d{1,2}") ? Integer.parseInt(level) : Roman.of(level);
            return n > 0 && n <= TOP ? Map.entry(u, n) : null;
        }
        return null;
    }

    /** O preço do próximo nível, escrito no próprio botão; nulo no último. */
    public static Step step(int level, List<String> lore) {
        Step step = new Step();
        step.level = level + 1;
        boolean inside = false;
        for (String line : lore) {
            String text = line.strip();
            if (text.equals("Upgrade Cost:")) inside = true;
            else if (inside && text.isEmpty()) break;
            else if (inside) {
                Matcher m = COST.matcher(text);
                if (!m.matches()) continue;
                if (m.group(6) != null) {
                    step.coin = Digits.whole(m.group(5));
                    step.label = m.group(6);
                } else if (m.group(2) != null) step.items.merge(m.group(2), Digits.whole(m.group(1)), Integer::sum);
                else if (m.group(3) != null) step.items.merge(m.group(3), Digits.whole(m.group(4)), Integer::sum);
                else step.items.merge(m.group(7), 1, Integer::sum);
            }
        }
        return step.coin == 0 && step.items.isEmpty() ? null : step;
    }

    // ---- abastecer

    /**
     * A mistura mais barata que cobre o que falta.
     *
     * @param room quanto ainda cabe
     * @param mine gastar primeiro o que o jogador já tem, sem contar o que ele renderia vendido
     */
    public static Mix cover(List<Source> all, double need, double room, Excess excess, boolean mine) {
        if (need <= 0) return new Mix(List.of(), 0, 0, 0, true, true);
        List<Source> from = all.stream().filter(s -> s.gives > 0 && (s.have > 0 || s.buy.applyAsDouble(1) > 0) && (excess == Excess.LOST || s.gives <= room + 1e-6))
                .sorted(Comparator.comparingDouble((Source s) -> each(s, need, mine)).thenComparing(s -> s.id)).toList();
        Hunt hunt = new Hunt(from, need, excess == Excess.LOST ? Double.MAX_VALUE : room, mine);
        hunt.greedy();
        hunt.go(0, need, 0, 0);
        return hunt.done();
    }

    private static double cost(Source s, long n, boolean mine) {
        long own = Math.min(n, s.have);
        double paid = n > own ? s.buy.applyAsDouble(n - own) : 0;
        if (n > own && paid <= 0) return Double.POSITIVE_INFINITY;
        return paid + own * s.worth * (mine ? 1e-6 : 1); // o que é do jogador só desempata
    }

    private static double each(Source s, double need, boolean mine) {
        long n = Math.max(1, (long) Math.ceil(need / s.gives));
        double c = cost(s, n, mine);
        return c == Double.POSITIVE_INFINITY ? cost(s, 1, mine) / s.gives : c / (n * s.gives);
    }

    private static final class Hunt {
        final List<Source> from;
        final double need;
        final double room;
        final boolean mine;
        final long[] now;
        long[] best;
        double least = Double.POSITIVE_INFINITY;
        double most;
        int steps;

        Hunt(List<Source> from, double need, double room, boolean mine) {
            this.from = from;
            this.need = need;
            this.room = room;
            this.mine = mine;
            now = new long[from.size()];
        }

        private void keep(long[] n, double cost, double gives) {
            boolean covers = gives >= need - 1e-6;
            boolean had = most >= need - 1e-6;
            if (covers ? had && cost >= least - 1e-6 : had || gives < most || gives == most && cost >= least) return;
            best = n.clone();
            least = cost;
            most = gives;
        }

        /** Aos poucos, sempre pelo que custa menos por unidade: acha logo uma boa, para a busca cortar o resto. */
        void greedy() {
            long[] n = new long[from.size()];
            double sum = 0;
            double total = 0;
            for (int turn = 0; turn < 200 && sum < need - 1e-6; turn++) {
                int pick = -1;
                long add = 0;
                double rate = Double.POSITIVE_INFINITY;
                double more = 0;
                for (int i = 0; i < from.size(); i++) {
                    Source s = from.get(i);
                    long k = Math.max(1, (long) Math.floor(Math.min(need - sum, need / 20) / s.gives));
                    if (sum + k * s.gives > room + 1e-6) k = (long) Math.floor((room - sum + 1e-6) / s.gives);
                    if (k < 1) continue;
                    double c = cost(s, n[i] + k, mine) - cost(s, n[i], mine);
                    double r = c / Math.min(k * s.gives, need - sum);
                    if (r < rate) {
                        rate = r;
                        pick = i;
                        add = k;
                        more = c;
                    }
                }
                if (pick < 0) break;
                n[pick] += add;
                sum += add * from.get(pick).gives;
                total += more;
            }
            if (sum > 0) keep(n, total, sum);
        }

        /** Todas as combinações, da mais barata por unidade em diante. */
        void go(int i, double rest, double cost, double gives) {
            if (++steps > STEPS || cost >= least && most >= need - 1e-6) return;
            if (rest <= 1e-6 || i == from.size()) {
                if (gives > 0) keep(now, cost, gives);
                return;
            }
            Source s = from.get(i);
            long top = (long) Math.ceil(rest / s.gives - 1e-9);
            top = Math.min(top, (long) Math.floor((room - gives + 1e-6) / s.gives));
            if (s.buy.applyAsDouble(1) <= 0) top = Math.min(top, s.have);
            for (long n = top; n >= 0 && steps <= STEPS; n--) {
                now[i] = n;
                go(i + 1, rest - n * s.gives, cost + cost(s, n, mine), gives + n * s.gives);
            }
            now[i] = 0;
        }

        Mix done() {
            List<Pick> picks = new ArrayList<>();
            double paid = 0;
            double value = 0;
            for (int i = 0; best != null && i < best.length; i++) {
                if (best[i] == 0) continue;
                Source s = from.get(i);
                long own = Math.min(best[i], s.have);
                double coins = best[i] > own ? s.buy.applyAsDouble(best[i] - own) : 0;
                picks.add(new Pick(s.id, best[i], own, coins, own * s.worth));
                paid += coins;
                value += own * s.worth;
            }
            return new Mix(List.copyOf(picks), most, paid, value, most >= need - 1e-6, steps <= STEPS);
        }
    }

    // ---- quanto rende

    /** @param sure o que sai com certeza  @param mean o que sai em média  @param margin a venda menos o que foi gasto na máquina */
    public record Yield(long sure, double mean, double margin) { }

    public static double mean(long cycles, double extra) { return cycles * (1 + extra); }

    /** @param matter e @param fuel quanto custa uma unidade de cada um  @param sale o que sobra de um Compost vendido */
    public static Yield crop(Machine m, long ms, double matter, double fuel, double sale) {
        long n = m.cycles(ms);
        double mean = mean(n, m.extra());
        return new Yield(n, mean, mean * sale - n * (m.per(MATTER) * matter + m.per(FUEL) * fuel));
    }

    /** Quanto a margem por hora aumenta com o próximo nível, abastecendo cheio e voltando depois desse tempo. */
    public static double gain(Machine m, Up up, long ms, double matter, double fuel, double sale) {
        return (crop(m.up(up).full(), ms, matter, fuel, sale).margin - crop(m.full(), ms, matter, fuel, sale).margin) / (ms / HOUR);
    }

    /** Em quantas horas o investimento volta, ou NaN quando não volta. */
    public static double payback(double coins, double perHour) { return perHour > 0 && coins >= 0 ? coins / perHour : Double.NaN; }
}
