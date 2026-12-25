package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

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

        public String label() {
            return switch (this) {
                case COAL -> t("Carvão", "Coal");
                case GOLD -> t("Ouro", "Gold");
                case QUARTZ -> t("Quartzo", "Quartz");
                case DIAMOND -> t("Diamante", "Diamond");
                case EMERALD -> t("Esmeralda", "Emerald");
                case TERRACOTTA -> t("Terracota", "Terracotta");
                case WATER -> t("Água", "Water");
            };
        }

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

    /**
     * As três portas que a próxima água deve trocar. Cada água abre as fechadas e fecha as abertas, sempre três; quando não sobraram exatamente
     * três, são precisas duas ou três águas.
     *
     * @param closed as portas fechadas, como "13"
     * @return nulo se já estão todas abertas
     */
    public static String doors(String closed) {
        int from = 0;
        for (char c : closed.toCharArray()) from |= 1 << c - '0';
        if (from == 0) return null;
        List<Integer> threes = java.util.stream.IntStream.range(0, 32).filter(m -> Integer.bitCount(m) == 3).boxed().toList();
        int best = 0;
        int flows = 9;
        for (int one : threes) {
            int left = Integer.bitCount(from ^ one);
            int more = left == 0 ? 0 : left == 3 ? 1 : left % 2 == 0 ? 2 : 3;
            if (more < flows) {
                best = one;
                flows = more;
            }
        }
        StringBuilder three = new StringBuilder();
        for (int i = 0; i < 5; i++) if ((best >> i & 1) == 1) three.append(i);
        return three.toString();
    }

    /** Uma alavanca fora do lugar precisa de um puxão a mais antes da água, ou de um a menos. */
    private void flip(Lever lever) {
        List<Double> at = times.get(lever);
        if (!at.isEmpty() && at.getFirst() == 0) at.removeFirst();
        else at.addFirst(0.0);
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
