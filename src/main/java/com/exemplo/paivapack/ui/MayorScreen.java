package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Election;
import com.exemplo.paivapack.core.Election.Perk;
import com.exemplo.paivapack.core.Election.Person;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Mayor;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O que o prefeito dá agora, quando ele sai e quem está ganhando a próxima eleição. */
public final class MayorScreen extends InkScreen {
    /** O candidato aberto; no começo, o primeiro. */
    private String chosen;

    public MayorScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        long now = System.currentTimeMillis();
        Election e = Mayor.now(Election.voting(now));
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, e == null ? t("Prefeito", "Mayor") : e.mayor().name(), margin, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        float y = base + (tall ? 40 : 26) * s;
        ink.text(body, e == null ? t("Perguntando ao Hypixel quem é o prefeito.", "Asking Hypixel who the mayor is.")
                : t("Prefeito por mais ", "Mayor for another ") + SkyTime.clock(Election.changeIn(now)), margin, y, Colors.argb(1, Colors.DIM));
        if (e == null) {
            furthest = 0;
            return;
        }
        float from = y + (tall ? 34 : 18) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        float width = w - 2 * margin;
        float gap = (wide ? 110 : 56) * s;
        float half = (width - gap) / 2;
        window(from, bottom);
        float first = perks(e.mayor().perks(), margin, from - scroll, half, 0);
        if (e.minister() != null) {
            ink.text(Style.LABEL.at(s), t("Ministro: ", "Minister: ") + e.minister().name(), margin, first + 20 * s, Colors.argb(1, Colors.DIM));
            first = perks(e.minister().perks(), margin, first + 30 * s, half, e.mayor().perks().size());
        }
        float second = votes(e, margin + half + gap, from - scroll, half, now);
        noWindow();
        float content = Math.max(first, second) + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 20 * s, from, bottom, content);
    }

    private float perks(List<Perk> perks, float x, float y, float width, int order) {
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        for (Perk p : perks) {
            ink.fade(arrive(order++));
            ink.text(name, name.fit(p.name(), width), x, y + 22 * s, 0xFFFFFFFF);
            y += 46 * s;
            for (String l : body.wrap(p.text(), width)) {
                ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
                y += 23 * s;
            }
            y += 4 * s;
            ink.fade(1);
        }
        return y;
    }

    private float votes(Election e, float x, float y, float width, long now) {
        Type label = Style.LABEL.at(s);
        Type name = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        Type detail = Style.DETAIL.at(s);
        if (e.running().isEmpty()) {
            ink.text(name, Election.voting(now) ? t("A votação já abriu", "Voting is open") : t("Próxima votação", "Next election"), x, y + 22 * s, 0xFFFFFFFF);
            ink.text(Style.BODY.at(s), Election.voting(now) ? t("Os votos ainda não chegaram.", "The votes have not arrived yet.") : t("Abre em ", "Opens in ") + SkyTime.clock(Election.opensIn(now)),
                    x, y + 46 * s, Colors.argb(1, Colors.DIM));
            return y + 60 * s;
        }
        ink.text(label, t("Votos para o próximo", "Votes for the next one"), x, y + 14 * s, Colors.argb(1, Colors.DIM));
        y += 28 * s;
        String open = chosen == null ? e.running().getFirst().name() : chosen;
        int order = 0;
        for (Person p : e.running()) {
            boolean on = p.name().equals(open);
            List<String> about = new ArrayList<>();
            if (on) for (Perk perk : p.perks()) about.addAll(detail.wrap(perk.name() + ": " + perk.text(), width));
            else about.add(detail.fit(p.perks().stream().map(Perk::name).collect(Collectors.joining(", ")), width));
            float height = (44 + about.size() * 20) * s;
            boolean over = spot("vote:" + p.name(), x, y, width, height, () -> chosen = p.name());
            ink.fade(arrive(order));
            String part = Math.round(e.share(p) * 100) + "%";
            ink.text(name, name.fit(p.name(), width - value.width(part) - 20 * s), x, y + 20 * s, Colors.argb(on || over ? 1 : 0.86, Colors.WHITE));
            ink.text(value, part, x + width - value.width(part), y + 20 * s, Colors.argb(1, order == 0 ? Colors.READY : Colors.WHITE));
            bar(x, y + 30 * s, width, (float) e.share(p), order == 0 ? Colors.READY : Colors.WHITE, order == 0 ? 0.9 : 0.6);
            float line = y + 50 * s;
            for (String l : about) {
                ink.text(detail, l, x, line, Colors.argb(1, Colors.DIM));
                line += 20 * s;
            }
            ink.fade(1);
            y += height + 10 * s;
            order++;
        }
        return y;
    }
}
