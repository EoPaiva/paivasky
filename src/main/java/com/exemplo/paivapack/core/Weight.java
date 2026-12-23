package com.exemplo.paivapack.core;

import java.util.Map;

/** O peso de Senither, a nota que o visualizador do NEU mostrava. A fórmula é a do NotEnoughUpdates (LGPL-3.0). */
public final class Weight {
    private static final double SKILL_50 = 55_172_425;
    private static final double SKILL_60 = 111_672_425;
    private static final double CATACOMBS_50 = 569_809_640;
    private static final double SLAYER_STEP = 1_000_000;
    private static final Map<String, double[]> SKILLS = Map.of("mining", new double[] {1.18207448, 259634}, "foraging", new double[] {1.232826, 259634},
            "enchanting", new double[] {0.96976583, 882758}, "farming", new double[] {1.217848139, 220689}, "combat", new double[] {1.15797687265, 275862},
            "fishing", new double[] {1.406418, 88274}, "alchemy", new double[] {1, 1103448}, "taming", new double[] {1.14744, 441379});
    private static final Map<String, double[]> SLAYERS = Map.of("zombie", new double[] {2208, 0.15}, "spider", new double[] {2118, 0.08},
            "wolf", new double[] {1962, 0.015}, "enderman", new double[] {1430, 0.017});
    private static final double CATACOMBS = 0.0002149604615;
    private static final double CLASS = 0.0000045254834;

    private Weight() { }

    /** @param level o nível com a parte já andada do próximo */
    public static double skill(String name, double level, double xp) {
        double[] own = SKILLS.get(name);
        if (own == null || xp <= 0) return 0;
        boolean sixty = name.equals("farming") || name.equals("mining") || name.equals("combat") || name.equals("enchanting");
        double top = sixty ? SKILL_60 : SKILL_50;
        level = Math.min(level, sixty ? 60 : 50);
        double base = Math.pow(level * 10, 0.5 + own[0] + level / 100) / 1250;
        return xp <= top ? base : Math.round(base) + Math.pow((xp - top) / own[1], 0.968);
    }

    public static double slayer(String name, double xp) {
        double[] own = SLAYERS.get(name);
        if (own == null || xp <= 0) return 0;
        if (xp <= SLAYER_STEP) return xp / own[0];
        double sum = SLAYER_STEP / own[0];
        double harder = own[1];
        for (double left = xp - SLAYER_STEP; left > 0; left -= SLAYER_STEP) {
            sum += Math.pow(Math.min(left, SLAYER_STEP) / (own[0] * (1.5 + harder)), 0.942);
            harder += own[1];
        }
        return sum;
    }

    public static double catacombs(double level, double xp) { return dungeon(level, xp, CATACOMBS); }

    public static double playedClass(double level, double xp) { return dungeon(level, xp, CLASS); }

    private static double dungeon(double level, double xp, double factor) {
        double base = Math.pow(Math.min(level, 50), 4.5) * factor;
        if (xp <= CATACOMBS_50) return base;
        return Math.floor(base) + Math.pow((xp - CATACOMBS_50) / (4 * CATACOMBS_50 / base), 0.968);
    }
}
