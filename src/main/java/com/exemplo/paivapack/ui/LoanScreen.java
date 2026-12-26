package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Loans;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.LoanWatch;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Quem está com o que é seu, o que você deve, e há quanto tempo. */
public final class LoanScreen extends InkScreen {
    private static final float ROW = 52;
    private boolean wrong;

    public LoanScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        List<Loans.Loan> all = List.copyOf(LoanWatch.loans().all());
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Empréstimos", "Loans"), margin, base, Colors.WHITE);
        float fieldW = Math.min(360 * s, w * 0.42F);
        float fieldX = w - margin - fieldW;
        field("add", "", t("Quem e o quê: Bia Hyperion", "Who and what: Bia Hyperion"), fieldX, base - 30 * s, fieldW, 40, this::add);
        if (wrong) ink.text(Style.LABEL.at(s), t("Escreva assim: Bia Hyperion, ou devo Bia 5m", "Write it like this: Bia Hyperion, or owe Bia 5m"), fieldX, base + 22 * s, Colors.argb(1, Colors.DANGER));
        float from = base + (tall ? 52 : 34) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float width = w - 2 * margin;
        if (all.isEmpty()) {
            Type body = Style.BODY.at(s);
            float line = from + 22 * s;
            for (String l : body.wrap(t("Nada emprestado. Depois de uma troca em que só um lado deu alguma coisa, o chat pergunta se foi empréstimo. Quando o item ou as moedas voltam em outra troca, ele sai daqui sozinho.",
                    "Nothing on loan. After a trade where only one side gave something, the chat asks whether it was a loan. When the item or the coins come back in another trade, it leaves this list by itself."), Math.min(width, 640 * s))) {
                ink.text(body, l, margin, line, Colors.argb(1, Colors.DIM));
                line += 25 * s;
            }
            furthest = 0;
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        int order = 0;
        for (boolean mine : new boolean[] {true, false}) {
            if (all.stream().noneMatch(l -> l.mine == mine)) continue;
            ink.text(Style.LABEL.at(s), mine ? t("Você emprestou", "You lent") : t("Você deve", "You owe"), margin, y + 14 * s, Colors.argb(1, Colors.DIM));
            y += 26 * s;
            for (Loans.Loan l : all) {
                if (l.mine != mine) continue;
                if (y < bottom && y + ROW * s > from) {
                    ink.fade(arrive(order));
                    row(l, all.indexOf(l), margin, y, width);
                    ink.fade(1);
                }
                order++;
                y += ROW * s;
            }
            y += 28 * s;
        }
        noWindow();
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 20 * s, from, bottom, content);
    }

    private void add(String text) {
        wrong = !text.isBlank() && !LoanWatch.loans().write(text, System.currentTimeMillis());
        if (!wrong) LoanWatch.save();
    }

    private void row(Loans.Loan l, int n, float x, float y, float width) {
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        float base = y + 32 * s;
        String done = l.mine ? t("Devolvido", "Returned") : t("Devolvi", "I returned it");
        float at = x + width - pillWidth(done);
        pill("done:" + n, done, at, y + 13 * s, pillWidth(done), 28 * s, false, () -> {
            LoanWatch.loans().all().remove(l);
            LoanWatch.save();
        });
        String since = Loans.ago(System.currentTimeMillis() - l.at);
        at -= body.width(since) + 26 * s;
        ink.text(body, since, at, base, Colors.argb(1, Colors.DIM));
        float who = Math.min(260 * s, width * 0.28F);
        ink.text(name, name.fit(l.who, who - 16 * s), x, base, 0xFFFFFFFF);
        ink.text(name, name.fit(l.what(), at - x - who - 20 * s), x + who, base, Colors.argb(0.86, Colors.WHITE));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
    }
}
