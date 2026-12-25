package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Travel;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Traveler;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Para onde ir: digitar e Enter, um número, ou um clique. */
public final class TravelScreen extends InkScreen {
    private static final int FAVORITES = 5;
    private static final int LONGEST = 24;
    private final Travel travel = Traveler.travel();
    private final List<Travel.Place> places = travel.places();
    private final List<Travel.Place> favorites = travel.favorites(FAVORITES);
    private List<Travel.Place> found = List.of();
    private String query = "";

    public TravelScreen() { super("PaivaSky", null); }

    private static String name(Travel.Place place) { return t(place.pt(), place.en()); }

    private static String name(Travel.Region region) {
        return switch (region) {
            case MAIN -> t("Principais", "Main");
            case HUB -> "Hub";
            case MINING -> t("Mineração", "Mining");
            case COMBAT -> t("Combate", "Combat");
            case NATURE -> t("Natureza", "Nature");
            case OTHER -> t("Outros", "Other");
        };
    }

    private void go(Travel.Place place) {
        onClose();
        KeyCommands.send(place.command());
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        focus(query, LONGEST, text -> { });
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        Type body = Style.BODY.at(s);
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Para onde?", "Where to?"), margin, base, Colors.WHITE);

        float y = base + (tall ? 34 : 14) * s;
        field("search", query, t("Digite o lugar e aperte Enter", "Type the place and press Enter"), margin, y, Math.min(w - 2 * margin, 460 * s), LONGEST, text -> { });
        y += (tall ? 92 : 62) * s;
        if (query.isBlank()) y = favorites(margin, y, tall);
        columns(margin, y, tall);

        String hint = query.isBlank() ? favorites.isEmpty() ? "" : t("Números vão para os mais usados", "Numbers go to the most used")
                : found.isEmpty() ? t("Nenhum lugar com esse nome", "No place with that name") : t("Enter vai para ", "Enter goes to ") + name(found.getFirst());
        ink.text(body, hint, margin, h - (tall ? 56 : 24) * s, Colors.argb(1, Colors.DIM));
    }

    private float favorites(float margin, float y, boolean tall) {
        if (favorites.isEmpty()) return y;
        ink.text(Style.LABEL.at(s), t("Mais usados", "Most used"), margin, y, Colors.argb(1, Colors.DIM));
        float x = margin;
        for (int i = 0; i < favorites.size(); i++) {
            Travel.Place place = favorites.get(i);
            String text = i + 1 + "   " + name(place);
            float width = pillWidth(text);
            if (x + width > w - margin) break;
            pill("fav:" + place.id(), text, x, y + 14 * s, width, 32 * s, false, () -> go(place));
            x += width + 10 * s;
        }
        return y + (tall ? 104 : 80) * s;
    }

    private void columns(float margin, float y, boolean tall) {
        List<Travel.Region> regions = new ArrayList<>();
        for (Travel.Region r : Travel.Region.values()) if (places.stream().anyMatch(p -> p.region() == r)) regions.add(r);
        float step = (w - 2 * margin) / regions.size();
        Type row = Style.ROW.at(s);
        float tallRow = (tall ? 40 : 31) * s;
        for (int c = 0; c < regions.size(); c++) {
            float x = margin + c * step;
            float in = arrive(c);
            ink.rect(x, y, (step - 24 * s) * in, line(), Colors.argb(0.2, Colors.WHITE));
            ink.text(Style.LABEL.at(s), name(regions.get(c)), x, y + 26 * s, Colors.argb(in, Colors.DIM));
            float at = y + 26 * s + tallRow;
            for (Travel.Place place : places) {
                if (place.region() != regions.get(c)) continue;
                boolean fits = query.isBlank() || found.contains(place);
                boolean first = !found.isEmpty() && found.getFirst() == place;
                boolean over = spot("go:" + place.id(), x - 6 * s, at - 22 * s, step - 12 * s, tallRow, () -> go(place));
                boolean locked = travel.locked(place);
                double strength = !fits ? 0.18 : over || first ? 1 : locked ? 0.35 : 0.82;
                String text = row.fit(name(place), step - 24 * s);
                ink.text(row, text, x, at, Colors.argb(strength * in, Colors.WHITE));
                if (first) ink.rect(x, at + 6 * s, row.width(text), line(), 0xFFFFFFFF);
                if (over && locked) tip(List.of(name(place), t("Faltava o pergaminho de viagem", "The travel scroll was missing")));
                at += tallRow;
            }
        }
    }

    @Override
    protected void typed(String text) {
        query = text;
        found = travel.search(text);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int number = event.codepoint() - '1';
        if (query.isEmpty() && number >= 0 && number < favorites.size()) {
            go(favorites.get(number));
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            if (!found.isEmpty()) go(found.getFirst());
            return true;
        }
        return super.keyPressed(event);
    }
}
