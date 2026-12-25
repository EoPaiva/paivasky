package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.DropLog;
import com.exemplo.paivapack.core.Ledger.Flow;
import com.exemplo.paivapack.core.MonthRecap;
import com.exemplo.paivapack.core.MonthRecap.Day;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Drops;
import com.exemplo.paivapack.world.RunCoach;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O mês do jogador em uma tela: cada dia no calendário, as moedas, as dungeons e os drops. */
public final class MonthScreen extends InkScreen {
    private static final String[] PT = {"Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"};
    private static final String[] EN = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
    private static final String[] WEEK_PT = {"S", "T", "Q", "Q", "S", "S", "D"};
    private static final String[] WEEK_EN = {"M", "T", "W", "T", "F", "S", "S"};
    private static final int WEEKS = 6;
    private static final int ROWS = 5;

    /** A conta é feita ao abrir e ao trocar de mês: nada disso muda enquanto se olha. */
    private MonthRecap now;
    private Flow coins;
    private boolean before;

    public MonthScreen() {
        super("PaivaSky", null);
        read();
    }

    private void read() {
        YearMonth month = YearMonth.now().minusMonths(before ? 1 : 0);
        now = MonthRecap.of(month, Notes.book(), RunCoach.log(), Drops.log(), ZoneId.systemDefault());
        coins = now.coins(Notes.book());
    }

    private static String name(YearMonth month) { return t(PT[month.getMonthValue() - 1], EN[month.getMonthValue() - 1]); }

    private static String signed(long coins) { return coins == 0 ? "0" : (coins > 0 ? "+" : "-") + Prices.format(Math.abs(coins)); }

    private static int color(long coins) { return coins > 0 ? Colors.READY : coins < 0 ? Colors.DANGER : Colors.WHITE; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        YearMonth today = YearMonth.now();
        float at = w - margin;
        for (boolean old : new boolean[] {false, true}) {
            String text = name(old ? today.minusMonths(1) : today);
            at -= pillWidth(text);
            pill(old ? "before" : "now", text, at, top - 20 * s, pillWidth(text), 28 * s, before == old, () -> {
                before = old;
                read();
                enter();
            });
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, name(now.month()), margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        if (now.empty()) {
            for (String l : body.wrap(t("Nada anotado neste mês. Jogue com o mod ligado e ele guarda as horas, as moedas, as dungeons e os drops de cada dia.",
                    "Nothing noted this month. Play with the mod on and it keeps the hours, coins, dungeons and drops of each day."), Math.min(w - 2 * margin, 600 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            return;
        }
        ink.text(body, summary(), margin, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 44 : 24) * s;
        float bottom = h - (tall ? 60 : 24) * s;
        float gap = (wide ? 90 : 44) * s;
        float left = Math.min((w - 2 * margin) * 0.42F, (bottom - y - 26 * s) / WEEKS * 7);
        calendar(margin, y, left);
        float x = margin + left + gap;
        float width = (w - margin - x - gap) / 2;
        money(x, y, 2 * width + gap);
        y += 92 * s;
        runs(x, y, width, bottom);
        drops(x + width + gap, y, width, bottom);
    }

    private String summary() {
        int days = now.played();
        String in = days == 1 ? t("1 dia", "1 day") : days + t(" dias", " days");
        return now.minutes() == 0 ? t("Você jogou em ", "You played on ") + in : MonthRecap.hours(now.minutes()) + t(" no SkyBlock, em ", " in SkyBlock, over ") + in;
    }

    /** Quanto mais claro o quadrado, mais tempo de jogo naquele dia. */
    private void calendar(float x, float y, float width) {
        Type small = Style.LABEL.at(s);
        float step = width / 7;
        float size = step - Math.max(2, 5 * s);
        for (int i = 0; i < 7; i++) {
            String day = t(WEEK_PT[i], WEEK_EN[i]);
            ink.text(small, day, x + i * step + (size - small.width(day)) / 2, y + 12 * s, Colors.argb(1, Colors.DIM));
        }
        y += 26 * s;
        long most = Math.max(1, now.days().stream().mapToLong(Day::minutes).max().orElse(1));
        int first = now.month().atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < now.days().size(); i++) {
            Day d = now.days().get(i);
            int cell = first + i;
            float cx = x + cell % 7 * step;
            float cy = y + cell / 7 * step;
            // Um dia com runs ou moedas de antes de o mod contar as horas também aparece
            double part = d.quiet() ? 0.05 : 0.16 + 0.74 * d.minutes() / most;
            boolean over = over(cx, cy, size, size);
            ink.fade(arrive(cell / 7 * 2));
            ink.rect(cx, cy, size, size, Colors.argb(over ? Math.min(1, part + 0.1) : part, Colors.WHITE));
            String number = "" + (i + 1);
            ink.text(small, number, cx + 7 * s, cy + 17 * s, Colors.argb(d.quiet() ? 0.45 : 1, part > 0.42 ? Colors.BLACK : Colors.WHITE));
            ink.fade(1);
            if (over) tip(about(d));
        }
    }

    private static List<String> about(Day d) {
        List<String> lines = new ArrayList<>(List.of(String.format("%02d/%02d", d.date().getDayOfMonth(), d.date().getMonthValue())));
        if (d.quiet()) lines.add(t("Você não jogou", "You did not play"));
        if (d.minutes() > 0) lines.add(MonthRecap.hours(d.minutes()) + t(" de jogo", " played"));
        if (d.coins() != 0) lines.add(signed(d.coins()) + t(" moedas", " coins"));
        if (d.runs() > 0) lines.add(d.runs() + (d.runs() == 1 ? " run" : " runs"));
        if (d.drops() > 0) lines.add(Prices.format(d.drops()) + t(" em drops raros", " in rare drops"));
        return lines;
    }

    private float head(String text, String value, float x, float y, float width) {
        Type label = Style.LABEL.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(label, text, x, y + 12 * s, Colors.argb(1, Colors.DIM));
        if (!value.isEmpty()) ink.text(number, value, x + width - number.width(value), y + 12 * s, Colors.argb(1, Colors.WHITE));
        ink.rect(x, y + 24 * s, width, line(), Colors.argb(0.2, Colors.WHITE));
        return y + 50 * s;
    }

    private void money(float x, float y, float width) {
        Day best = now.richest();
        Type row = Style.ROW.at(s);
        y = head(t("Moedas", "Coins"), "", x, y, width);
        if (coins.in() == 0 && coins.out() == 0) {
            ink.text(Style.BODY.at(s), t("Nada anotado neste mês", "Nothing noted this month"), x, y, Colors.argb(1, Colors.DIM));
            return;
        }
        String net = signed(coins.net());
        ink.text(row, net, x, y, Colors.argb(1, color(coins.net())));
        if (best == null) return;
        String text = t("Melhor dia: ", "Best day: ") + best.date().getDayOfMonth() + ", " + signed(best.coins());
        Type body = Style.BODY.at(s);
        text = body.fit(text, width - row.width(net) - 24 * s);
        ink.text(body, text, x + width - body.width(text), y, Colors.argb(1, Colors.DIM));
    }

    private void runs(float x, float y, float width, float bottom) {
        y = head("Dungeons", now.runs() == 0 ? "" : "" + now.runs(), x, y, width);
        if (now.floors().isEmpty()) {
            ink.text(Style.BODY.at(s), t("Nenhuma neste mês", "None this month"), x, y, Colors.argb(1, Colors.DIM));
            return;
        }
        int order = 0;
        for (MonthRecap.Floor f : now.floors().stream().limit(ROWS).toList()) {
            if (y > bottom) return;
            String best = f.best() == 0 ? "" : (f.record() ? t("recorde ", "record ") : t("melhor ", "best ")) + SkyTime.clock(f.best());
            row(f.name() + "  " + f.runs() + "x", best, Colors.WHITE, f.record() ? Colors.READY : Colors.DIM, x, y, width, order++);
            y += 34 * s;
        }
    }

    private void drops(float x, float y, float width, float bottom) {
        y = head(t("Drops raros", "Rare drops"), now.found() == 0 ? "" : Prices.format(now.found()), x, y, width);
        if (now.drops().isEmpty()) {
            ink.text(Style.BODY.at(s), t("Nenhum neste mês", "None this month"), x, y, Colors.argb(1, Colors.DIM));
            return;
        }
        int order = 0;
        for (DropLog.Group d : now.drops().stream().limit(ROWS).toList()) {
            if (y > bottom) return;
            row((d.count() > 1 ? d.count() + "x " : "") + d.name(), d.worth() > 0 ? Prices.format(d.worth()) : "", d.tier().isEmpty() ? Colors.WHITE : Rarity.soft(d.tier()), Colors.DIM, x, y, width, order++);
            y += 34 * s;
        }
    }

    private void row(String text, String value, int color, int dim, float x, float y, float width, int order) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.fade(arrive(order));
        ink.text(name, name.fit(text, width - number.width(value) - 16 * s), x, y, Colors.argb(1, color));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, dim));
        ink.fade(1);
    }
}
