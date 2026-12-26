package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Fortune;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.FortuneWatch;
import com.exemplo.paivapack.inventory.Goals;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Purse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O patrimônio de cada dia em uma linha: em cima tudo, embaixo só as moedas. */
public final class FortuneScreen extends InkScreen {
    private static final int[] SPANS = {7, 30, 90, 365};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM");
    private int span = 30;
    private List<Fortune.Day> days;

    public FortuneScreen() {
        super("PaivaSky", null);
        FortuneWatch.look();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (days == null) days = Fortune.days(Notes.book(), Purse.today(), span);
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float at = w - margin;
        for (int i = SPANS.length - 1; i >= 0; i--) {
            int next = SPANS[i];
            String text = next == 365 ? t("1 ano", "1 year") : next + t(" dias", " days");
            at -= pillWidth(text);
            pill("span:" + next, text, at, top - 20 * s, pillWidth(text), 28 * s, span == next, () -> {
                span = next;
                days = null;
                enter();
            });
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, days.isEmpty() ? t("Seu patrimônio", "Your worth") : Prices.format(days.getLast().total()), margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        String note = t("Conta a bolsa, o banco, o que está com você, os sacks e as mochilas que o mod já viu. Acessórios e guarda-roupa ficam de fora.",
                "Counts your purse, bank, what you carry, sacks and the backpacks the mod has seen. Accessories and wardrobe are left out.");
        if (days.isEmpty()) note = t("Entre no SkyBlock com o mod ligado e o primeiro dia aparece aqui. ", "Join SkyBlock with the mod on and the first day shows up here. ") + note;
        else if (!Goals.knowsBank()) note += t(" O banco entra no próximo depósito ou saque.", " The bank joins at your next deposit or withdrawal.");
        for (String l : body.wrap(note, Math.min(w - 2 * margin, 900 * s))) {
            ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        if (days.isEmpty()) return;
        Type value = Style.VALUE.at(s);
        double change = Fortune.change(days);
        String moved = days.size() < 2 ? t("Amanhã já dá para comparar", "Tomorrow there will be something to compare")
                : (change >= 0 ? "+" : "-") + Prices.format(Math.abs(change)) + t(" desde ", " since ") + date(days.getFirst());
        y += (tall ? 16 : 2) * s;
        ink.text(value, moved, margin, y, Colors.argb(1, days.size() < 2 ? Colors.DIM : change >= 0 ? Colors.READY : Colors.DANGER));
        chart(margin, y + (tall ? 40 : 20) * s, w - 2 * margin, h - (tall ? 96 : 40) * s);
    }

    private static String date(Fortune.Day d) { return LocalDate.ofEpochDay(d.day()).format(DATE); }

    private void chart(float x, float from, float width, float floor) {
        Type small = Style.LABEL.at(s);
        double most = days.stream().mapToDouble(Fortune.Day::total).max().orElse(1);
        String high = Prices.format(most);
        float left = x + small.width(high) + 18 * s;
        float right = x + width;
        long first = days.getFirst().day();
        long wide = Math.max(1, days.getLast().day() - first);
        float up = floor - from;
        ink.text(small, high, x, from + 5 * s, Colors.argb(1, Colors.DIM));
        ink.text(small, "0", x, floor + 4 * s, Colors.argb(1, Colors.DIM));
        ink.rect(left, floor, right - left, line(), Colors.argb(0.2, Colors.WHITE));
        float in = arrive(1);
        float thick = Math.max(2, 2 * s);
        Fortune.Day near = null;
        float nearX = 0;
        for (int i = 0; i < days.size(); i++) {
            Fortune.Day d = days.get(i);
            float px = days.size() == 1 ? right : left + (right - left) * (d.day() - first) / wide;
            float all = floor - (float) (up * d.total() / most) * in;
            float coins = floor - (float) (up * d.coins() / most) * in;
            if (i > 0) {
                Fortune.Day b = days.get(i - 1);
                float bx = left + (right - left) * (b.day() - first) / wide;
                ink.line(bx, floor - (float) (up * b.coins() / most) * in, px, coins, line(), Colors.argb(0.5, Colors.WHITE));
                ink.line(bx, floor - (float) (up * b.total() / most) * in, px, all, thick, 0xFFFFFFFF);
            }
            if (near == null || Math.abs(mx - px) < Math.abs(mx - nearX)) {
                near = d;
                nearX = px;
            }
        }
        Fortune.Day last = days.getLast();
        float size = 8 * s;
        ink.round(right - size / 2, floor - (float) (up * last.total() / most) * in - size / 2, size, size, size / 2, 0xFFFFFFFF);
        String begin = date(days.getFirst());
        String end = date(last);
        if (days.size() > 1) ink.text(small, begin, left, floor + 24 * s, Colors.argb(1, Colors.DIM));
        ink.text(small, end, right - small.width(end), floor + 24 * s, Colors.argb(1, Colors.DIM));
        String key = t("Linha fina: só moedas", "Thin line: coins only");
        ink.text(small, key, left + (right - left - small.width(key)) / 2, floor + 24 * s, Colors.argb(1, Colors.DIM));
        if (near == null || !over(left, from, right - left + size, floor - from)) return;
        ink.rect(nearX, from, line(), floor - from, Colors.argb(0.35, Colors.WHITE));
        tip(List.of(date(near) + "  " + Prices.format(near.total()), t("Moedas ", "Coins ") + Prices.format(near.coins()), t("Itens ", "Items ") + Prices.format(near.items())));
    }
}
