package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Qual comida cada um dos três Scrappy quer e onde ele está. O servidor cria os três seguidos, sempre na ordem trigo, peixe e vitória-régia,
 * a três números de distância. Regra e lugares do SafariUtils (MIT) e do Sparkling Mutuals (LGPL-2.1).
 */
public final class ScrappyFoods {
    public enum Food {
        WHEAT("Wholesale Wheat", 0xFEE15C), FISH("Flavor-packed Fish", 0xFF8A8A), LILY("Lush Lily Pad", 0x9BE8BF);

        public final String item;
        public final int color;

        Food(String item, int color) {
            this.item = item;
            this.color = color;
        }

        public String label() { return switch (this) { case WHEAT -> t("trigo", "wheat"); case FISH -> t("peixe", "fish"); case LILY -> t("vitória-régia", "lily pad"); }; }
    }

    private static final int EACH = 3;
    /** Muito acima do que uma partida mostra: daqui em diante, melhor não dizer nada. */
    private static final int MOST = 8192;

    private record Area(String pt, String en, double x, double y, double z, double r) { }

    private static final List<Area> AREAS = List.of(new Area("Baixo 1", "Low 1", -103, 57, 63, 5), new Area("Baixo 2", "Low 2", -111, 54, 81, 5), new Area("Baixo 3", "Low 3", -132, 54, 82, 5),
            new Area("Carrinho 1", "Cart 1", -129, 81, 34, 5), new Area("Carrinho 2", "Cart 2", -99, 95, 20, 5), new Area("Peixes 1", "Fish 1", -61, 86, 81, 5), new Area("Peixes 2", "Fish 2", -73, 86, 91, 5),
            new Area("Fundo 1", "Back 1", -140, 90, 68, 10), new Area("Fundo 2", "Back 2", -154, 82, 58, 10), new Area("Subsolo", "Underground", -95.98, 39, 76.84, 5));

    private final Map<UUID, Integer> bodies = new HashMap<>();
    private final Set<Integer> others = new HashSet<>();
    private Integer first;
    private boolean lost;

    /** @param here os Scrappy à vista, com o número de cada um @param around os números de todo o resto que está carregado */
    public void see(Map<UUID, Integer> here, Collection<Integer> around) {
        here.forEach((id, n) -> { if (first == null || n - first >= 0 && n - first <= 2 * EACH && (n - first) % EACH == 0) bodies.putIfAbsent(id, n); });
        if (first != null || lost) return;
        Set<Integer> known = Set.copyOf(bodies.values());
        for (Integer n : around) if (!known.contains(n) && others.size() < MOST) others.add(n);
        others.removeAll(known);
        if (known.isEmpty()) return;
        int least = known.stream().min(Integer::compare).orElseThrow();
        List<Integer> fits = java.util.stream.Stream.of(least, least - EACH, least - 2 * EACH).filter(s -> {
            List<Integer> three = List.of(s, s + EACH, s + 2 * EACH);
            return three.containsAll(known) && three.stream().noneMatch(others::contains);
        }).toList();
        if (fits.size() == 1) first = fits.getFirst();
        lost = fits.isEmpty() || others.size() >= MOST;
        if (first != null || lost) others.clear();
    }

    /** @return nulo enquanto não dá para saber */
    public Food food(UUID id) {
        Integer n = bodies.get(id);
        if (n == null || first == null) return null;
        int at = n - first;
        return at >= 0 && at <= 2 * EACH && at % EACH == 0 ? Food.values()[at / EACH] : null;
    }

    public void clear() {
        bodies.clear();
        others.clear();
        first = null;
        lost = false;
    }

    /** O apelido do canto da caverna, ou a coordenada. */
    public static String place(double x, double y, double z) {
        Area best = null;
        double least = Double.MAX_VALUE;
        for (Area a : AREAS) {
            double d = (a.x - x) * (a.x - x) + (a.y - y) * (a.y - y) + (a.z - z) * (a.z - z);
            if (d <= a.r * a.r && d < least) {
                best = a;
                least = d;
            }
        }
        return best != null ? t(best.pt, best.en) : (int) Math.floor(x) + " " + (int) Math.floor(y) + " " + (int) Math.floor(z);
    }
}
