package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.SavedPlace;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** As coordenadas salvas: escreva, salve, e o lugar fica marcado até você excluir. */
public final class PlaceScreen extends InkScreen {
    private static final float ROW = 56;
    private static final int LONGEST = 40;
    private static final String NAME = "name", WHERE = "where";

    private String name = "";
    private String where = "";
    /** Por que não salvou; vazio enquanto está tudo certo. */
    private String wrong = "";

    public PlaceScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String here = SkyBlock.area();
        List<SavedPlace> all = SavedPlace.sorted(PaivaPack.config().places, here);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, all.isEmpty() ? t("Lugares salvos", "Saved places") : all.size() + (all.size() == 1 ? t(" lugar salvo", " saved place") : t(" lugares salvos", " saved places")),
                margin, base, Colors.WHITE);
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float gap = (wide ? 110 : 48) * s;
        float side = (wide ? 420 : 300) * s;
        float width = w - 2 * margin - side - gap;

        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += ROW * s) if (y < bottom && y + ROW * s > from) row(all.get(i), i, margin, y, width, here);
        noWindow();
        Type small = Style.BODY.at(s);
        if (all.isEmpty()) ink.text(small, small.fit(t("O que você salvar aparece aqui e fica marcado no mundo.", "What you save shows up here and stays marked in the world."), width), margin, from + 24 * s, Colors.argb(1, Colors.DIM));
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 18 * s, from, bottom, content);
        form(margin + width + gap, from, side, here);
    }

    private void form(float x, float from, float side, String here) {
        Type label = Style.LABEL.at(s);
        ink.text(label, t("Nome", "Name"), x, from + 6 * s, Colors.argb(1, Colors.DIM));
        field(NAME, name, t("Opcional", "Optional"), x, from + 16 * s, side, LONGEST, text -> write(WHERE));
        ink.text(label, t("Coordenada", "Coordinates"), x, from + 84 * s, Colors.argb(1, Colors.DIM));
        field(WHERE, where, "123 70 -111", x, from + 94 * s, side, LONGEST, text -> save(here));
        float y = from + 150 * s;
        String save = t("Salvar", "Save");
        String me = t("Usar onde estou", "Use where I am");
        pill("save", save, x, y, pillWidth(save), 30 * s, true, () -> save(here));
        pill("me", me, x + pillWidth(save) + 10 * s, y, pillWidth(me), 30 * s, false, () -> {
            var at = minecraft.player.blockPosition();
            input = null;
            where = at.getX() + " " + at.getY() + " " + at.getZ();
            wrong = "";
        });
        y += 58 * s;
        ink.text(label, label.fit(wrong.isEmpty() ? here.isEmpty() ? t("Fica marcado até você excluir", "Stays marked until you delete it") : t("Fica marcado em ", "Stays marked in ") + here : wrong, side), x, y,
                Colors.argb(1, wrong.isEmpty() ? Colors.DIM : Colors.WHITE));
    }

    private void write(String field) {
        input = null;
        boolean named = field.equals(NAME);
        focus(named ? name : where, LONGEST, text -> {
            if (named) write(WHERE);
            else save(SkyBlock.area());
        });
        typing = field;
    }

    @Override
    protected void typed(String text) {
        wrong = "";
        if (NAME.equals(typing)) name = text;
        else where = text;
    }

    private void save(String here) {
        Coords c = Coords.typed(where);
        if (c == null) {
            wrong = where.isBlank() ? t("Escreva a coordenada", "Type the coordinates") : t("Escreva três números: x, y e z", "Type three numbers: x, y and z");
            write(WHERE);
            return;
        }
        Config config = PaivaPack.config();
        SavedPlace.save(config.places, new SavedPlace(name.isBlank() ? t("Marca", "Mark") : name.strip(), c.x(), c.y(), c.z(), here));
        config.save();
        input = null;
        name = where = wrong = "";
    }

    private void row(SavedPlace p, int i, float x, float y, float width, String here) {
        Type text = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        Type label = Style.LABEL.at(s);
        String gone = t("Excluir", "Delete");
        float button = pillWidth(gone);
        float middle = y + ROW * s / 2;
        boolean mine = p.area.equals(here);
        ink.fade(arrive(i));
        String right = p.x + " " + p.y + " " + p.z;
        float end = x + width - button - 20 * s;
        ink.text(value, right, end - value.width(right), middle + 6 * s, Colors.argb(mine ? 1 : 0.5, Colors.WHITE));
        float room = end - value.width(right) - 24 * s - x;
        ink.text(text, text.fit(p.name, room), x, middle - (p.area.isEmpty() ? -6 : 2) * s, Colors.argb(mine ? 1 : 0.5, Colors.WHITE));
        if (!p.area.isEmpty()) ink.text(label, label.fit(p.area, room), x, middle + 17 * s, Colors.argb(1, Colors.DIM));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
        ink.fade(1);
        pill("delete:" + p.name, gone, x + width - button, middle - 14 * s, button, 28 * s, false, () -> {
            Config config = PaivaPack.config();
            config.places.remove(p);
            config.save();
        });
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() != GLFW.GLFW_KEY_TAB) return super.keyPressed(event);
        write(input != null && NAME.equals(typing) ? WHERE : NAME);
        return true;
    }
}
