package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DebugText.Part;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Como o jogador quer o F3: a ordem é a da lista. */
public final class DebugLook {
    public static final class Place {
        public Part part;
        public boolean on = true;
        public boolean right;
        /** A cor dos valores, ou -1 para branco. */
        public int color = -1;

        /** O Gson precisa deste. */
        public Place() { }

        Place(Part part) {
            this.part = part;
            right = part.right;
            // As teclas ocupam lugar e quase ninguém usa
            on = part != Part.KEYS;
        }
    }

    public List<Place> places = new ArrayList<>();
    /** O escuro atrás de cada parte, de 0 a 0,8. */
    public double back;

    public DebugLook fix() {
        if (places == null) places = new ArrayList<>();
        Set<Part> seen = EnumSet.noneOf(Part.class);
        places.removeIf(p -> p == null || p.part == null || !seen.add(p.part));
        for (Part p : Part.values()) if (seen.add(p)) places.add(new Place(p));
        for (Place p : places) p.color = PanelLook.color(p.color);
        back = Double.isFinite(back) ? Math.clamp(back, 0, 0.8) : 0;
        return this;
    }

    /** Troca com a vizinha do mesmo lado: com a do outro lado, nada mudaria na tela. */
    public void move(Place place, int step) {
        int from = places.indexOf(place);
        for (int i = from + step; i >= 0 && i < places.size(); i += step) {
            if (places.get(i).right != place.right) continue;
            places.set(from, places.get(i));
            places.set(i, place);
            return;
        }
    }
}
