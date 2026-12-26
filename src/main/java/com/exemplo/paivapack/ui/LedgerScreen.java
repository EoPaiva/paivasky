package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Ledger;
import com.exemplo.paivapack.core.Ledger.Flow;
import com.exemplo.paivapack.core.Ledger.Kind;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Purse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** De onde vieram e para onde foram as moedas: hoje, em uma semana ou em um mês. */
public final class LedgerScreen extends InkScreen {
    private static final int[] SPANS = {1, 7, Ledger.DAYS};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM");
    private int span = 1;

    public LedgerScreen() { super("PaivaSky", null); }

    private static String name(Kind kind) {
        return switch (kind) {
            case PLAY -> t("Jogando", "Playing");
            case BAZAAR -> t("Bazar", "Bazaar");
            case AUCTION -> t("Leilão", "Auctions");
            case TRADE -> t("Trocas", "Trades");
            case SHOP -> t("Lojas", "Shops");
            case DEATH -> t("Mortes", "Deaths");
            case BANK -> t("Banco, fora da soma", "Bank, not in the total");
        };
    }

    private static String signed(long coins) { return coins == 0 ? "0" : (coins > 0 ? "+" : "-") + Prices.format(Math.abs(coins)); }

    private static int color(long coins) { return coins > 0 ? Colors.READY : coins < 0 ? Colors.DANGER : Colors.WHITE; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float at = w - margin;
        String[] names = {t("Hoje", "Today"), t("7 dias", "7 days"), t("30 dias", "30 days")};
        for (int i = SPANS.length - 1; i >= 0; i--) {
            int days = SPANS[i];
            at -= pillWidth(names[i]);
            pill("span:" + days, names[i], at, top - 20 * s, pillWidth(names[i]), 28 * s, span == days, () -> {
                span = days;
                enter();
            });
            at -= 10 * s;
        }
        if (PaivaPack.config().fortuneLog) {
            String name = t("Patrimônio", "Worth");
            at -= pillWidth(name) + 14 * s;
            pill("fortune", name, at, top - 20 * s, pillWidth(name), 28 * s, false, () -> minecraft.gui.setScreen(new FortuneScreen()));
        }
        long today = Purse.today();
        Map<Kind, Flow> all = Ledger.sum(Notes.book(), today - span + 1, today);
        Flow total = Ledger.total(all);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, all.isEmpty() ? t("Extrato", "Coin ledger") : signed(total.net()), margin, base, all.isEmpty() ? Colors.WHITE : color(total.net()));
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        if (all.isEmpty()) {
            for (String l : body.wrap(t("Nada mudou na sua bolsa ainda. Jogue com o mod ligado e ele anota de onde veio cada moeda e para onde ela foi.",
                    "Nothing changed in your purse yet. Play with the mod on and it notes where each coin came from and went."), Math.min(w - 2 * margin, 600 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            return;
        }
        ink.text(body, t("Entrou ", "In ") + Prices.format(total.in()) + t(", saiu ", ", out ") + Prices.format(total.out()), margin, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 34 : 18) * s;
        float width = w - 2 * margin;
        float left = span == 1 ? width : width * 0.52F;
        table(all, margin, y, left);
        if (span > 1) days(today, margin + left + (wide ? 90 : 40) * s, y, width - left - (wide ? 90 : 40) * s, h - (tall ? 90 : 34) * s);
    }

    private void table(Map<Kind, Flow> all, float x, float y, float width) {
        Type name = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        long most = all.values().stream().mapToLong(f -> Math.max(f.in(), f.out())).max().orElse(1);
        List<Map.Entry<Kind, Flow>> rows = all.entrySet().stream().sorted((a, b) -> {
            boolean bank = a.getKey() == Kind.BANK;
            return bank != (b.getKey() == Kind.BANK) ? bank ? 1 : -1 : Long.compare(Math.abs(b.getValue().net()), Math.abs(a.getValue().net()));
        }).toList();
        float row = Math.min(58 * s, (h - y - 24 * s) / Kind.values().length);
        int order = 0;
        for (Map.Entry<Kind, Flow> e : rows) {
            Flow f = e.getValue();
            boolean bank = e.getKey() == Kind.BANK;
            ink.fade(arrive(order++));
            float base = y + row * 0.45F;
            String net = signed(f.net());
            ink.text(name, name.fit(name(e.getKey()), width - value.width(net) - 20 * s), x, base, Colors.argb(1, bank ? Colors.DIM : Colors.WHITE));
            ink.text(value, net, x + width - value.width(net), base, Colors.argb(1, bank ? Colors.DIM : color(f.net())));
            // Duas linhas finas: o que entrou em cima, o que saiu embaixo
            float thick = Math.max(2, 2 * s);
            ink.rect(x, y + row * 0.68F, width * f.in() / most, thick, Colors.argb(bank ? 0.4 : 0.9, Colors.READY));
            ink.rect(x, y + row * 0.68F + thick * 2, width * f.out() / most, thick, Colors.argb(bank ? 0.4 : 0.9, Colors.DANGER));
            if (over(x, y, width, row)) tip(List.of(name(e.getKey()), t("Entrou ", "In ") + Prices.format(f.in()), t("Saiu ", "Out ") + Prices.format(f.out())));
            ink.fade(1);
            y += row;
        }
    }

    /** O saldo de cada dia: para cima ganhou, para baixo gastou. */
    private void days(long today, float x, float y, float width, float bottom) {
        Flow[] each = new Flow[span];
        long up = 1;
        long down = 0;
        for (int i = 0; i < span; i++) {
            long day = today - span + 1 + i;
            each[i] = Ledger.total(Ledger.sum(Notes.book(), day, day));
            up = Math.max(up, each[i].net());
            down = Math.max(down, -each[i].net());
        }
        Type small = Style.LABEL.at(s);
        ink.text(small, t("Saldo de cada dia", "Balance of each day"), x, y + 14 * s, Colors.argb(1, Colors.DIM));
        float from = y + 34 * s;
        float to = Math.min(bottom, from + 340 * s) - 26 * s;
        float zero = from + (to - from) * up / (up + down);
        float step = width / span;
        float thick = Math.min(26 * s, step - Math.max(2, 3 * s));
        for (int i = 0; i < span; i++) {
            long net = each[i].net();
            float size = (to - from) * Math.abs(net) / (up + down) * arrive(i / 2);
            boolean over = over(x + i * step, from, step, to - from);
            float at = x + i * step + (step - thick) / 2;
            if (net != 0) ink.rect(at, net > 0 ? zero - size : zero, thick, Math.max(line(), size), Colors.argb(over ? 1 : 0.8, color(net)));
            String date = LocalDate.ofEpochDay(today - span + 1 + i).format(DATE);
            if (over) tip(List.of(date + "  " + signed(net), t("Entrou ", "In ") + Prices.format(each[i].in()), t("Saiu ", "Out ") + Prices.format(each[i].out())));
            if (i == 0 || i == span - 1) ink.text(small, date, i == 0 ? x : x + width - small.width(date), to + 22 * s, Colors.argb(1, Colors.DIM));
        }
        ink.rect(x, zero, width, line(), Colors.argb(0.35, Colors.WHITE));
    }
}
