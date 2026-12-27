package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Um lugar que o jogador salvou: fica marcado na ilha dele até ser excluído. */
public final class SavedPlace {
    public String name = "";
    public int x;
    public int y;
    public int z;
    /** A ilha, como o Tab do SkyBlock escreve; vazia fora do SkyBlock. */
    public String area = "";

    SavedPlace() { }

    public SavedPlace(String name, int x, int y, int z, String area) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.area = area;
    }

    public boolean at(int x, int y, int z, String area) { return this.x == x && this.y == y && this.z == z && this.area.equals(area); }

    /** Salva, ou troca o nome se o lugar já estava na lista. */
    public static void save(List<SavedPlace> all, SavedPlace place) {
        for (SavedPlace p : all) {
            if (!p.at(place.x, place.y, place.z, place.area)) continue;
            p.name = place.name;
            return;
        }
        all.add(place);
    }

    /** Os da ilha de agora primeiro, depois os das outras, juntos por ilha; dentro de cada uma, na ordem em que foram salvos. */
    public static List<SavedPlace> sorted(List<SavedPlace> all, String here) {
        List<SavedPlace> list = new ArrayList<>(all);
        list.sort(Comparator.comparing((SavedPlace p) -> !p.area.equals(here)).thenComparing(p -> p.area));
        return list;
    }

    /** O arquivo pode ter sido mexido à mão. */
    static List<SavedPlace> clean(List<SavedPlace> all) {
        if (all == null) return new ArrayList<>();
        all.removeIf(p -> p == null);
        for (SavedPlace p : all) {
            if (p.name == null) p.name = "";
            p.area = p.area == null ? "" : Islands.name(p.area);
        }
        return all;
    }
}
