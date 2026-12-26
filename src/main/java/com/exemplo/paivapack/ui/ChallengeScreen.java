package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Challenges;
import com.exemplo.paivapack.core.Challenges.Kind;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.ChallengeWatch;
import com.exemplo.paivapack.world.Purse;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Os desafios de hoje, feitos do histórico do próprio jogador. */
public final class ChallengeScreen extends InkScreen {
    private static final float ROW = 84;
    private static final long FRESH = 1000;
    private List<ChallengeWatch.State> all = List.of();
    private long read;

    public ChallengeScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        if (now - read > FRESH) {
            read = now;
            all = ChallengeWatch.today();
        }
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        long done = all.stream().filter(ChallengeWatch.State::ready).count();
        title(tall ? Style.TITLE : Style.TITLE_SMALL, all.isEmpty() ? t("Desafios do dia", "Daily challenges") : done + t(" de ", " of ") + all.size() + t(" hoje", " today"), margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float width = Math.min(w - 2 * margin, 1000 * s);
        float y = base + (tall ? 40 : 26) * s;
        if (all.isEmpty()) {
            for (String l : body.wrap(t("Os desafios saem do que você costuma fazer. Termine 5 dungeons do mesmo andar com o mod ligado, ou jogue um dia com o extrato ligado, e amanhã eles aparecem aqui.",
                    "Challenges come from what you usually do. Finish 5 dungeons on the same floor with the mod on, or play a day with the coin ledger on, and tomorrow they show up here."), Math.min(width, 640 * s))) {
                ink.text(body, l, margin, y, Colors.argb(1, Colors.DIM));
                y += 25 * s;
            }
            return;
        }
        long row = Challenges.streak(Notes.book(), Purse.today());
        long record = Challenges.record(Notes.book());
        String story = row == 0 ? t("Um pouco acima do que você costuma fazer. Cumprir um por dia já conta como dia seguido.", "A bit above what you usually do. One a day is enough to keep your streak.")
                : row + (row == 1 ? t(" dia seguido", " day in a row") : t(" dias seguidos", " days in a row")) + (record > row ? t(", o seu recorde é ", ", your record is ") + record : "") + ".";
        ink.text(body, body.fit(story, w - 2 * margin), margin, y, Colors.argb(1, Colors.DIM));
        y += (tall ? 26 : 8) * s;
        float tallRow = Math.min(ROW * s, (h - y - 16 * s) / all.size());
        for (int i = 0; i < all.size(); i++, y += tallRow) {
            ink.fade(arrive(i));
            row(all.get(i), margin, y, width, tallRow, arrive(i));
            ink.fade(1);
        }
    }

    private void row(ChallengeWatch.State c, float x, float y, float width, float height, float in) {
        Type name = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        String right = c.ready() ? t("Feito", "Done") : best(c);
        float base = y + height * 0.52F;
        int color = c.ready() ? Colors.READY : Colors.WHITE;
        ink.text(name, name.fit(c.what().text(), width - value.width(right) - 24 * s), x, base, Colors.argb(1, Colors.WHITE));
        ink.text(value, right, x + width - value.width(right), base, Colors.argb(1, c.best() > 0 || c.ready() ? color : Colors.DIM));
        float bar = y + height * 0.78F;
        double part = c.ready() ? 1 : c.best() <= 0 ? 0 : c.what().kind() == Kind.PACE ? c.what().goal() / c.best() : c.best() / c.what().goal();
        ink.rect(x, bar, width, line(), Colors.argb(0.14, Colors.WHITE));
        ink.rect(x, bar - line(), (float) (width * Math.clamp(part, 0, 1) * in), Math.max(2, 2 * s), Colors.argb(1, color));
    }

    private static String best(ChallengeWatch.State c) {
        if (c.best() <= 0) return t("ainda não tentou", "not tried yet");
        return switch (c.what().kind()) {
            case PACE -> t("melhor hoje ", "best today ") + SkyTime.clock((long) c.best());
            case COINS -> Prices.format(c.best()) + t(" de ", " of ") + Prices.format(c.what().goal());
            default -> (int) c.best() + t(" de ", " of ") + (int) c.what().goal();
        };
    }
}
