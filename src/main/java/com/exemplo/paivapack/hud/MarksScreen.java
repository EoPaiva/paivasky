package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BoxShape;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** O visual de cada marca do mundo: a lista à esquerda, uma amostra viva no meio e os ajustes à direita. */
public final class MarksScreen extends Screen {
    private static final int GROUPS = 5;
    private static final float MARGIN = 56;
    private static final float ROW = 36;
    /** Quanto da caixa de amostra fica atrás da parede. */
    private static final float WALL = 0.55F;
    /** Um giro da amostra, em segundos. */
    private static final double TURN = 24;

    private record Spot(String name, float x, float y, float w, float h, Runnable run) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    private final Screen back;
    private final Ink ink = new Ink();
    private final List<Spot> spots = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private Kind kind;
    private Sheet sheet;
    private float s;
    private double mx;
    private double my;

    public MarksScreen(Screen back) { this(back, Kind.STAR); }

    public MarksScreen(Screen back, Kind first) {
        super(Component.literal(t("Marcas do mundo", "World marks")));
        this.back = back;
        choose(first);
    }

    private static MarkStyle to(Kind k) { return PaivaPack.config().markToChange(k); }

    private void choose(Kind k) {
        kind = k;
        MarkStyle m = to(k);
        Sheet next = sheet = new Sheet(k.label(), () -> { }, this::onClose);
        next.toggle(t("Aparece", "Shown"), () -> m.on, v -> m.on = v)
                .color(t("Cor", "Color"), k.sample, () -> m.color, v -> m.color = v);
        if (k.mob()) {
            next.choice(t("Formato", "Shape"), List.of(t("Corpo", "Body"), t("Cantos", "Corners"), t("Linhas", "Lines"), t("Fundo", "Fill")),
                    () -> m.shape.ordinal(), v -> m.shape = Shape.values()[v]);
            next.head(t("Quando não é o corpo", "When it is not the body"));
        } else if (!k.line()) {
            next.choice(t("Formato", "Shape"), List.of(t("Cantos", "Corners"), t("Linhas", "Lines"), t("Fundo", "Fill")),
                    () -> List.of(MarkStyle.BOXES).indexOf(m.shape), v -> m.shape = MarkStyle.BOXES[v]);
        }
        next.percent(t("Grossura da linha", "Line width"), 0.4, 4, () -> m.width, v -> m.width = v)
                .percent(t("Opacidade da linha", "Line opacity"), 0, 1, () -> m.line, v -> m.line = v);
        if (!k.line()) next.slider(t("Opacidade do fundo", "Fill opacity"), 0, 1, 0.02, () -> m.fill, v -> m.fill = v, v -> Math.round(v * 100) + "%");
        if (k.hidden()) next.percent(t("Força atrás da parede", "Strength behind walls"), 0, 1, () -> m.behind, v -> m.behind = v);
        if (k == Kind.ROUTE || k == Kind.DOOR_ROUTE) next.toggle(t("Luzes que andam", "Moving lights"), () -> m.lights, v -> m.lights = v);
        if (k.named()) {
            next.head(t("Nome", "Name")).toggle(t("Mostrar o nome", "Show the name"), () -> m.name, v -> m.name = v)
                    .toggle(t("Mostrar a distância", "Show the distance"), () -> m.distance, v -> m.distance = v)
                    .percent(t("Tamanho da letra", "Letter size"), 0.5, 3, () -> m.letters, v -> m.letters = v);
        }
        next.head("").button(t("Usar em todas as marcas", "Use on all marks"), () -> {
            for (Kind other : Kind.values()) if (other != kind) to(other).take(m);
        }).button(t("Voltar ao normal", "Reset to normal"), () -> {
            PaivaPack.config().marks.remove(kind.name());
            choose(kind);
        });
    }

    /** Para os testes: a folha aberta. */
    public Sheet sheet() { return sheet; }

    /** Para os testes: o meio de um nome da lista, em pontos da tela; nulo se não está à vista. */
    public float[] spot(String name) {
        return spots.stream().filter(k -> k.name.equals(name)).findFirst().map(k -> new float[] {k.x + k.w / 2, k.y + k.h / 2}).orElse(null);
    }

    private double px(double gui) { return gui * minecraft.getWindow().getGuiScale(); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        s = Ink.scale();
        mx = px(mouseX);
        my = px(mouseY);
        int w = minecraft.getWindow().getWidth();
        int h = minecraft.getWindow().getHeight();
        float in = Ease.expoOut(Math.min(1, (System.currentTimeMillis() - opened) / 420F));
        ink.start();
        ink.rect(0, 0, w, h, Colors.argb(0.93 * in, Colors.BLACK));
        ink.fade(in);
        spots.clear();
        float listed = list(h);
        sample(listed, w - Sheet.WIDTH * s, h);
        sheet.draw(ink, true, w, h, s, mx, my);
        ink.show(g);
    }

    // ---- a lista

    /** @return onde ela termina, do lado direito */
    private float list(int h) {
        float x = MARGIN * s;
        Type body = Style.BODY.at(s);
        ink.text(Style.MARK.at(s), getTitle().getString(), x, 62 * s, 0xFFFFFFFF);
        float at = x;
        float y = 112 * s;
        for (int i = 0; i < GROUPS; i++) {
            int n = i;
            String name = Kind.group(i);
            float w = body.width(name);
            boolean over = spot("g" + i, at - 8 * s, y - 22 * s, w + 16 * s, 34 * s, () -> choose(first(n)));
            ink.text(body, name, at, y, Colors.argb(over || kind.group == i ? 1 : 0.5, Colors.WHITE));
            if (kind.group == i) ink.rect(at, y + 7 * s, w, Math.max(1, Math.round(s)), 0xFFFFFFFF);
            at += w + 22 * s;
        }
        float end = at;
        y += 48 * s;
        for (Kind k : Kind.values()) {
            if (k.group != kind.group) continue;
            MarkStyle m = PaivaPack.config().mark(k);
            float w = 34 * s + body.width(k.label());
            boolean over = spot(k.name(), x - 8 * s, y - 23 * s, w + 16 * s, ROW * s, () -> choose(k));
            float dot = (k == kind ? 14 : 10) * s;
            int color = Colors.argb(m.on ? 1 : 0.3, m.color(k.sample));
            ink.round(x + 8 * s - dot / 2, y - 5 * s - dot / 2, dot, dot, dot / 2, color);
            ink.text(body, k.label(), x + 34 * s, y, Colors.argb(k == kind || over ? 1 : m.on ? 0.66 : 0.32, Colors.WHITE));
            end = Math.max(end, x + w);
            y += ROW * s;
        }
        String all = t("Todas ao normal", "Reset all");
        boolean over = spot("reset", x - 8 * s, h - 78 * s, body.width(all) + 16 * s, 34 * s, () -> {
            PaivaPack.config().marks.clear();
            choose(kind);
        });
        ink.text(body, all, x, h - 56 * s, Colors.argb(over ? 1 : 0.5, Colors.WHITE));
        return end;
    }

    private static Kind first(int group) {
        for (Kind k : Kind.values()) if (k.group == group) return k;
        return Kind.OTHER;
    }

    private boolean spot(String name, float x, float y, float w, float h, Runnable run) {
        Spot next = new Spot(name, x, y, w, h, run);
        spots.add(next);
        return next.has(mx, my);
    }

    // ---- a amostra

    private void sample(float left, float right, int h) {
        float middle = (left + right) / 2;
        float size = Math.min(right - left - 60 * s, h * 0.5F) / 2;
        if (size < 30 * s) return;
        MarkStyle m = PaivaPack.config().mark(kind);
        int color = m.color(kind.sample);
        float y = h / 2F;
        float dim = m.on ? 1 : 0.25F;
        if (m.shape == Shape.BODY) {
            body(middle, y, size, color, dim);
        } else if (kind.hidden()) {
            float wall = middle + size * (WALL - 0.5F);
            ink.clip(left, 0, wall - left, h);
            shape(m, middle, y, size, color, dim);
            ink.clip(wall, 0, right - wall, h);
            ink.rect(wall, y - size * 1.1F, right - 30 * s - wall, size * 2.2F, Colors.argb(0.09, Colors.WHITE));
            shape(m, middle, y, size, color, dim * (float) m.behind);
            ink.noClip();
            Type small = Style.LABEL.at(s);
            String words = t("atrás da parede", "behind a wall");
            if (small.width(words) < right - 58 * s - wall) ink.text(small, words, wall + 14 * s, y + size * 1.1F - 14 * s, Colors.argb(0.5, Colors.WHITE));
        } else {
            shape(m, middle, y, size, color, dim);
        }
        if (!kind.named() || !m.name || !m.on) return;
        float big = s * 1.25F * (float) m.letters;
        Type name = Style.VALUE.at(big);
        Type far = Style.DETAIL.at(big);
        String away = m.distance ? "12 m" : "";
        float wide = 15 * big + name.width(kind.label()) + (away.isEmpty() ? 0 : 8 * big + far.width(away));
        float x = middle - wide / 2;
        float line = y - size * 1.1F - 22 * s;
        ink.round(x, line - 9 * big, 7 * big, 7 * big, 3.5F * big, Colors.argb(1, color));
        float end = ink.text(name, kind.label(), x + 15 * big, line, 0xFFFFFFFF);
        ink.text(far, away, end + 8 * big, line, Colors.argb(0.75, Colors.WHITE));
    }

    private void shape(MarkStyle m, float x, float y, float size, int color, float strength) {
        if (kind.line()) path(m, x, y, size, color, strength);
        else box(m, x, y, size, color, strength);
    }

    /** Uma caixa que gira devagar, com as mesmas faces e linhas do desenho no mundo. */
    private void box(MarkStyle m, float x, float y, float size, int color, float strength) {
        double turn = System.nanoTime() / 1e9 / TURN * 2 * Math.PI;
        double tilt = 0.45;
        double away = 5.2;
        // O olho, visto de dentro da caixa parada
        double cx = Math.sin(turn) * Math.cos(tilt) * away;
        double cy = Math.sin(tilt) * away;
        double cz = Math.cos(turn) * Math.cos(tilt) * away;
        float[][] at = new float[8][];
        for (int i = 0; i < 8; i++) {
            double px = (i & 1) == 0 ? -1 : 1;
            double py = (i & 2) == 0 ? -1 : 1;
            double pz = (i & 4) == 0 ? -1 : 1;
            double side = px * Math.cos(turn) - pz * Math.sin(turn);
            double deep = px * Math.sin(turn) + pz * Math.cos(turn);
            double up = py * Math.cos(tilt) - deep * Math.sin(tilt);
            double near = away - (deep * Math.cos(tilt) + py * Math.sin(tilt));
            at[i] = new float[] {x + (float) (side / near * 3) * size * 0.95F, y - (float) (up / near * 3) * size * 0.95F};
        }
        int faces = BoxShape.faces(-1, -1, -1, 1, 1, 1, cx, cy, cz);
        for (int f = 0; f < 6; f++) {
            if ((faces >> f & 1) == 0 || m.fill <= 0) continue;
            int axis = f / 2;
            int high = f % 2 << axis;
            int one = 1 << (axis + 1) % 3;
            int two = 1 << (axis + 2) % 3;
            fill(new float[][] {at[high], at[high | one], at[high | one | two], at[high | two]}, Colors.argb(m.fill * strength, color));
        }
        if (m.shape == Shape.PLAIN) return;
        int argb = Colors.argb(m.line * strength, color);
        float thick = 3 * s * (float) m.width;
        for (int[] e : BoxShape.edges(faces)) {
            float[] a = at[e[0]];
            float[] b = at[e[1]];
            if (m.shape == Shape.EDGES) {
                ink.line(a[0], a[1], b[0], b[1], thick, argb);
                continue;
            }
            float dx = (b[0] - a[0]) * 0.27F;
            float dy = (b[1] - a[1]) * 0.27F;
            ink.line(a[0], a[1], a[0] + dx, a[1] + dy, thick, argb);
            ink.line(b[0], b[1], b[0] - dx, b[1] - dy, thick, argb);
        }
    }

    /** Uma face, em faixas de poucos pontos: a tinta só sabe pintar retângulos deitados. */
    private void fill(float[][] q, int argb) {
        float top = Math.min(Math.min(q[0][1], q[1][1]), Math.min(q[2][1], q[3][1]));
        float bottom = Math.max(Math.max(q[0][1], q[1][1]), Math.max(q[2][1], q[3][1]));
        int step = 2;
        for (int y = (int) top; y < bottom; y += step) {
            float from = Float.MAX_VALUE;
            float to = -Float.MAX_VALUE;
            float mid = y + step / 2F;
            for (int i = 0; i < 4; i++) {
                float[] a = q[i];
                float[] b = q[(i + 1) % 4];
                if (a[1] <= mid == b[1] <= mid) continue;
                float x = a[0] + (b[0] - a[0]) * (mid - a[1]) / (b[1] - a[1]);
                from = Math.min(from, x);
                to = Math.max(to, x);
            }
            if (to > from) ink.rect(from, y, to - from, step, argb);
        }
    }

    private void path(MarkStyle m, float x, float y, float size, int color, float strength) {
        float[][] at = {{x - size, y + size * 0.6F}, {x - size * 0.35F, y + size * 0.2F}, {x + size * 0.1F, y - size * 0.35F}, {x + size, y - size * 0.55F}};
        float thick = 4 * s * (float) m.width;
        for (int i = 1; i < at.length; i++) ink.line(at[i - 1][0], at[i - 1][1], at[i][0], at[i][1], thick, Colors.argb(m.line * strength, color));
        if (!m.lights || kind != Kind.ROUTE && kind != Kind.DOOR_ROUTE) return;
        List<double[]> points = new ArrayList<>();
        for (float[] p : at) points.add(new double[] {p[0], p[1], 0});
        double gap = 60 * s;
        float dot = 2 * thick;
        for (double[] p : com.exemplo.paivapack.core.Beads.along(points, System.nanoTime() / 1e9 * 100 * s % gap, gap, 40)) {
            ink.round((float) p[0] - dot / 2, (float) p[1] - dot / 2, dot, dot, dot / 2, Colors.argb(m.line * strength, Colors.WHITE));
        }
    }

    /** Uma pessoa simples com o brilho em volta, como o jogo desenha. */
    private void body(float x, float y, float size, int color, float strength) {
        float u = size / 16;
        float[][] parts = {{-4, -16, 8, 8}, {-4, -8, 8, 12}, {-8, -8, 4, 12}, {4, -8, 4, 12}, {-4, 4, 4, 12}, {0, 4, 4, 12}};
        float edge = Math.max(2, 3 * s);
        for (float[] p : parts) ink.rect(x + p[0] * u - edge, y + p[1] * u - edge, p[2] * u + 2 * edge, p[3] * u + 2 * edge, 0xFF000000 | Colors.argb(1, color) & 0xFFFFFF);
        for (int i = 0; i < parts.length; i++) {
            float[] p = parts[i];
            ink.rect(x + p[0] * u, y + p[1] * u, p[2] * u, p[3] * u, 0xFF000000 | (i == 0 ? 0x4A4A4A : i == 1 ? 0x383838 : 0x303030));
        }
        if (strength < 1) ink.rect(x - 9 * u, y - 17 * u, 18 * u, 34 * u, Colors.argb(1 - strength, Colors.BLACK));
    }

    // ---- o mouse

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        double x = px(event.x());
        double y = px(event.y());
        if (sheet.covers(x)) {
            sheet.press(x, y);
            return true;
        }
        for (Spot k : spots) {
            if (!k.has(x, y)) continue;
            k.run.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) { return sheet.drag(px(event.x())); }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sheet.release();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY == 0 || !sheet.covers(px(x))) return false;
        sheet.scroll(scrollY);
        return true;
    }

    @Override
    public void removed() {
        Config c = PaivaPack.config();
        for (Kind k : Kind.values()) if (c.mark(k).fix(k).plain(k)) c.marks.remove(k.name());
        c.save();
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(back); }

    @Override
    public boolean isPauseScreen() { return false; }
}
