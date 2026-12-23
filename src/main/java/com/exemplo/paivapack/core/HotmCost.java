package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto pó cada melhoria do Heart of the Mountain custa. Fórmulas do NEU-REPO (MIT). */
public final class HotmCost {
    /** @param spent o que já foi gasto; @param left o que falta até o máximo */
    public record Cost(int level, int max, long spent, long left) { }

    /** Nome, nível máximo, e a conta (nível + a) ^ b para subir um nível. */
    private static final String DATA = "Mining Speed:50:1:3;Mining Fortune:50:1:3.05;Titanium Insanium:50:1:3.1;Luck of the Cave:45:1:3.07;"
            + "Efficient Miner:100:1:2.6;Quick Forge:20:1:4;Old-School:20:1:4;Professional:140:1:2.3;Mole:200:1:2.2;"
            + "Gem Lover:20:1:4;Seasoned Mineman:100:1:2.3;Blockhead:20:1:4;Subterranean Fisher:40:1:3.7;"
            + "Keep It Cool:50:1:3.07;Lonesome Miner:45:1:3.07;Great Explorer:20:1:4;Powder Buff:50:1:3.2;"
            + "Speedy Mineman:50:1:3.2;Fortunate Mineman:50:1:3.2;Warm Heart:50:1:3.1;No Stone Unturned:50:1:3.05;"
            + "Strong Arm:100:1:2.3;Steady Hand:100:1:2.6;Surveyor:20:1:4;Metal Head:20:1:4;Rags to Riches:50:1:3.05;"
            + "Eager Adventurer:100:1:2.3;Crystalline:50:1:3.3;Gifts from the Departed:100:1:2.45;Mining Master:10:7:5;"
            + "Dead Man's Chest:50:1:3.2;Vanguard Seeker:50:1:3.1;";
    private static final Pattern LEVEL = Pattern.compile("Level (\\d+)(?:/(\\d+))?.*");
    private static final Map<String, double[]> PERKS = new HashMap<>();

    static {
        for (String row : DATA.split(";")) {
            String[] p = row.split(":");
            PERKS.put(p[0], new double[] {Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3])});
        }
    }

    private HotmCost() { }

    /** O preço para sair deste nível para outro. */
    public static long between(String perk, int from, int to) {
        double[] p = PERKS.get(perk);
        long sum = 0;
        for (int level = Math.max(1, from); p != null && level < Math.min(to, p[0]); level++) sum += (long) Math.floor(Math.pow(level + p[1], p[2]));
        return sum;
    }

    public static Cost of(String name, List<String> lore) {
        double[] p = PERKS.get(name.strip());
        if (p == null || lore.isEmpty()) return null;
        for (String line : lore.subList(0, Math.min(2, lore.size()))) {
            Matcher m = LEVEL.matcher(line.strip());
            if (!m.matches()) continue;
            int level = Digits.whole(m.group(1));
            return new Cost(level, (int) p[0], between(name.strip(), 1, level), between(name.strip(), level, (int) p[0]));
        }
        return null;
    }
}
