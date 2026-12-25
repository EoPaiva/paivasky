package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MineLedger;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.MineProfit;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** /lucro: o que cada mina rendeu, item por item, nesta sessão ou desde sempre. */
public final class MineScreen extends InkScreen {
    private static final int FRESH = 1000;
    private static boolean ever;
    private static String place = "";
    private MineLedger.Report report;
    private List<String> places = List.of();
    private long read;
    private long asked;

    public MineScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        long now = System.currentTimeMillis();
        if (now - read > FRESH) load(now);
        Type body = Style.BODY.at(s);
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String own = t("Nesta sessão", "This session");
        String all = t("Desde sempre", "All time");
        word("ever", all, w - margin - body.width(all), top, ever, () -> look(true, place));
        word("session", own, w - margin - body.width(all) - 26 * s - body.width(own), top, !ever, () -> look(false, place));

        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Mineração", "Mining"), margin, base, Colors.WHITE);
        float y = base + (tall ? 46 : 34) * s;
        float x = margin;
        for (String p : places) x = word("place:" + p, MineProfit.name(p), x, y, p.equals(place), () -> look(ever, p)) + 26 * s;
        float from = y + (tall ? 56 : 36) * s;
        float bottom = h - (tall ? 72 : 40) * s;
        float left = (wide ? 340 : 230) * s;
        summary(margin, from, left, bottom, now, tall);
        table(margin + left + (wide ? 96 : 40) * s, from, w - margin, bottom);
        foot(margin, h - (tall ? 40 : 18) * s, now);
    }

    private void load(long now) {
        read = now;
        Notebook book = ever ? Notes.book() : MineProfit.session();
        List<String> all = new ArrayList<>(List.of(""));
        all.addAll(MineLedger.places(book));
        places = all;
        if (!all.contains(place)) place = "";
        report = MineLedger.report(book, place, MineProfit::price);
    }

    private void look(boolean total, String at) {
        ever = total;
        place = at;
        read = 0;
        asked = 0;
        enter();
    }

    private void summary(float x, float y, float width, float bottom, long now, boolean tall) {
        MineLedger ledger = MineProfit.ledger();
        long running = place.isEmpty() || place.equals(ledger.place()) ? ledger.running(now) : 0;
        double rate = report.perHour(report.coins(), running);
        Type hero = (tall ? Style.TITLE_SMALL : Style.HERO).at(s);
        ink.text(Style.LABEL.at(s), t("Lucro por hora", "Profit per hour"), x, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 46 : 38) * s;
        ink.text(hero, rate == 0 ? "0" : SkyTime.number(rate), x, y, Colors.argb(1, rate < 0 ? Colors.DANGER : rate > 0 ? Colors.READY : Colors.DIM));
        y += (tall ? 44 : 32) * s;
        y = row(t("Lucro total", "Total profit"), SkyTime.number(report.coins()), report.coins() < 0 ? Colors.DANGER : Colors.WHITE, x, y, width, bottom);
        y = row(t("Tempo minerando", "Time mining"), SkyTime.clock(report.time() + running), Colors.WHITE, x, y, width, bottom);
        for (MineLedger.Line cost : report.costs()) {
            y = row(ItemDrawer.name(cost.id()) + "  " + cost.amount(), "-" + SkyTime.number(cost.coins()), Colors.DANGER, x, y, width, bottom);
        }
        if (!report.powder().isEmpty()) y += 12 * s;
        for (var e : report.powder().entrySet()) {
            double each = report.perHour(e.getValue(), running);
            y = row(t("Pó " + e.getKey(), e.getKey() + " Powder"), SkyTime.number(e.getValue()) + (each > 0 ? t(", " + SkyTime.number(each) + " por hora", ", " + SkyTime.number(each) + " per hour") : ""),
                    Colors.WHITE, x, y, width, bottom);
        }
        if (!report.counts().isEmpty()) y += 12 * s;
        for (var e : report.counts().entrySet()) y = row(MineProfit.counted(e.getKey()), "" + e.getValue(), Colors.WHITE, x, y, width, bottom);
    }

    private float row(String label, String value, int color, float x, float y, float width, float bottom) {
        if (y > bottom) return y;
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(name, name.fit(label, width - number.width(value) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, color));
        return y + 27 * s;
    }

    private void table(float x, float top, float right, float bottom) {
        Type body = Style.BODY.at(s);
        List<MineLedger.Line> lines = report.lines();
        if (lines.isEmpty()) {
            furthest = 0;
            ink.text(Style.ROW.at(s), t("Nada minerado ainda.", "Nothing mined yet."), x, top, Colors.argb(1, Colors.WHITE));
            float y = top + 32 * s;
            for (String l : body.wrap(t("Entre em uma mina e comece. Deixe ligado o aviso dos sacks nas configurações do SkyBlock: é por ele que o mod sabe o que foi guardado.",
                    "Enter a mine and start. Keep the sack notifications on in the SkyBlock settings: they tell the mod what was stored."), Math.min(right - x, 620 * s))) {
                ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
                y += 24 * s;
            }
            return;
        }
        float step = 46 * s;
        float content = lines.size() * step;
        furthest = Math.max(0, content - (bottom - top) - 25 * s);
        float start = top - 25 * s; // o texto da primeira linha fica na altura do resumo
        window(start, bottom);
        double best = Math.max(1, lines.getFirst().coins());
        Type value = Style.VALUE.at(s);
        float each = right - 130 * s;
        float amount = each - 130 * s;
        int first = (int) (scroll / step);
        for (int i = first; i < lines.size(); i++) {
            float y = start + i * step - scroll;
            if (y > bottom) break;
            MineLedger.Line l = lines.get(i);
            float in = arrive((i - first) * 2);
            boolean over = spot("item:" + l.id(), x, y, right - x, step, () -> minecraft.gui.setScreen(new ItemScreen(this, l.id(), ItemStack.EMPTY)));
            ink.fade(in);
            item(ItemDrawer.of(l.id()), x, y + 7 * s, 28 * s, false);
            float mid = y + 25 * s;
            String many = SkyTime.number(l.amount());
            String one = l.coins() > 0 ? SkyTime.number(l.coins() / l.amount()) : "";
            String sum = l.coins() > 0 ? SkyTime.number(l.coins()) : t("sem preço", "no price");
            ink.text(body, body.fit(ItemDrawer.name(l.id()), amount - x - 120 * s), x + 44 * s, mid, Colors.argb(1, over ? Colors.WHITE : 0xDADADA));
            ink.text(body, many, amount - body.width(many), mid, Colors.argb(1, Colors.DIM));
            ink.text(body, one, each - body.width(one), mid, Colors.argb(1, Colors.DIM));
            ink.text(value, sum, right - value.width(sum), mid, Colors.argb(1, l.coins() > 0 ? Colors.WHITE : Colors.DIM));
            bar(x, y + 40 * s, right - x, (float) (l.coins() / best), Colors.WHITE, 0.55);
        }
        ink.fade(1);
        noWindow();
        rail(right + 22 * s, start, bottom, content);
    }

    private void foot(float x, float y, long now) {
        var c = PaivaPack.config();
        x = word("orders", t("Ordem de venda", "Sell offer"), x, y, c.mineOrders, () -> price(true)) + 22 * s;
        x = word("instant", t("Vender na hora", "Instant sell"), x, y, !c.mineOrders, () -> price(false)) + 60 * s;
        if (ever) return;
        boolean sure = now - asked < 4000;
        word("restart", sure ? t("Clique de novo para zerar", "Click again to reset") : t("Zerar esta sessão", "Reset this session"), x, y, sure, () -> {
            if (System.currentTimeMillis() - asked < 4000) {
                MineProfit.restart();
                asked = 0;
                read = 0;
            } else {
                asked = System.currentTimeMillis();
            }
        });
    }

    private void price(boolean orders) {
        PaivaPack.config().mineOrders = orders;
        PaivaPack.config().save();
        read = 0;
    }
}
