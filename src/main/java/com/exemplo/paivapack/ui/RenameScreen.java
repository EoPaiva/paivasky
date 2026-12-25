package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.FancyName;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.inventory.ItemNames;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Trocar o nome de um item: escreve-se em cima do próprio nome, na letra do jogo, e as cores valem para o que está escolhido. */
public final class RenameScreen extends InkScreen {
    private static final int LIMIT = 60;
    private static final int CODES = 16;
    private static final int HUES = 36;
    private static final int SHADES = 6;
    private static final String NAME = "nome";
    private static final int[] MARKS = {FancyName.BOLD, FancyName.ITALIC, FancyName.UNDERLINE, FancyName.STRIKE, FancyName.MAGIC};
    /** De claro a escuro: quanto de cor e quanto de luz. */
    private static final float[][] SHADE = {{0.3F, 1}, {0.55F, 1}, {0.8F, 1}, {1, 1}, {1, 0.75F}, {1, 0.5F}};

    private ItemStack item;
    private FancyName name;
    private Component shown = Component.empty();
    /** Onde começa cada letra, na medida da letra do jogo. */
    private float[] starts = {0};
    private int from;
    private int to;
    private float nameX;
    private float nameScale = 1;
    private boolean dragging;
    private boolean fade;
    private boolean second;
    private final int[] colors = {0xFFAA00, 0xFF55FF};

    public RenameScreen(ItemStack item) {
        super("PaivaSky", null);
        this.item = item;
    }

    private void take(ItemStack fresh) {
        item = fresh;
        input = null;
        change(ItemNames.now(fresh), false);
        from = to = 0;
    }

    private void change(FancyName fresh, boolean keep) {
        name = fresh;
        shown = ItemNames.draw(fresh);
        String text = fresh.plain();
        starts = new float[text.length() + 1];
        int at = 0;
        for (FancyName.Run r : fresh.runs()) {
            for (int i = 0; i < r.text().length(); i++) {
                starts[at + i + 1] = starts[at] + font.width(Component.literal(r.text().substring(0, i + 1)).setStyle(ItemNames.style(r)));
            }
            at += r.text().length();
        }
        if (keep) ItemNames.set(item, fresh);
    }

    /** Sem nada escolhido, vale para o nome todo. */
    private int first() { return from == to ? 0 : from; }

    private int last() { return from == to ? name.plain().length() : to; }

    private void paint() {
        change(fade ? name.gradient(first(), last(), colors[0], colors[1]) : name.color(first(), last(), colors[0]), true);
    }

    private void choose(int color) {
        colors[fade && second ? 1 : 0] = color;
        paint();
    }

    @Override
    protected void typed(String text) {
        if (NAME.equals(typing)) {
            change(name.retype(text), true);
        } else {
            int color = FancyName.hex(text);
            if (color >= 0) choose(color);
        }
    }

    private void write() {
        if (NAME.equals(typing) && input != null) return;
        input = null;
        focus(name.plain(), LIMIT, done -> onClose());
        typing = NAME;
        input.put(from, false);
        input.put(to, true);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        List<ItemStack> all = ItemNames.all(minecraft.player);
        if (name == null && !all.isEmpty()) take(ItemNames.id(item).isEmpty() ? all.getFirst() : item);
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Nome do item", "Item name"), margin, base, Colors.WHITE);
        if (name == null) {
            ink.text(Style.ROW.at(s), t("Nada no seu inventário pode ter nome próprio. Materiais e pilhas não guardam.", "Nothing you carry can have its own name. Materials and stacks cannot keep one."),
                    margin, base + 58 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        if (input == null) write();
        if (NAME.equals(typing)) {
            if (dragging) input.put(letter(), true);
            from = input.from();
            to = input.to();
        }
        int columns = w / s >= 1500 ? 9 : 5;
        float cell = 52 * s;
        float right = w - margin - columns * cell;
        items(all, right, base + (tall ? 46 : 0) * s, columns, cell);
        float wide = Math.min(right - margin - 60 * s, 900 * s);
        float y = base + (tall ? 58 : 28) * s;
        name(g, margin, y, wide, tall);
        y += (tall ? 124 : 92) * s;
        y = marks(margin, y, wide) + (tall ? 44 : 22) * s;
        colors(margin, y, tall);
    }

    private void name(GuiGraphicsExtractor g, float x, float y, float wide, boolean tall) {
        float icon = (tall ? 56 : 44) * s;
        item(item, x, y, icon, false);
        nameX = x + icon + 24 * s;
        float room = x + wide - nameX;
        float whole = starts[starts.length - 1];
        float gui = minecraft.getWindow().getGuiScale();
        nameScale = Math.min((tall ? 5 : 3.6F) * s, room / Math.max(1, whole + 1));
        float high = font.lineHeight * nameScale;
        float up = y + (icon - high) / 2 + nameScale / 2;
        spot(NAME, nameX - 8 * s, y - 8 * s, room + 8 * s, icon + 16 * s, () -> {
            write();
            input.put(letter(), minecraft.hasShiftDown());
            dragging = true;
        });
        g.pose().pushMatrix();
        g.pose().translate(nameX / gui, up / gui);
        g.pose().scale(nameScale / gui);
        g.text(font, shown, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
        if (from != to) ink.rect(nameX + starts[from] * nameScale, up - 4 * s, (starts[to] - starts[from]) * nameScale, high + 6 * s, Colors.argb(0.24, Colors.WHITE));
        if (NAME.equals(typing) && System.currentTimeMillis() % 1000 < 550) {
            ink.rect(nameX + starts[Math.min(input.cursor(), starts.length - 1)] * nameScale, up - 3 * s, line(), high + 4 * s, 0xFFFFFFFF);
        }
        ink.rect(nameX, y + icon + 9 * s, room, line(), Colors.argb(0.2, Colors.WHITE));
        ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(from == to ? t("Arraste em cima das letras para escolher. Sem escolher, a cor vale para o nome todo.", "Drag over the letters to choose some. With none chosen, colors apply to the whole name.")
                : t("As cores e os estilos valem para as letras escolhidas.", "Colors and styles apply to the chosen letters."), room), nameX, y + icon + 32 * s, Colors.argb(1, Colors.DIM));
    }

    private int letter() {
        float at = (mx - nameX) / nameScale;
        int i = 0;
        while (i < starts.length - 1 && (starts[i] + starts[i + 1]) / 2 < at) i++;
        return i > 0 && i < name.plain().length() && Character.isLowSurrogate(name.plain().charAt(i)) ? i + 1 : i;
    }

    private float marks(float x, float y, float wide) {
        String[] words = {t("Negrito", "Bold"), t("Itálico", "Italic"), t("Sublinhado", "Underline"), t("Riscado", "Strike"), t("Embaralhado", "Scrambled")};
        float high = 34 * s;
        float at = x;
        for (int i = 0; i < words.length; i++) {
            int mark = MARKS[i];
            boolean on = name.has(first(), last(), mark);
            at = next(at, x, wide, words[i]);
            if (at == x && i > 0) y += high + 10 * s;
            pill("estilo:" + mark, words[i], at, y, pillWidth(words[i]), high, on, () -> change(name.mark(first(), last(), mark, !on), true));
            at += pillWidth(words[i]) + 10 * s;
        }
        if (ItemNames.renamed(item)) {
            String back = t("Voltar ao original", "Back to the original");
            float before = at;
            at = next(at, x, wide, back);
            if (at != before) y += high + 10 * s;
            pill("original", back, at, y, pillWidth(back), high, false, () -> {
                ItemNames.set(item, null);
                take(item);
            });
        }
        return y + high;
    }

    private float next(float at, float x, float wide, String text) { return at + pillWidth(text) > x + wide ? x : at; }

    private void colors(float x, float y, boolean tall) {
        float after = word("uma", t("Uma cor", "One color"), x, y + 14 * s, !fade, () -> {
            fade = second = false;
        });
        word("degrade", t("Degradê", "Gradient"), after + 26 * s, y + 14 * s, fade, () -> {
            fade = true;
            second = false;
            paint();
        });
        y += (tall ? 38 : 30) * s;
        float size = 26 * s;
        float step = 35 * s;
        for (int i = 0; i < CODES; i++) {
            int color = FancyName.game(i);
            boolean over = spot("cor:" + Integer.toHexString(i), x + i * step, y, step, size, () -> choose(color));
            ink.round(x + i * step, y, size, size, size / 2, Colors.argb(1, color));
            if (over || color < 0x111111) ink.ring(x + i * step, y, size, size, size / 2, line(), Colors.argb(over ? 1 : 0.4, Colors.WHITE));
        }
        y += size + 18 * s;
        float wide = (CODES - 1) * step + size;
        float cellW = wide / HUES;
        float cellH = (tall ? 20 : 13) * s;
        spot("paleta", x, y, wide, cellH * SHADES, () -> { });
        for (int i = 0; i < HUES; i++) {
            for (int j = 0; j < SHADES; j++) {
                int color = Mth.hsvToRgb(i / (float) HUES, SHADE[j][0], SHADE[j][1]) & 0xFFFFFF;
                float cx = x + i * cellW;
                float cy = y + j * cellH;
                boolean over = spot("tom:" + i + "," + j, cx, cy, cellW, cellH, () -> choose(color));
                ink.rect(cx, cy, cellW + 1, cellH + 1, Colors.argb(over ? 0.7 : 1, color));
            }
        }
        y += cellH * SHADES + (tall ? 22 : 12) * s;
        float at = x;
        for (int i = 0; i < (fade ? 2 : 1); i++) {
            boolean end = i == 1;
            boolean mine = !fade || second == end;
            boolean over = spot("ponta:" + i, at, y, 40 * s, 36 * s, () -> {
                second = end;
                input = null;
            });
            ink.round(at + 4 * s, y + 4 * s, 28 * s, 28 * s, 14 * s, Colors.argb(1, colors[i]));
            ink.ring(at, y, 36 * s, 36 * s, 18 * s, line(), Colors.argb(mine ? 1 : over ? 0.6 : 0.2, Colors.WHITE));
            at += 50 * s;
        }
        int active = fade && second ? 1 : 0;
        field("codigo:" + active, String.format(Locale.ROOT, "#%06X", colors[active]), "#FFAA00", at, y, 130 * s, 7, done -> { });
        Type small = Style.DETAIL.at(s);
        ink.text(small, t("Só você vê o nome novo.", "Only you see the new name."), at + 160 * s, y + 23 * s, Colors.argb(1, Colors.DIM));
    }

    private void items(List<ItemStack> all, float x, float y, int columns, float cell) {
        ink.text(Style.VALUE.at(s), t("Seus itens", "Your items"), x, y, 0xFFFFFFFF);
        float from = y + 18 * s;
        float bottom = h - 30 * s;
        window(from, bottom);
        String mine = ItemNames.id(item);
        for (int i = 0; i < all.size(); i++) {
            ItemStack one = all.get(i);
            float cx = x + i % columns * cell;
            float cy = from + i / columns * cell - scroll;
            boolean over = spot("item:" + i, cx, cy, cell, cell, () -> take(one));
            boolean on = ItemNames.id(one).equals(mine);
            ink.round(cx + 2 * s, cy + 2 * s, cell - 4 * s, cell - 4 * s, 10 * s, Colors.argb(over ? 0.2 : on ? 0.14 : 0.045, Colors.WHITE));
            if (on) ink.ring(cx + 2 * s, cy + 2 * s, cell - 4 * s, cell - 4 * s, 10 * s, line(), 0xFFFFFFFF);
            if (ItemNames.renamed(one)) ink.round(cx + cell - 11 * s, cy + 5 * s, 6 * s, 6 * s, 3 * s, Colors.argb(1, Colors.MOON));
            item(one, cx + 10 * s, cy + 10 * s, cell - 20 * s, false);
            if (over) tip(one);
        }
        noWindow();
        float content = (float) Math.ceilDiv(all.size(), columns) * cell;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + columns * cell + 14 * s, from, bottom, content);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Guardar a cada letra seria muita escrita no disco. */
    @Override
    public void removed() {
        PaivaPack.config().save();
        super.removed();
    }
}
