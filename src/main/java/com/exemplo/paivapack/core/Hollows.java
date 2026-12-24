package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;

/** Lugares das Crystal Hollows. Cada mapa os põe em um canto diferente, então só dá para saber passando por eles. */
public final class Hollows {
    private static final double MIN = 202;
    private static final double MAX = 823;
    private static final List<String> PLACES = List.of("Jungle Temple", "Mines of Divan", "Goblin Queen's Den", "Lost Precursor City",
            "Khazad-dûm", "Fairy Grotto", "Dragon's Lair", "Crystal Nucleus");
    private static final Map<String, String> SPEAKERS = Map.of(
            "[NPC] Kalhuiki Door Guardian:", "Jungle Temple", "[NPC] Keeper of ", "Mines of Divan",
            "[NPC] Professor Robot:", "Lost Precursor City", "[NPC] King Yolkar:", "Goblin King",
            "[NPC] Odawa:", "Odawa", "[NPC] Xalx:", "Xalx");

    private Hollows() { }

    /** O lugar onde o jogador está, segundo o placar. */
    public static String place(List<String> board) {
        for (String line : board) for (String p : PLACES) if (SmallText.place(List.of(line)).contains(p)) return p;
        return null;
    }

    /** Quem fala com o jogador só está em um lugar. */
    public static String placeFromChat(String message) {
        for (Map.Entry<String, String> e : SPEAKERS.entrySet()) if (message.strip().startsWith(e.getKey())) return e.getValue();
        return null;
    }

    /** De 0 a 1 no mapa. Vale para x e para z. */
    public static double map(double v) { return Math.clamp((v - MIN) / (MAX - MIN), 0, 1); }
}
