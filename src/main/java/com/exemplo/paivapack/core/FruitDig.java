package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * O jogo das frutas do carnaval: um campo de 7 por 7 com frutas, bombas e rum. Sorteia campos que combinam com as pistas
 * e escolhe onde cavar. Ideia do SkyHanni (LGPL-2.1); os pesos foram medidos em centenas de partidas simuladas, sempre com a
 * pá do tesouro, que rendeu 50% mais que cavar ao acaso.
 */
public final class FruitDig {
    public static final int SIZE = 7;
    public static final int DIGS = 15;
    /** Quanto pesa multiplicar a próxima fruta, perder as vizinhas para uma bomba e aprender sobre casas novas. */
    private static final double SETUP = 0.5;
    private static final double LOSS = 0.1;
    private static final double NEWS = 5;
    private static final int STEPS = 40_000;
    private static final int WARM = 8_000;
    private static final int EACH = 8;
    /** Quanto o sorteio resiste a quebrar uma pista. */
    private static final double HARD = 2.2;

    public enum Thing {
        MANGO("Mango", 300, 10), APPLE("Apple", 100, 8), WATERMELON("Watermelon", 100, 4), POMEGRANATE("Pomegranate", 200, 4),
        COCONUT("Coconut", 200, 3), CHERRY("Cherry", 200, 2), DURIAN("Durian", 800, 2), DRAGON_FRUIT("Dragonfruit", 1200, 1),
        BOMB("Bomb", 0, 10), RUM("Rum", 0, 5);

        public final String label;
        final int points;
        final int count;

        Thing(String label, int points, int count) {
            this.label = label;
            this.points = points;
            this.count = count;
        }

        boolean fruit() { return points > 0; }

        /** A maçã é a menor para as pás, mesmo empatando em pontos. */
        int rank() { return this == APPLE ? 0 : points; }

        public static Thing of(String name) {
            for (Thing t : values()) if (t.label.equalsIgnoreCase(name.strip()) || t.name().equals(name)) return t;
            return null;
        }
    }

    /** @param bomb a chance de ser bomba, de 0 a 1 */
    public record Pick(int row, int column, double bomb, double points) { }

    /** Uma pista sobre as casas em volta que ainda estavam fechadas quando ela veio. */
    private record Clue(int[] cells, int kind, int bombs, Thing named) { }

    private static final int BOMBS = 0;
    private static final int NONE = 1;
    private static final int MOST = 2;
    private static final int LEAST = 3;

    private final Thing[] known = new Thing[SIZE * SIZE];
    private final boolean[] gone = new boolean[SIZE * SIZE];
    private final List<Clue> clues = new ArrayList<>();
    private int last = -1;
    private int digs;

    public static int cell(int row, int column) { return row < 0 || column < 0 || row >= SIZE || column >= SIZE ? -1 : row * SIZE + column; }

    public Thing at(int cell) { return known[cell]; }

    public boolean open(int cell) { return !gone[cell]; }

    public int digs() { return digs; }

    /** O jogador cavou aqui. */
    public void dug(int cell) {
        if (gone[cell]) return;
        gone[cell] = true;
        last = cell;
        digs++;
    }

    /** Uma bomba levou esta casa junto. */
    public void destroyed(int cell) { gone[cell] = true; }

    /** @return se é novidade */
    public boolean found(int cell, Thing thing) {
        if (known[cell] == thing) return false;
        known[cell] = thing;
        return true;
    }

    public void bombs(int count) { if (last >= 0) clues.add(new Clue(closed(last), BOMBS, count, null)); }

    /** @param most a fruta citada é a maior por perto (pá do tesouro) ou a menor (âncora) */
    public void named(Thing thing, boolean most) { if (last >= 0) clues.add(new Clue(closed(last), thing == null ? NONE : most ? MOST : LEAST, 0, thing)); }

    /** Uma cópia para calcular fora do fio do jogo. */
    public FruitDig copy() {
        FruitDig c = new FruitDig();
        System.arraycopy(known, 0, c.known, 0, known.length);
        System.arraycopy(gone, 0, c.gone, 0, gone.length);
        c.clues.addAll(clues);
        c.last = last;
        c.digs = digs;
        return c;
    }

    private static List<Integer> around(int cell) {
        List<Integer> all = new ArrayList<>();
        for (int r = -1; r <= 1; r++) for (int c = -1; c <= 1; c++) {
            int at = r == 0 && c == 0 ? -1 : cell(cell / SIZE + r, cell % SIZE + c);
            if (at >= 0) all.add(at);
        }
        return all;
    }

    /** @return a chance de cada coisa em cada casa ainda desconhecida */
    double[][] chances(Random random) {
        List<Integer> hidden = new ArrayList<>();
        int[] slot = new int[known.length];
        Arrays.fill(slot, -1);
        int[] left = new int[Thing.values().length];
        for (Thing t : Thing.values()) left[t.ordinal()] = t.count;
        for (int i = 0; i < known.length; i++) {
            if (known[i] != null) left[known[i].ordinal()]--;
            else {
                slot[i] = hidden.size();
                hidden.add(i);
            }
        }
        List<Thing> bag = new ArrayList<>();
        for (Thing t : Thing.values()) for (int i = 0; i < left[t.ordinal()]; i++) bag.add(t);
        while (bag.size() < hidden.size()) bag.add(Thing.MANGO); // só se alguma leitura falhou
        Thing[] deal = bag.toArray(new Thing[0]);
        double[][] chance = new double[known.length][Thing.values().length];
        int good = 0;
        // Troca duas casas de cada vez, preferindo o que combina com as pistas; só conta os campos que mais combinam
        for (int i = deal.length - 1; i > 0; i--) swap(deal, i, random.nextInt(i + 1));
        int wrong = wrong(deal, slot);
        int least = Integer.MAX_VALUE;
        for (int step = 0; step < STEPS && deal.length > 1; step++) {
            int a = random.nextInt(deal.length);
            int b = random.nextInt(deal.length);
            if (deal[a] != deal[b]) {
                swap(deal, a, b);
                int now = wrong(deal, slot);
                if (now <= wrong || random.nextDouble() < Math.exp((wrong - now) * HARD)) wrong = now;
                else swap(deal, a, b);
            }
            if (step < WARM || step % EACH != 0 || wrong > least) continue;
            if (wrong < least) { // apareceu um campo que combina melhor: os piores não contam mais
                least = wrong;
                good = 0;
                for (double[] cell : chance) Arrays.fill(cell, 0);
            }
            good++;
            for (int i = 0; i < hidden.size(); i++) chance[hidden.get(i)][deal[i].ordinal()]++;
        }
        for (int cell : hidden) for (Thing t : Thing.values()) {
            double part = left[t.ordinal()] / (double) Math.max(1, bag.size());
            chance[cell][t.ordinal()] = good == 0 ? part : chance[cell][t.ordinal()] / good;
        }
        for (int i = 0; i < known.length; i++) if (known[i] != null) chance[i][known[i].ordinal()] = 1;
        return chance;
    }

    private static void swap(Thing[] deal, int i, int j) {
        Thing keep = deal[i];
        deal[i] = deal[j];
        deal[j] = keep;
    }

    /** Quantas vezes este campo contraria as pistas. */
    private int wrong(Thing[] deal, int[] slot) {
        int wrong = 0;
        // Uma casa destruída sem se saber o que era só pode ser fruta
        for (int i = 0; i < known.length; i++) if (gone[i] && slot[i] >= 0 && !deal[slot[i]].fruit()) wrong++;
        for (Clue c : clues) {
            int bombs = 0;
            boolean named = false;
            for (int n : c.cells) {
                Thing t = slot[n] >= 0 ? deal[slot[n]] : known[n];
                if (t == Thing.BOMB) bombs++;
                if (!t.fruit() || c.kind == BOMBS) continue;
                if (c.kind == NONE || c.kind == MOST && t.rank() > c.named.rank() || c.kind == LEAST && t.rank() < c.named.rank()) wrong++;
                named |= t == c.named;
            }
            if (c.kind == BOMBS) wrong += Math.abs(bombs - c.bombs);
            else if (c.kind != NONE && !named) wrong++;
        }
        return wrong;
    }

    private int[] closed(int cell) { return around(cell).stream().filter(n -> !gone[n]).mapToInt(n -> n).toArray(); }

    private double worth(Thing t) {
        int have = 0;
        for (int i = 0; i < known.length; i++) if (gone[i] && known[i] == t) have++;
        return t == Thing.APPLE ? 100 * (have + 1) : t == Thing.CHERRY ? 200 + 300 * (have + 1) : t.points;
    }

    /** @return nulo quando não há mais onde cavar */
    public Pick best(Random random) {
        double[][] chance = chances(random);
        Thing before = last < 0 ? null : known[last];
        double times = before == Thing.POMEGRANATE ? 1.5 : before == Thing.DURIAN ? 0.5 : 1;
        double[] points = new double[known.length];
        double total = 0;
        int free = 0;
        for (int i = 0; i < known.length; i++) {
            if (gone[i]) continue;
            for (Thing t : Thing.values()) points[i] += chance[i][t.ordinal()] * worth(t);
            points[i] += chance[i][Thing.WATERMELON.ordinal()] * 0.5 * nearby(i, chance, false);
            total += points[i];
            free++;
        }
        if (free == 0 || digs >= DIGS) return null;
        double usual = total / free;
        int best = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        int cheap = -1;
        for (int i = 0; i < known.length; i++) {
            if (gone[i]) continue;
            double score = points[i] * times + (chance[i][Thing.POMEGRANATE.ordinal()] - chance[i][Thing.DURIAN.ordinal()]) * SETUP * usual;
            if (before != Thing.COCONUT) score -= chance[i][Thing.BOMB.ordinal()] * LOSS * nearby(i, chance, true);
            for (int n : around(i)) if (!gone[n] && known[n] == null) score += NEWS;
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
            if (bad(chance[i]) < 0.3 && (cheap < 0 || points[i] < points[cheap])) cheap = i;
        }
        // Depois do durian a próxima vale metade: gasta-se a casa mais barata
        if (times < 1 && DIGS - digs > 1 && cheap >= 0) best = cheap;
        return new Pick(best / SIZE, best % SIZE, chance[best][Thing.BOMB.ordinal()], points[best] * times);
    }

    private static double bad(double[] chance) { return chance[Thing.BOMB.ordinal()] + chance[Thing.RUM.ordinal()]; }

    private double nearby(int cell, double[][] chance, boolean sum) {
        double value = 0;
        double weight = 0;
        for (int n : around(cell)) if (!gone[n]) for (Thing t : Thing.values()) if (t.fruit()) {
            value += chance[n][t.ordinal()] * worth(t);
            weight += chance[n][t.ordinal()];
        }
        return sum ? value : weight > 0 ? value / weight : 0;
    }
}
