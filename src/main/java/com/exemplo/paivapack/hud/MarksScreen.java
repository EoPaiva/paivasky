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

/** O visual de tudo que o mod desenha fora dos painéis, no mundo e na tela: a lista à esquerda, uma amostra viva no meio e os ajustes à direita. */
public final class MarksScreen extends Screen {
    private static final float MARGIN = 56;
    private static final float ROW = 36;
    /** Menos que isso, uma linha encosta na outra: a lista passa a rolar. */
    private static final float LEAST = 28;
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
    /** Quanto a lista rolou, em pontos da tela, e quem tem de ficar à vista. */
    private float down;
    private Kind seek;
    private Sheet sheet;
    private float s;
    private double mx;
    private double my;

    public MarksScreen(Screen back) { this(back, Kind.STAR); }

    public MarksScreen(Screen back, Kind first) {
        super(Component.literal(t("Cores e linhas", "Colors and lines")));
        this.back = back;
        choose(first);
    }

    private static MarkStyle to(Kind k) { return PaivaPack.config().markToChange(k); }

    private void choose(Kind k) {
        if (kind == null || kind.group != k.group) down = 0;
        kind = seek = k;
        MarkStyle m = to(k);
        Sheet next = sheet = new Sheet(k.label(), () -> { }, this::onClose);
        if (k.switched()) next.toggle(t("Aparece", "Shown"), () -> m.on, v -> m.on = v);
        if (k.painted()) next.color(t("Cor", "Color"), k.sample, () -> m.color, v -> m.color = v);
        if (k.vivid()) next.toggle(t("Cor forte", "Strong color"), () -> m.strong, v -> m.strong = v);
        if (k.mob()) {
            next.choice(t("Formato", "Shape"), List.of(t("Corpo", "Body"), t("Cantos", "Corners"), t("Linhas", "Lines"), t("Fundo", "Fill")),
                    () -> m.shape.ordinal(), v -> m.shape = Shape.values()[v]);
            next.head(t("Quando não é o corpo", "When it is not the body"));
        } else if (k.shape.ordinal() <= Shape.PLAIN.ordinal()) {
            next.choice(t("Formato", "Shape"), List.of(t("Cantos", "Corners"), t("Linhas", "Lines"), t("Fundo", "Fill")),
                    () -> List.of(MarkStyle.BOXES).indexOf(m.shape), v -> m.shape = MarkStyle.BOXES[v]);
        }
        if (k.thick()) next.percent(k.shape == Shape.SCREEN ? t("Largura da borda", "Edge width") : t("Grossura da linha", "Line width"), 0.4, 4, () -> m.width, v -> m.width = v);
        if (k.lined()) next.percent(k.screen() && k.shape != Shape.SLOT && !k.line() ? t("Opacidade", "Opacity") : t("Opacidade da linha", "Line opacity"), 0, 1, () -> m.line, v -> m.line = v);
        if (k.filled()) next.slider(t("Opacidade do fundo", "Fill opacity"), 0, 1, 0.02, () -> m.fill, v -> m.fill = v, v -> Math.round(v * 100) + "%");
        if (k.hidden()) next.percent(t("Força atrás da parede", "Strength behind walls"), 0, 1, () -> m.behind, v -> m.behind = v);
        if (k.tall()) {
            next.head(t("Feixe de beacon", "Beacon beam"));
            if (k.shape != Shape.TOWER) next.toggle(t("Mostrar o feixe", "Show the beam"), () -> m.tower, v -> m.tower = v);
            next.percent(t("Largura do feixe", "Beam width"), 0.4, 4, () -> m.towerWidth, v -> m.towerWidth = v)
                    .percent(t("Opacidade do feixe", "Beam opacity"), 0, 1, () -> m.towerLine, v -> m.towerLine = v);
        }
        if (k.lit()) next.toggle(t("Luzes que andam", "Moving lights"), () -> m.lights, v -> m.lights = v);
        if (k.named()) {
            next.head(t("Nome", "Name")).toggle(t("Mostrar o nome", "Show the name"), () -> m.name, v -> m.name = v)
                    .toggle(t("Mostrar a distância", "Show the distance"), () -> m.distance, v -> m.distance = v)
                    .percent(t("Tamanho da letra", "Letter size"), 0.5, 3, () -> m.letters, v -> m.letters = v);
        }
        if (k == Kind.WAYPOINT) next.toggle(t("Mostrar a distância", "Show the distance"), () -> m.distance, v -> m.distance = v);
        if (k.letters() && !k.named()) next.percent(t("Tamanho da letra", "Letter size"), 0.5, 3, () -> m.letters, v -> m.letters = v);
        next.head("");
        if (!k.screen()) next.button(t("Usar em todas as marcas", "Use on all marks"), () -> {
            for (Kind other : Kind.values()) if (other != kind && !other.screen()) to(other).take(m);
        });
        next.button(t("Voltar ao normal", "Reset to normal"), () -> {
            PaivaPack.config().marks.remove(kind.name());
            choose(kind);
        });
    }

    /** Para os testes: a folha aberta. */
    public Sheet sheet() { return sheet; }

    /** Para os testes: traz um nome da lista para a vista. */
    public void reveal(String name) { for (Kind k : Kind.values()) if (k.group == kind.group && k.name().equals(name)) seek = k; }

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
        float end = x;
        for (int i = 0; i < Kind.GROUPS; i++) {
            int n = i;
            String name = Kind.group(i);
            float w = body.width(name);
            if (at > x && at + w > x + 520 * s) {
                at = x;
                y += 34 * s;
            }
            end = Math.max(end, at + w + 22 * s);
            boolean over = spot("g" + i, at - 8 * s, y - 22 * s, w + 16 * s, 34 * s, () -> choose(first(n)));
            ink.text(body, name, at, y, Colors.argb(over || kind.group == i ? 1 : 0.5, Colors.WHITE));
            if (kind.group == i) ink.rect(at, y + 7 * s, w, Math.max(1, Math.round(s)), 0xFFFFFFFF);
            at += w + 22 * s;
        }
        y += 48 * s;
        int many = 0;
        for (Kind k : Kind.values()) if (k.group == kind.group) many++;
        float top = y - 26 * s, floor = h - 92 * s;
        float row = Math.clamp((floor - 4 * s - y) / many, LEAST * s, ROW * s);
        float over = Math.max(0, many * row + 8 * s - (floor - top));
        int n = 0;
        for (Kind k : Kind.values()) {
            if (k.group != kind.group) continue;
            if (k == seek) down = Math.clamp(down, Math.max(0, (n + 1) * row + 8 * s - (floor - top)), n * row);
            n++;
        }
        seek = null;
        down = Math.clamp(down, 0, over);
        y -= down;
        ink.clip(0, top, x + 700 * s, floor - top);
        for (Kind k : Kind.values()) {
            if (k.group != kind.group) continue;
            if (y - row * 0.64F < top - row * 0.5F || y - row * 0.64F > floor - row * 0.5F) {
                end = Math.max(end, x + 34 * s + body.width(k.label()));
                y += row;
                continue;
            }
            MarkStyle m = PaivaPack.config().mark(k);
            float w = 34 * s + body.width(k.label());
            boolean here = spot(k.name(), x - 8 * s, y - row * 0.64F, w + 16 * s, row, () -> choose(k));
            float dot = (k == kind ? 14 : 10) * s;
            int color = Colors.argb(m.on ? 1 : 0.3, m.color(k.sample));
            ink.round(x + 8 * s - dot / 2, y - 5 * s - dot / 2, dot, dot, dot / 2, color);
            ink.text(body, k.label(), x + 34 * s, y, Colors.argb(k == kind || here ? 1 : m.on ? 0.66 : 0.32, Colors.WHITE));
            end = Math.max(end, x + w);
            y += row;
        }
        ink.noClip();
        if (over > 0) {
            float track = floor - top, bar = track * track / (track + over);
            ink.round(x - 22 * s, top, 4 * s, track, 2 * s, Colors.argb(0.08, Colors.WHITE));
            ink.round(x - 22 * s, top + (track - bar) * down / over, 4 * s, bar, 2 * s, Colors.argb(0.4, Colors.WHITE));
        }
        String all = t("Todas ao normal", "Reset all");
        boolean reset = spot("reset", x - 8 * s, h - 78 * s, body.width(all) + 16 * s, 34 * s, () -> {
            PaivaPack.config().marks.clear();
            choose(kind);
        });
        ink.text(body, all, x, h - 56 * s, Colors.argb(reset ? 1 : 0.5, Colors.WHITE));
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
        if (kind.tall() && m.tower) {
            float half = size * 0.09F * (float) m.towerWidth, top = y - size * 1.5F;
            ink.rect(middle - half * 2.2F, top, half * 4.4F, y - top, Colors.argb(0.3 * m.towerLine * dim, color));
            ink.rect(middle - half, top, 2 * half, y - top, Colors.argb(m.towerLine * dim, color));
        }
        if (m.shape.ordinal() > Shape.LINE.ordinal()) {
            special(m, middle, y, size, color, dim);
        } else if (m.shape == Shape.BODY) {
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

    /** O que não é caixa nem linha: círculos, letras, barras, bordas e espaços do inventário. */
    private void special(MarkStyle m, float x, float y, float size, int color, float strength) {
        int stroke = Colors.argb(m.line * strength, color);
        int thick = Math.max(1, Math.round(3 * s * (float) m.width));
        switch (m.shape) {
            case RING -> {
                float flat = 0.42F;
                if (m.fill > 0) for (float up = -size * flat; up < size * flat; up += 2) {
                    float half = size * (float) Math.sqrt(Math.max(0, 1 - up * up / (size * size * flat * flat)));
                    ink.rect(x - half, y + up, 2 * half, 2, Colors.argb(m.fill * strength, color));
                }
                int parts = 48;
                for (int i = 0; i < parts; i++) {
                    double a = 2 * Math.PI * i / parts, b = 2 * Math.PI * (i + 1) / parts;
                    ink.line(x + size * (float) Math.cos(a), y + size * flat * (float) Math.sin(a), x + size * (float) Math.cos(b), y + size * flat * (float) Math.sin(b), thick, stroke);
                }
            }
            case SLOT -> {
                float cell = size * 0.5F, gap = cell * 0.18F, left = x - 1.5F * cell - gap;
                for (int i = 0; i < 9; i++) {
                    float cx = left + i % 3 * (cell + gap), cy = y - 1.5F * cell - gap + i / 3 * (cell + gap);
                    ink.round(cx, cy, cell, cell, cell * 0.16F, Colors.argb(0.1, Colors.WHITE));
                    boolean mine = kind == Kind.REST_SLOT ? i != 4 : kind == Kind.BOUND_SLOT ? i == 3 || i == 5 : kind == Kind.LOCKED_SLOT ? i % 2 == 0 : i == 4;
                    if (!mine) continue;
                    if (m.fill > 0) ink.round(cx, cy, cell, cell, cell * 0.16F, Colors.argb(m.fill * strength, color));
                    if (kind == Kind.RARITY_SLOT) ink.rect(cx, cy + cell - thick, cell, thick, stroke);
                    else if (kind.lined()) ink.ring(cx, cy, cell, cell, cell * 0.16F, thick, stroke);
                }
                if (kind == Kind.BOUND_SLOT) ink.line(left + cell / 2, y, left + 2.5F * cell + 2 * gap, y, thick, Colors.argb(0.55 * m.line * strength, color));
            }
            case BAR -> {
                float high = Math.max(1, 6 * s * (float) m.width);
                ink.round(x - size, y, 2 * size, high, high / 2, Colors.argb(m.fill * strength, Colors.BLACK));
                ink.ring(x - size - 1, y - 1, 2 * size + 2, high + 2, high / 2 + 1, 1, Colors.argb(0.16 * strength, Colors.WHITE));
                ink.round(x - size, y, 1.4F * size, high, high / 2, stroke);
                ink.shaded(Style.VALUE.at(1.4F * s * (float) m.letters), kind == Kind.HEALTH ? "1.420 / 2.030" : "840 / 1.200", x - size, y - 12 * s, Colors.argb(strength, Colors.WHITE));
            }
            case TOWER -> ink.round(x - size * 0.2F, y, size * 0.4F, size * 0.8F, size * 0.05F, Colors.argb(0.16 * strength, Colors.WHITE));
            case SCREEN -> {
                float tall = size * 1.1F, step = tall * 0.22F * (float) m.width / 10;
                ink.rect(x - size, y - tall / 2, 2 * size, tall, Colors.argb(0.08, Colors.WHITE));
                for (int i = 0; i < 10 && i * step < tall / 2; i++) {
                    float part = 1 - i / 10F, at = i * step;
                    int c = Colors.argb(0.6 * m.line * strength * part * part, color);
                    ink.rect(x - size + at, y - tall / 2 + at, 2 * (size - at), step, c);
                    ink.rect(x - size + at, y + tall / 2 - at - step, 2 * (size - at), step, c);
                    ink.rect(x - size + at, y - tall / 2 + at + step, step, tall - 2 * (at + step), c);
                    ink.rect(x + size - at - step, y - tall / 2 + at + step, step, tall - 2 * (at + step), c);
                }
            }
            default -> {
                if (kind == Kind.TAB) ink.rect(x - size, y - size * 0.4F, 2 * size, size * 0.6F, Colors.argb(m.fill * strength, Colors.BLACK));
                Type type = (kind == Kind.WAYPOINT || kind == Kind.FLOATING || kind == Kind.DEFENSE || kind == Kind.TAB ? Style.MARK : Style.ALERT).at(s * (float) m.letters);
                String text = type.fit(kind == Kind.COUNTDOWN ? "4,2s" : kind == Kind.FLOATING ? "3,5s" : kind == Kind.DEFENSE ? "1.150" : kind.label(), 3 * size);
                ink.shaded(type, text, x - type.width(text) / 2, y, Colors.argb(m.line * strength, kind == Kind.WAYPOINT ? Colors.WHITE : color));
                if (kind == Kind.WAYPOINT) ink.round(x - type.width(text) / 2 - 18 * s, y - 14 * s, 10 * s, 10 * s, 5 * s, stroke);
                if (kind.thick()) ink.rect(x - size * 0.6F, y + 20 * s, 1.2F * size, thick, stroke);
            }
        }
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
        if (!m.lights || !kind.lit()) return;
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
        if (scrollY == 0) return false;
        if (sheet.covers(px(x))) sheet.scroll(scrollY);
        else down -= (float) scrollY * 2 * LEAST * s;
        return true;
    }

    @Override
    public void removed() {
        Config c = PaivaPack.config();
        for (Kind k : Kind.values()) if (c.marks.containsKey(k.name()) && c.mark(k).fix(k).same(c.usual(k))) c.marks.remove(k.name());
        c.save();
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(back); }

    @Override
    public boolean isPauseScreen() { return false; }
}
