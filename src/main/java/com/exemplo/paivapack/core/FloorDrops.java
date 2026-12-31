package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * O que cada brilho no chão do Critter Safari deve ser, pela ordem em que o servidor os criou. É um palpite: serve para o nome na tela, nunca
 * como prova. A ordem foi conferida no Sparkling Mutuals (LGPL-2.1), que a tirou do SafariUtils (MIT).
 */
public final class FloorDrops {
    public static final String OTHER = "";
    private static final String[] GEMS = {"Lime Gem", "Purple Gem", "Orange Gem"};
    private static final String[] FOOD = {"Wriggleworm", "Yogi Berry", "Bag of Seeds"};
    /** Três desenhos do mesmo item, de números seguidos, formam um brilho. */
    private static final int EACH = 3;
    private static final double TOGETHER = 1.5;

    /** Um dos três desenhos. */
    public record Piece(int id, double x, double y, double z) {
        double away(Piece o) { return Math.sqrt((x - o.x) * (x - o.x) + (y - o.y) * (y - o.y) + (z - o.z) * (z - o.z)); }
    }

    /** @param name vazio se não dá para dizer */
    public record Drop(int id, double x, double y, double z, String name) { }

    private record Seen(int id, double x, double y, double z, Biome biome) { }

    private final TreeMap<Integer, Seen> all = new TreeMap<>();

    public void clear() { all.clear(); }

    /** @return os que estão no chão agora */
    public List<Drop> scan(List<Piece> pieces) {
        TreeMap<Integer, Piece> by = new TreeMap<>();
        for (Piece p : pieces) by.put(p.id, p);
        List<Seen> live = new ArrayList<>();
        int free = Integer.MIN_VALUE;
        for (Piece a : by.values()) {
            Piece b = by.get(a.id + 1);
            Piece c = by.get(a.id + 2);
            if (a.id < free || b == null || c == null || a.away(b) > TOGETHER || b.away(c) > TOGETHER || a.away(c) > TOGETHER) continue;
            free = a.id + EACH;
            Seen s = new Seen(a.id, (a.x + b.x + c.x) / EACH, (a.y + b.y + c.y) / EACH, (a.z + b.z + c.z) / EACH, SafariList.at(a.x, a.y, a.z));
            all.putIfAbsent(s.id, s);
            live.add(s);
        }
        TreeMap<Integer, String> names = names();
        return live.stream().map(s -> new Drop(s.id, s.x, s.y, s.z, names.getOrDefault(s.id, OTHER))).toList();
    }

    /** O servidor cria primeiro os da Cavern, depois os da Forest, os da Haunted e os da Icy. */
    private TreeMap<Integer, String> names() {
        TreeMap<Integer, String> names = new TreeMap<>();
        Biome[] order = {Biome.CAVERN, Biome.FOREST, Biome.HAUNTED, Biome.ICY};
        int phase = -1;
        int first = 0;
        for (Seen s : all.values()) {
            int own = List.of(order).indexOf(s.biome);
            if (own < phase || own < 0) break; // daqui em diante são prêmios comuns, em qualquer lugar
            if (own > phase) {
                phase = own;
                first = s.id;
            }
            int i = (s.id - first) / EACH;
            String name = switch (order[phase]) {
                case CAVERN -> i < 6 ? GEMS[i % 3] : null;
                case FOREST -> i < 9 ? FOOD[i / 3] : null;
                case HAUNTED -> i < 5 ? "Soothing Incense" : "Shining Coin";
                case ICY -> i < 5 ? "Icebreaker" : null;
            };
            if (name == null) break;
            names.put(s.id, name);
        }
        return names;
    }
}
