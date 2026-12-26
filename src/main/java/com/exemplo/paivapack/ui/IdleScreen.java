package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Idle;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.inventory.Goals;
import com.exemplo.paivapack.inventory.IdleWatch;
import com.exemplo.paivapack.inventory.StoragePreview;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Texts;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O que está guardado há muito tempo sem sair do baú, e quanto isso renderia. */
public final class IdleScreen extends InkScreen {
    private static final float ROW = 56;
    private static final int[] SPANS = {7, 14, 30};
    private int days = SPANS[0];
    private List<IdleWatch.Parked> all;

    public IdleScreen() { super("PaivaSky", null); }

    private void span(int next) {
        days = next;
        all = null;
        scroll = 0;
        enter();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (all == null) all = IdleWatch.list(days);
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        double total = Idle.total(all.stream().map(IdleWatch.Parked::idle).toList());
        title(tall ? Style.TITLE : Style.TITLE_SMALL, total > 0 ? Prices.format(total) + t(" parados", " sitting idle") : t("Itens parados", "Idle items"), margin, base, Colors.WHITE);
        float at = w - margin;
        for (int i = SPANS.length - 1; i >= 0; i--) {
            int span = SPANS[i];
            String text = span + t(" dias", " days");
            at -= pillWidth(text);
            pill("span:" + span, text, at, base - 28 * s, pillWidth(text), 30 * s, days == span, () -> span(span));
            at -= 10 * s;
        }
        float width = w - 2 * margin;
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        String about = about(total);
        for (String l : body.wrap(about, Math.min(width, 760 * s))) {
            ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        if (all.isEmpty()) {
            furthest = 0;
            return;
        }
        float from = y + (tall ? 14 : 2) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        window(from, bottom);
        float row = from - scroll;
        for (int i = 0; i < all.size(); i++) {
            if (row < bottom && row + ROW * s > from) {
                ink.fade(arrive(i));
                row(all.get(i), i, margin, row, width);
                ink.fade(1);
            }
            row += ROW * s;
        }
        noWindow();
        float content = all.size() * ROW * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 20 * s, from, bottom, content);
    }

    private String about(double total) {
        if (!all.isEmpty()) {
            String said = t("Há mais de " + days + " dias no baú, sem ir com você nenhuma vez.", "In storage for over " + days + " days without going with you once.");
            if (!PaivaPack.config().coinGoals || Goals.goals().isEmpty()) return said;
            var goal = Goals.goals().getFirst();
            double left = Goals.price(goal) - Goals.coins();
            if (left <= 0) return said;
            String name = Goals.name(goal);
            return said + " " + (total >= left ? t("Vendendo tudo, já dá a sua meta: " + name + ".", "Selling it all covers your goal: " + name + ".")
                    : t("Vendendo tudo, você cobre " + (int) (100 * total / left) + "% do que falta para " + name + ".", "Selling it all covers " + (int) (100 * total / left) + "% of what is left for " + name + "."));
        }
        if (!IdleWatch.knowsAny()) return t("Abra o Storage e cada mochila uma vez. A conta dos dias começa ali.", "Open your Storage and each backpack once. The day count starts there.");
        return t("Nada que valha 1M ficou " + days + " dias sem uso. A conta começa no dia em que o mod viu o item guardado e zera quando você leva ele com você.",
                "Nothing worth 1M went " + days + " days unused. The count starts the day the mod saw the item stored and resets when you take it with you.");
    }

    private void row(IdleWatch.Parked p, int n, float x, float y, float width) {
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float line = y + 34 * s;
        float icon = 30 * s;
        item(p.item(), x, y + 13 * s, icon, false);
        if (over(x, y, width * 0.5F, ROW * s)) tip(p.item());
        String open = t("Abrir", "Open");
        float at = x + width - pillWidth(open);
        pill("open:" + n, open, at, y + 14 * s, pillWidth(open), 28 * s, false, () -> {
            onClose();
            KeyCommands.send(Storage.command(p.page()).substring(1));
        });
        String coins = Prices.format(p.idle().coins());
        at -= 26 * s;
        ink.text(value, coins, at - value.width(coins), line, 0xFFFFFFFF);
        at -= 110 * s;
        String since = p.idle().days() + t(" dias", " days");
        ink.text(body, since, at - body.width(since), line, Colors.argb(1, Colors.DIM));
        at -= 110 * s;
        String where = StoragePreview.label(p.page());
        if (width / s > 900) {
            ink.text(body, body.fit(where, 190 * s), at - 190 * s, line, Colors.argb(1, Colors.DIM));
            at -= 210 * s;
        }
        String what = (p.idle().count() > 1 ? p.idle().count() + "x " : "") + Texts.plain(p.item().getHoverName());
        ink.text(name, name.fit(what, at - x - icon - 32 * s), x + icon + 16 * s, line, Colors.argb(1, Colors.WHITE));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
    }
}
