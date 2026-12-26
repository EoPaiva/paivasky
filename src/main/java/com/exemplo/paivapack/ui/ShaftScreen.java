package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.ShaftLog;
import com.exemplo.paivapack.core.ShaftMap;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Shaft;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /mineshaft: o que cada tipo de Mineshaft e de corpo rendeu até hoje. */
public final class ShaftScreen extends InkScreen {
    private enum View { SHAFTS, CORPSES, ITEMS }

    /** @param more o que fica entre o nome e o valor */
    private record Line(String name, String many, String more, double coins) { }

    private static View view = View.SHAFTS;
    private static boolean session;
    private List<ShaftLog.Visit> visits = visits();
    private List<Line> lines = lines();

    public ShaftScreen() { super("PaivaSky", null); }

    private static List<ShaftLog.Visit> visits() { return session ? Shaft.session() : Shaft.all(); }

    private void only(boolean now) {
        session = now;
        visits = visits();
        look(view);
    }

    private List<Line> lines() {
        return switch (view) {
            case SHAFTS -> ShaftLog.shafts(visits).stream().map(l -> new Line(l.key().isEmpty() ? "Mineshaft" : ShaftMap.name(l.key()), l.count() + "x", SkyTime.clock(l.time()), l.each())).toList();
            case CORPSES -> ShaftLog.corpses(visits).stream().map(l -> new Line(l.key(), l.count() + "x", "", l.each())).toList();
            case ITEMS -> ShaftLog.items(visits).stream().map(i -> new Line(i.name(), SkyTime.number(i.count()), "", i.worth())).toList();
        };
    }

    private void look(View next) {
        view = next;
        lines = lines();
        scroll = scrollTo = 0;
        enter();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "Mineshaft", margin, base, Colors.WHITE);
        float y = base + (tall ? 46 : 34) * s;
        float x = word("shafts", t("Por tipo", "By type"), margin, y, view == View.SHAFTS, () -> look(View.SHAFTS)) + 26 * s;
        x = word("corpses", t("Por corpo", "By corpse"), x, y, view == View.CORPSES, () -> look(View.CORPSES)) + 26 * s;
        word("items", t("Itens", "Items"), x, y, view == View.ITEMS, () -> look(View.ITEMS));
        String all = t("Tudo", "All time"), now = t("Esta sessão", "This session"), clear = t("Zerar sessão", "Reset session");
        Type body = Style.BODY.at(s);
        x = w - margin - body.width(all) - body.width(now) - 26 * s - (session ? body.width(clear) + 26 * s : 0);
        if (session) x = word("reset", clear, x, y, false, () -> {
            Shaft.restart();
            only(true);
        }) + 26 * s;
        x = word("session", now, x, y, session, () -> only(true)) + 26 * s;
        word("all", all, x, y, !session, () -> only(false));
        float from = y + (tall ? 56 : 36) * s;
        float bottom = h - (tall ? 72 : 30) * s;
        float left = (wide ? 340 : 230) * s;
        summary(margin, from, left, tall);
        table(margin + left + (wide ? 96 : 40) * s, from, w - margin, bottom);
    }

    private void summary(float x, float y, float width, boolean tall) {
        double rate = session ? ShaftLog.perHour(visits, Shaft.worked()) : ShaftLog.perHour(visits);
        double total = visits.stream().mapToDouble(ShaftLog.Visit::profit).sum();
        long time = visits.stream().mapToLong(v -> v.time).sum();
        ink.text(Style.LABEL.at(s), session ? t("Lucro por hora, com a busca", "Profit per hour, search included") : t("Lucro por hora lá dentro", "Profit per hour inside"), x, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 46 : 38) * s;
        ink.text((tall ? Style.TITLE_SMALL : Style.HERO).at(s), rate == 0 ? "0" : SkyTime.number(rate), x, y, Colors.argb(1, rate < 0 ? Colors.DANGER : rate > 0 ? Colors.READY : Colors.DIM));
        y += (tall ? 44 : 32) * s;
        y = row(t("Lucro total", "Total profit"), SkyTime.number(total), x, y, width);
        double keys = ShaftLog.keys(visits);
        if (keys > 0) y = row(t("Gasto em chaves", "Spent on keys"), SkyTime.number(keys), x, y, width);
        y = row("Mineshafts", "" + visits.size(), x, y, width);
        y = row(t("Corpos abertos", "Corpses opened"), "" + visits.stream().mapToInt(v -> v.corpses.size()).sum(), x, y, width);
        if (!visits.isEmpty()) y = row(t("Lucro por visita", "Profit per visit"), SkyTime.number(total / visits.size()), x, y, width);
        row(t("Tempo lá dentro", "Time inside"), SkyTime.clock(time), x, y, width);
    }

    private float row(String label, String value, float x, float y, float width) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(name, name.fit(label, width - number.width(value) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, Colors.WHITE));
        return y + 27 * s;
    }

    private void table(float x, float top, float right, float bottom) {
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        if (lines.isEmpty()) {
            furthest = 0;
            ink.text(Style.ROW.at(s), t("Nenhum corpo aberto ainda.", "No corpse opened yet."), x, top, Colors.argb(1, Colors.WHITE));
            float y = top + 32 * s;
            for (String l : body.wrap(t("Entre em um Mineshaft. Cada visita e cada corpo aparecem aqui, já sem o preço da chave.", "Enter a Mineshaft. Every visit and corpse shows up here, minus the price of the key."),
                    Math.min(right - x, 620 * s))) {
                ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
                y += 24 * s;
            }
            return;
        }
        float step = 44 * s;
        float content = lines.size() * step;
        furthest = Math.max(0, content - (bottom - top) - 25 * s);
        float start = top - 25 * s;
        window(start, bottom);
        double best = Math.max(1, lines.stream().mapToDouble(Line::coins).max().orElse(1));
        int first = (int) (scroll / step);
        for (int i = first; i < lines.size(); i++) {
            float y = start + i * step - scroll;
            if (y > bottom) break;
            Line l = lines.get(i);
            float mid = y + 25 * s;
            ink.fade(arrive((i - first) * 2));
            String sum = SkyTime.number(l.coins());
            ink.text(body, body.fit(l.name(), right - x - 330 * s), x, mid, Colors.argb(1, 0xDADADA));
            ink.text(body, l.many(), right - 230 * s - body.width(l.many()), mid, Colors.argb(1, Colors.DIM));
            ink.text(body, l.more(), right - 120 * s - body.width(l.more()), mid, Colors.argb(1, Colors.DIM));
            ink.text(value, sum, right - value.width(sum), mid, Colors.argb(1, l.coins() < 0 ? Colors.DANGER : Colors.WHITE));
            bar(x, y + 39 * s, right - x, (float) Math.max(0, l.coins() / best), Colors.WHITE, 0.55);
        }
        ink.fade(1);
        noWindow();
        rail(right + 22 * s, start, bottom, content);
    }
}
