package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que o jogo diz uma vez só, no meio do chat, e o pescador precisa ver. As mensagens e o caminho da Nessie vieram do feesh (Apache-2.0).
 * Modificado por uPaiva em 2026-12-31: reescrito em Java.
 */
public enum FishingNotice {
    BAITS_OFF("Use Baits From Sacks are now disabled!"), BAITS_ON("Use Baits From Sacks are now enabled!"), WORMHOLE("Your Wormhole closed up..."),
    CHUM("Automatically picked up the Chum Bucket you left back there!");

    private static final Pattern COCOON = Pattern.compile("CAUGHT! You cocooned an? (.+)!");
    private static final double NEAR = 5;
    private static final double[][] DRIPTOAD = {{-663, 71, 12}, {-665, 71, 20}, {-666, 69, 17}, {-675, 63, 40}, {-674, 81, 44}, {-680, 70, 51}, {-674, 59, 30}, {-675, 62, 39}, {-678, 65, 47},
            {-682, 68, 54}, {-686, 74, 60}};
    private static final double[][] JADE = {{-660, 71, 0}, {-637, 60, -7}, {-660, 68, -2}, {-656, 55, -12}, {-648, 54, -13}, {-640, 53, -10}, {-638, 51, -4}, {-634, 50, -10}, {-627, 50, -5},
            {-620, 48, 5}, {-620, 47, 13}, {-626, 47, 19}, {-636, 47, 7}, {-640, 45, 13}, {-644, 44, 15}};

    private final String line;

    FishingNotice(String line) { this.line = line; }

    public static FishingNotice of(String text) {
        for (FishingNotice n : values()) if (n.line.equals(text.strip())) return n;
        return null;
    }

    /** A criatura que virou casulo e vai voltar, ou nulo. */
    public static String cocoon(String text) {
        Matcher m = COCOON.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    /** A caverna para onde a Nessie está indo, ou nulo enquanto ela não chega perto de uma das duas. */
    public static String nessie(double x, double y, double z) { return near(DRIPTOAD, x, y, z) ? "Driptoad Delve" : near(JADE, x, y, z) ? "Jade Dragon" : null; }

    private static boolean near(double[][] all, double x, double y, double z) {
        for (double[] p : all) if ((p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y) + (p[2] - z) * (p[2] - z) <= NEAR * NEAR) return true;
        return false;
    }

    /** O item "Use Baits From Sacks" da Bait Sack. @return nulo se não é ele */
    public static Boolean baits(String item, List<String> lore) { return item.equals("Use Baits From Sacks") ? lore.stream().anyMatch(l -> l.contains("Click to disable!")) : null; }

    /** Quanto a garrafa já juntou ou há quanto tempo o Moby-Duck é carregado, de 0 a 100; -1 se é outro item. */
    public static int full(String item, java.util.function.ToIntFunction<String> data) {
        double most = switch (item) {
            case "Empty Thunder in a Bottle", "Thunder in a Bottle" -> 50_000;
            case "Empty Storm Bottle" -> 500_000;
            case "Empty Hurricane Bottle" -> 5_000_000;
            case "Moby-Duck" -> 300 * 3600;
            default -> 0;
        };
        return most == 0 ? -1 : (int) Math.clamp(data.applyAsInt(item.equals("Moby-Duck") ? "seconds_held" : "thunder_charge") / most * 100, 0, 100);
    }
}
