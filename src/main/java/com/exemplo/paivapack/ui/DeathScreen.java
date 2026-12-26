package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Danger;
import com.exemplo.paivapack.core.DeathLog.Death;
import com.exemplo.paivapack.core.DeathLog.Hit;
import com.exemplo.paivapack.core.DeathLog.Point;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Deaths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Como foi cada morte desde que o jogo abriu: a vida caindo, os golpes e o que estava em recarga. */
public final class DeathScreen extends InkScreen {
    private static final int ROW = 40;
    /** Menos que isto deixaria a linha esticada demais. */
    private static final long SHORTEST = 3000;
    private static final float PLACE = 48;
    private int index;
    private boolean listing;

    public DeathScreen() { super("PaivaSky", null); }

    private void go(int to) {
        index = to;
        scroll = 0;
        enter();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        List<Death> all = Deaths.all();
        Type body = Style.BODY.at(s);
        float base = top + (tall ? 88 : 46) * s;
        float y = base + (tall ? 40 : 26) * s;
        if (all.isEmpty()) {
            title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Nenhuma morte", "No deaths"), margin, base, Colors.WHITE);
            for (String l : body.wrap(t("Quando você morrer, aqui aparece a sua vida nos últimos 10 segundos, cada golpe e o que estava em recarga.",
                    "When you die, this shows your health over the last 10 seconds, every hit and what was on cooldown."), Math.min(w - 2 * margin, 600 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            places(margin, y + 24 * s, Math.min(w - 2 * margin, 760 * s), h - (tall ? 56 : 24) * s);
            return;
        }
        if (listing) {
            title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Onde você mais morre", "Where you die most"), margin, base, Colors.WHITE);
            String back = t("Última morte", "Last death");
            pill("places", back, w - margin - pillWidth(back), top - 20 * s, pillWidth(back), 28 * s, false, () -> list(false));
            places(margin, base + (tall ? 40 : 14) * s, Math.min(w - 2 * margin, 760 * s), h - (tall ? 56 : 24) * s);
            return;
        }
        index = Math.clamp(index, 0, all.size() - 1);
        Death d = all.get(index);
        float right = w - margin;
        if (all.size() > 1) {
            String next = t("Mais nova", "Newer");
            String back = t("Mais antiga", "Older");
            if (index > 0) pill("newer", next, right - pillWidth(next), top - 20 * s, pillWidth(next), 28 * s, false, () -> go(index - 1));
            if (index < all.size() - 1) pill("older", back, right - pillWidth(next) - 10 * s - pillWidth(back), top - 20 * s, pillWidth(back), 28 * s, false, () -> go(index + 1));
        }
        if (PaivaPack.config().dangerRooms && !Danger.places(Notes.book()).isEmpty()) {
            String places = t("Onde você mais morre", "Where you die most");
            pill("places", places, right - pillWidth(places), base - 26 * s, pillWidth(places), 28 * s, false, () -> list(true));
        }
        title(tall ? Style.TITLE : Style.TITLE_SMALL, Deaths.cause(d), margin, base, Colors.WHITE);
        List<String> about = new ArrayList<>(List.of(DropScreen.ago(System.currentTimeMillis() - d.when())));
        if (!d.place().isEmpty()) about.add(d.place());
        if (d.took() >= 0) about.add(Prices.format(d.most()) + Deaths.lost(d));
        ink.text(body, body.fit(String.join(", ", about), w - 2 * margin), margin, y, Colors.argb(1, Colors.DIM));
        float from = y + (tall ? 60 : 30) * s;
        float bottom = h - (tall ? 72 : 34) * s;
        float gap = (wide ? 100 : 48) * s;
        float side = (w - 2 * margin) * 0.3F;
        chart(d, margin, from, w - 2 * margin - side - gap, bottom - from);
        hits(d, right - side, from, side, bottom);
    }

    private void list(boolean on) {
        listing = on;
        scroll = 0;
        enter();
    }

    /** Os lugares da dungeon, do que mais mata ao que menos. */
    private void places(float x, float from, float width, float bottom) {
        List<Danger.Place> all = PaivaPack.config().dangerRooms ? Danger.places(Notes.book()) : List.of();
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float row = PLACE * s;
        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += row) {
            if (y >= bottom || y + row <= from) continue;
            Danger.Place p = all.get(i);
            ink.fade(arrive(i));
            ink.text(name, name.fit(p.name(), width * 0.42F), x, y + 30 * s, 0xFFFFFFFF);
            ink.text(body, body.fit(p.by(), width * 0.36F), x + width * 0.46F, y + 30 * s, Colors.argb(1, Colors.DIM));
            String times = p.deaths() + (p.deaths() == 1 ? t(" morte", " death") : t(" mortes", " deaths"));
            ink.text(value, times, x + width - value.width(times), y + 30 * s, 0xFFFFFFFF);
            ink.rect(x, y + row - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
            ink.fade(1);
        }
        noWindow();
        furthest = Math.max(0, all.size() * row - (bottom - from));
        rail(x + width + 20 * s, from, bottom, all.size() * row);
    }

    private void chart(Death d, float x, float y, float width, float height) {
        Type small = Style.LABEL.at(s);
        float in = arrive(1);
        long most = Math.max(1, d.points().stream().mapToLong(Point::health).max().orElse(1));
        long span = Math.max(SHORTEST, d.points().getFirst().at());
        String high = Prices.format(most);
        ink.fade(in);
        ink.text(small, high, x, y + 10 * s, Colors.argb(1, Colors.DIM));
        float left = x + small.width(high) + 16 * s;
        float right = x + width;
        float floor = y + height - 26 * s;
        float ceiling = y + 6 * s;
        ink.text(small, "0", x, floor + 4 * s, Colors.argb(1, Colors.DIM));
        ink.rect(left, floor, right - left, line(), Colors.argb(0.2, Colors.WHITE));
        for (long at = 0; at <= span; at += 2000) {
            String tick = at == 0 ? t("morte", "death") : at / 1000 + " s";
            float px = right - (right - left) * at / span;
            ink.text(small, tick, Math.clamp(px - small.width(tick) / 2, left, right - small.width(tick)), floor + 24 * s, Colors.argb(1, Colors.DIM));
        }
        float thick = Math.max(2, Math.round(2 * s));
        Hit big = d.biggest();
        List<Point> points = d.points();
        for (int i = 0; i + 1 < points.size(); i++) {
            Point a = points.get(i);
            Point b = points.get(i + 1);
            float x0 = right - (right - left) * a.at() / span;
            float x1 = right - (right - left) * b.at() / span;
            float y0 = floor - (floor - ceiling) * a.health() / most;
            float y1 = floor - (floor - ceiling) * b.health() / most;
            ink.rect(x0, y0, x1 - x0, floor - y0, Colors.argb(0.05, Colors.WHITE));
            ink.rect(x0, y0 - thick / 2, x1 - x0 + thick / 2, thick, Colors.argb(1, Colors.WHITE));
            boolean worst = big != null && b.at() == big.at() && a.health() - b.health() == big.damage();
            ink.rect(x1 - thick / 2, Math.min(y0, y1) - thick / 2, thick, Math.abs(y1 - y0) + thick, Colors.argb(1, worst ? Colors.DANGER : Colors.WHITE));
            if (worst) {
                Type value = Style.VALUE.at(s);
                String text = "-" + Prices.format(big.damage());
                boolean before = x1 + 12 * s + value.width(text) > right;
                ink.text(value, text, before ? x1 - 12 * s - value.width(text) : x1 + 12 * s, before ? y0 + 24 * s : Math.max(y0 + 14 * s, (y0 + y1) / 2), Colors.argb(1, Colors.DANGER));
            }
        }
        if (over(left, y, right - left, floor - y)) read(points, left, right, ceiling, floor, span);
        ink.fade(1);
    }

    /** A vida no instante em que o mouse está. */
    private void read(List<Point> points, float left, float right, float ceiling, float floor, long span) {
        double at = (right - mx) / (right - left) * span;
        long health = -1;
        for (Point p : points) if (p.at() >= at) health = p.health();
        if (health < 0) return;
        Type small = Style.LABEL.at(s);
        String text = Deaths.seconds(Math.round(at)) + ": " + Prices.format(health);
        ink.rect(mx, ceiling, line(), floor - ceiling, Colors.argb(0.35, Colors.WHITE));
        ink.shaded(small, text, Math.clamp(mx + 10 * s, left, right - small.width(text)), floor - 10 * s, Colors.argb(1, Colors.WHITE));
    }

    private void hits(Death d, float x, float from, float width, float bottom) {
        Type label = Style.LABEL.at(s);
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float y = from;
        if (!d.saves().isEmpty()) {
            ink.text(label, t("Ainda em recarga", "Still on cooldown"), x, y + 10 * s, Colors.argb(1, Colors.DIM));
            y += 18 * s;
            for (String each : d.saves()) {
                int cut = each.lastIndexOf(' ');
                ink.text(name, name.fit(each.substring(0, cut), width - 70 * s), x, y + 24 * s, Colors.argb(1, Colors.WHITE));
                ink.text(value, each.substring(cut + 1), x + width - value.width(each.substring(cut + 1)), y + 24 * s, Colors.argb(1, Colors.DANGER));
                y += 32 * s;
            }
            y += 26 * s;
        }
        List<Hit> hits = d.hits();
        ink.text(label, hits.size() == 1 ? t("Um golpe", "One hit") : hits.size() + t(" golpes, do último ao primeiro", " hits, last to first"), x, y + 10 * s, Colors.argb(1, Colors.DIM));
        y += 22 * s;
        window(y, bottom);
        float row = ROW * s;
        float at = y - scroll;
        Hit big = d.biggest();
        for (int i = hits.size() - 1, order = 2; i >= 0; i--, order++) {
            Hit hit = hits.get(i);
            if (at < bottom && at + row > y) {
                ink.fade(arrive(order));
                String lost = "-" + Prices.format(hit.damage());
                ink.text(name, hit.at() == 0 ? t("na morte", "at death") : Deaths.seconds(hit.at()) + t(" antes", " before"), x, at + row / 2 + 5 * s, Colors.argb(1, Colors.WHITE));
                ink.text(value, lost, x + width - value.width(lost), at + row / 2 + 5 * s, Colors.argb(1, hit.equals(big) ? Colors.DANGER : Colors.WHITE));
                ink.rect(x, at + row - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
                ink.fade(1);
            }
            at += row;
        }
        noWindow();
        float content = at + scroll - y;
        furthest = Math.max(0, content - (bottom - y));
        rail(x + width + 14 * s, y, bottom, content);
    }
}
