package com.exemplo.paivapack.core;

import java.util.List;

/**
 * Quanto de uma média veio de um drop só.
 *
 * @param each   a média por corrida, com tudo
 * @param steady a média sem o item mais caro
 * @param item   o item mais caro que saiu
 * @param worth  quanto ele vale
 * @param runs   em quantas corridas com baú aberto a conta se baseia
 */
public record Luck(double each, double steady, String item, double worth, int runs) {
    /** Abaixo disto, a média é quase toda de um drop que pode não repetir. */
    private static final double SHARE = 0.8;

    /** Nulo se nenhuma corrida teve baú aberto. */
    public static Luck of(List<RunLog.Run> all) {
        double total = 0;
        double kept = 0; // o que o baú do drop renderia sem ele
        int runs = 0;
        RunLog.Thing top = null;
        for (RunLog.Run r : all) {
            if (r.chests.isEmpty()) continue;
            runs++;
            for (RunLog.Loot l : r.chests) {
                total += l.profit();
                for (RunLog.Thing i : l.items) {
                    if (top != null && i.worth() <= top.worth()) continue;
                    top = i;
                    // Sem o drop, ninguém abriria um baú que dá prejuízo
                    kept = l.profit() - Math.max(0, l.profit() - i.worth());
                }
            }
        }
        if (runs == 0) return null;
        return new Luck(total / runs, (total - (top == null ? 0 : kept)) / runs, top == null ? "" : top.name(), top == null ? 0 : top.worth(), runs);
    }

    /** O drop pesa tanto que a média, sozinha, engana. */
    public boolean lucky() { return each > 0 && steady < each * SHARE; }
}
