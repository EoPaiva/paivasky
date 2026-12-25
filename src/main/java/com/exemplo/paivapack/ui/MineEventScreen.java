package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MineEventPages;
import com.exemplo.paivapack.core.MineEventPages.Page;
import com.exemplo.paivapack.core.MineEvents.Event;
import com.exemplo.paivapack.core.MineMap;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.MineEventWatch;
import com.exemplo.paivapack.world.MineRoute;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O guia dos eventos das minas: o que fazer, o que rende e onde é, com as minas vistas de cima. */
public final class MineEventScreen extends InkScreen {
    private static final int GOLD = MineEventWatch.GOLD;
    private static final int BODY = 0xBDBDBD;
    /** O retângulo das Dwarven Mines, com uma folga. */
    private static final float WEST = -206;
    private static final float NORTH = -172;
    private static final float SPAN = 404;
    private static String last = "";

    private final List<Page> pages = MineEventPages.all();
    private final MineMap map = MineRoute.map();
    private final String[] regions = map.regions();
    private final List<Integer> ground = map.ground(PaivaPack.config().lightVideo ? 6 : 4);
    private Page page;

    public MineEventScreen() {
        super("PaivaSky", null);
        // Abre no que está acontecendo; senão, no último que você viu
        page = pages.stream().filter(p -> MineEventWatch.live(p.kind()) != null).findFirst()
                .orElseGet(() -> pages.stream().filter(p -> p.id().equals(last)).findFirst().orElse(pages.getFirst()));
    }

    private void open(Page next) {
        page = next;
        last = next.id();
        enter();
    }

    /** Quanto falta para acabar, ou vazio se não é agora. */
    private static String left(Page p, long now) {
        if (p.id().equals("weather")) {
            SkyTime.Weather w = SkyTime.weather(now);
            return w.on() ? SkyTime.clock(w.left()) : "";
        }
        if (p.id().equals("cult")) return SkyTime.cultLeft(now) > 0 ? SkyTime.clock(SkyTime.cultLeft(now)) : "";
        Event e = MineEventWatch.live(p.kind());
        return e == null ? "" : SkyTime.clock(e.left(now));
    }

    /** O estado em uma frase, embaixo do nome. */
    private static String state(Page p, long now) {
        if (p.id().equals("weather")) {
            SkyTime.Weather w = SkyTime.weather(now);
            String mist = SkyTime.mistIn(now) == 0 ? "" : t(". Próximo Mist em ", ". Next Mist in ") + SkyTime.clock(SkyTime.mistIn(now));
            return w.on() ? (w.mist() ? "Mist" : "Breeze") + t(" agora, faltam ", " now, ") + SkyTime.clock(w.left()) + t("", " left") + mist
                    : (w.mist() ? "Mist" : "Breeze") + t(" em ", " in ") + SkyTime.clock(w.left()) + (w.mist() ? "" : mist);
        }
        if (p.id().equals("cult")) return SkyTime.cultLeft(now) > 0 ? t("Aberto agora, faltam ", "Open now, ") + SkyTime.clock(SkyTime.cultLeft(now)) + t("", " left")
                : t("Próxima reunião em ", "Next meeting in ") + SkyTime.clock(SkyTime.cultIn(now));
        Event e = MineEventWatch.live(p.kind());
        if (e == null) return "";
        return t("Agora, faltam ", "Now, ") + SkyTime.clock(e.left(now)) + t("", " left") + (e.place().isEmpty() ? "" : ". " + e.place());
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Eventos das minas", "Mines events"), margin, base, Colors.WHITE);
        float from = base + (tall ? 56 : 26) * s;
        float bottom = h - (tall ? 64 : 24) * s;
        float nav = (wide ? 270 : 214) * s;
        float side = Math.min((wide ? 560 : 320) * s, bottom - from - 130 * s);
        float gap = (wide ? 80 : 34) * s;
        float mapX = w - margin - side;

        list(margin, from, nav - (wide ? 60 : 26) * s, now);
        float x = margin + nav;
        guide(x, mapX - gap - x, from, bottom, now);
        chart(mapX, from, side);
        places(mapX, from + side + 26 * s, side);
    }

    private void list(float x, float y, float width, long now) {
        Type small = Style.LABEL.at(s);
        float base = y + 14 * s;
        for (Page p : pages) {
            boolean on = p == page;
            if (on) ink.rect(x - 16 * s, base - 13 * s, Math.max(2, 2 * s), 17 * s, 0xFFFFFFFF);
            String left = left(p, now);
            word("page:" + p.id(), Style.BODY.at(s).fit(p.name(), width - (left.isEmpty() ? 0 : small.width(left) + 10 * s)), x, base, on, () -> open(p));
            if (!left.isEmpty()) ink.text(small, left, x + width - small.width(left), base, Colors.argb(1, GOLD));
            base += (h / s >= 860 ? 38 : 33) * s;
        }
    }

    private void guide(float x, float width, float from, float bottom, long now) {
        window(from - 4 * s, bottom);
        Type body = Style.BODY.at(s);
        float y = from + 22 * s - scroll;
        float start = y;
        int order = 0;
        ink.text(Style.HERO.at(s), page.name(), x, y + 6 * s, Colors.argb(arrive(order), Colors.WHITE));
        y += 38 * s;
        String state = state(page, now);
        if (!state.isEmpty()) {
            ink.text(body, body.fit(state, width), x, y, Colors.argb(arrive(order), GOLD));
            y += 28 * s;
        }
        y = text(page.about(), x, y, width, BODY, arrive(++order)) + 14 * s;
        y = facts(x, y, width, arrive(++order));

        y = head(t("O que fazer", "What to do"), x, y, width, arrive(++order));
        for (int i = 0; i < page.steps().size(); i++) {
            float in = arrive(++order);
            ink.text(Style.VALUE.at(s), "" + (i + 1), x, y, Colors.argb(in, GOLD));
            y = text(page.steps().get(i), x + 26 * s, y, width - 26 * s, Colors.WHITE, in) + 6 * s;
        }
        if (!page.rewards().isEmpty()) {
            y = head(t("O que rende", "What it gives"), x, y + 18 * s, width, arrive(++order));
            float middle = Math.min(220 * s, width * 0.42F);
            for (String[] r : page.rewards()) {
                float in = arrive(++order);
                float one = text(r[0], x, y, middle - 14 * s, BODY, in);
                y = Math.max(one, text(r[1], x + middle, y, width - middle, Colors.WHITE, in)) + 6 * s;
            }
        }
        if (!page.tips().isEmpty()) {
            y = head(t("Dicas", "Tips"), x, y + 18 * s, width, arrive(++order));
            for (String tip : page.tips()) y = text(tip, x, y, width, BODY, arrive(++order)) + 6 * s;
        }
        noWindow();
        float content = y - start + 26 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 14 * s, from, bottom, content);
    }

    private float facts(float x, float y, float width, float in) {
        Type label = Style.LABEL.at(s);
        Type value = Style.VALUE.at(s);
        float at = x;
        for (String[] f : page.facts()) {
            float wide = Math.max(label.width(f[0]), value.width(f[1]));
            if (at > x && at + wide > x + width) {
                at = x;
                y += 52 * s;
            }
            ink.text(label, f[0], at, y, Colors.argb(in, Colors.DIM));
            ink.text(value, value.fit(f[1], width), at, y + 22 * s, Colors.argb(in, Colors.WHITE));
            at += wide + 36 * s;
        }
        return y + 62 * s;
    }

    private float head(String text, float x, float y, float width, float in) {
        ink.text(Style.LABEL.at(s), text, x, y, Colors.argb(in, Colors.DIM));
        ink.rect(x, y + 12 * s, width * in, line(), Colors.argb(0.2, Colors.WHITE));
        return y + 38 * s;
    }

    private float text(String text, float x, float y, float width, int color, float in) {
        Type body = Style.BODY.at(s);
        for (String l : body.wrap(text, width)) {
            ink.text(body, l, x, y, Colors.argb(in, color));
            y += 23 * s;
        }
        return y;
    }

    // ---- as minas vistas de cima

    private float across(double x, float left, float size) { return left + (float) ((x - WEST) / SPAN) * size; }

    private void chart(float x, float y, float size) {
        Event live = MineEventWatch.live(page.kind());
        List<String> lit = live != null && !live.place().isEmpty() ? List.of(live.place()) : page.places();
        boolean whole = lit.isEmpty() && page.person().isEmpty();
        float in = arrive(2);
        float dot = Math.max(1, 2 * s * size / (560 * s));
        for (int node : ground) {
            int[] at = map.floor(node);
            boolean on = lit.contains(regions[node]);
            // O que fica mais alto é mais claro, para dar para ler os andares
            double light = Math.clamp((at[1] - 80) / 130.0, 0, 1);
            double alpha = on ? 0.55 + 0.45 * light : (whole ? 0.3 : 0.2) + 0.35 * light;
            float big = on ? dot * 1.5F : dot;
            ink.dot(across(at[0], x, size) - big / 2, y + (float) ((at[2] - NORTH) / SPAN) * size - big / 2, big, Colors.argb(alpha * in, on ? GOLD : Colors.WHITE));
        }
        if (!page.person().isEmpty()) mark(map.person(page.person()), who(page.person()), x, y, size, in, GOLD);
        List<float[]> taken = new ArrayList<>();
        for (String place : lit) name(place, x, y, size, in, taken);
        var player = minecraft.player;
        if (player == null || !MineEventWatch.inMines()) return;
        float px = Math.clamp(across(player.getX(), x, size), x, x + size);
        float py = Math.clamp(y + (float) ((player.getZ() - NORTH) / SPAN) * size, y, y + size);
        double turn = Math.toRadians(player.getYRot());
        ink.line(px, py, px - (float) Math.sin(turn) * 13 * s, py + (float) Math.cos(turn) * 13 * s, 2 * s, Colors.argb(in, Colors.MOON));
        ink.round(px - 5 * s, py - 5 * s, 10 * s, 10 * s, 5 * s, Colors.argb(in, Colors.MOON));
    }

    private void mark(List<Integer> nodes, String text, float x, float y, float size, float in, int color) {
        if (nodes.isEmpty()) return;
        int[] at = map.floor(nodes.getFirst());
        float px = across(at[0], x, size);
        float py = y + (float) ((at[2] - NORTH) / SPAN) * size;
        ink.round(px - 4 * s, py - 4 * s, 8 * s, 8 * s, 4 * s, Colors.argb(in, color));
        ink.ring(px - 9 * s, py - 9 * s, 18 * s, 18 * s, 9 * s, line(), Colors.argb(0.5 * in, color));
        Type label = Style.LABEL.at(s);
        ink.shaded(label, text, Math.min(px + 16 * s, x + size - label.width(text)), py + 5 * s, Colors.argb(in, Colors.WHITE));
    }

    /** O nome no meio da área; se cair em cima de outro, desce um pouco. */
    private void name(String place, float x, float y, float size, float in, List<float[]> taken) {
        double sumX = 0;
        double sumZ = 0;
        int many = 0;
        for (int node : ground) if (place.equals(regions[node])) {
            int[] at = map.floor(node);
            sumX += at[0];
            sumZ += at[2];
            many++;
        }
        if (many == 0) return;
        Type label = Style.LABEL.at(s);
        float width = label.width(place);
        float px = Math.clamp(across(sumX / many, x, size) - width / 2, x, x + size - width);
        float py = y + (float) ((sumZ / many - NORTH) / SPAN) * size + 5 * s;
        for (float[] o : taken) if (px < o[0] + o[2] + 6 * s && o[0] < px + width + 6 * s && Math.abs(py - o[1]) < 17 * s) py = o[1] + 17 * s;
        taken.add(new float[] {px, py, width});
        ink.shaded(label, place, px, py, Colors.argb(in, Colors.WHITE));
    }

    private static String who(String person) { return person.equals("Star Cult") ? t("Entrada do culto", "Cult entrance") : person; }

    private void places(float x, float y, float width) {
        Type body = Style.BODY.at(s);
        List<String> all = new ArrayList<>(page.places());
        Event live = MineEventWatch.live(page.kind());
        if (live != null && !live.place().isEmpty() && !all.contains(live.place()) && !map.area(live.place()).isEmpty()) all.addFirst(live.place());
        if (!page.person().isEmpty()) all.add(page.person());
        if (!page.where().isEmpty()) y = text(page.where(), x, y, width, BODY, arrive(3)) + 2 * s;
        if (all.isEmpty()) return;
        float at = x;
        float tall = 28 * s;
        y -= 12 * s;
        boolean over = false;
        for (String place : all) {
            String text = who(place);
            float wide = pillWidth(text);
            if (at > x && at + wide > x + width) {
                at = x;
                y += tall + 8 * s;
            }
            over |= pill("go:" + place, text, at, y, wide, tall, place.equals(MineEventWatch.following()), () -> MineEventWatch.follow(place));
            at += wide + 8 * s;
        }
        String how = MineEventWatch.following().isEmpty() ? t("Clique em um para traçar a linha", "Click one to draw the line")
                : t("Clique de novo para tirar a linha", "Click again to remove the line");
        if (y + tall + 26 * s < h) ink.text(body, body.fit(how, width), x, y + tall + 24 * s, Colors.argb(1, over ? BODY : Colors.DIM));
    }
}
