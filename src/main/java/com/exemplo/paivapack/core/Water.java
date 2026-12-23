package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** O quadro de água: quando puxar cada alavanca para abrir as três portas com uma água só. */
public final class Water {
    public enum Lever {
        COAL(20, 61, 10), GOLD(20, 61, 15), QUARTZ(20, 61, 20), DIAMOND(10, 61, 20), EMERALD(10, 61, 15), TERRACOTTA(10, 61, 10), WATER(15, 60, 5);

        /** Onde ela fica dentro da sala. */
        public final int x;
        public final int y;
        public final int z;

        Lever(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    /** @param in quantos milissegundos faltam; zero é agora, negativo passou */
    public record Pull(Lever lever, long in) { }

    private final Map<Lever, List<Double>> times = new HashMap<>();
    private long flowing;

    /**
     * @param table a tabela de tempos do Skyblocker
     * @param doors as três portas fechadas, como "024"
     * @param pulled alavancas que já estavam puxadas
     */
    public static Water of(String table, int variant, String doors, List<Lever> pulled) {
        Map<String, Map<String, Map<String, List<Double>>>> all = new Gson().fromJson(table, new TypeToken<>() { });
        Map<String, List<Double>> mine = all.getOrDefault("" + variant, Map.of()).get(doors);
        if (mine == null) return null;
        Water water = new Water();
        for (Lever l : Lever.values()) water.times.put(l, new ArrayList<>(mine.getOrDefault(l.name().toLowerCase(java.util.Locale.ROOT), List.of())));
        pulled.forEach(water::flip);
        return water;
    }

    /** Uma alavanca fora do lugar precisa de um puxão a mais antes da água, ou de um a menos. */
    private void flip(Lever lever) {
        List<Double> t = times.get(lever);
        if (!t.isEmpty() && t.getFirst() == 0) t.removeFirst();
        else t.addFirst(0.0);
    }

    public void pulled(Lever lever, long now) {
        if (flowing == 0 && lever != Lever.WATER) {
            flip(lever);
            return;
        }
        if (flowing == 0) flowing = now;
        if (!times.get(lever).isEmpty()) times.get(lever).removeFirst();
    }

    /** Todos os puxões que faltam, na ordem. A água vem depois das alavancas iniciais. */
    public List<Pull> next(long now) {
        record Timed(Lever lever, double at) { }
        List<Timed> left = new ArrayList<>();
        times.forEach((lever, all) -> all.forEach(at -> left.add(new Timed(lever, at))));
        left.sort(java.util.Comparator.<Timed>comparingDouble(p -> p.at + (p.lever == Lever.WATER ? 0.001 : 0)).thenComparing(Timed::lever));
        long since = flowing == 0 ? 0 : now - flowing;
        return left.stream().map(p -> new Pull(p.lever, Math.round(p.at * 1000) - since)).toList();
    }
}
