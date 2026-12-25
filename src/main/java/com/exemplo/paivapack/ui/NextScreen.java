package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.NextStep;
import com.exemplo.paivapack.core.NextStep.Step;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.player.PlayerSource.Extra;
import com.exemplo.paivapack.player.PlayerSource.Lookup;
import com.exemplo.paivapack.player.PlayerSource.State;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** O que mais trava o jogador agora: três passos, o porquê de cada um e um botão para ir atrás. */
public final class NextScreen extends PlainScreen {
    private static final int SHOWN = 3;
    private static final String KEY = "passo.";

    private final Lookup lookup;
    private Tree from;
    private Prices prices;
    private Catalog catalog;
    private List<Step> steps = List.of();

    /** @param name de quem é o perfil */
    public NextScreen(String name) { lookup = PlayerSource.find(name); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (lookup.state() != State.READY) {
            header(PlayerScreen.first(lookup), lookup.state() == State.LOADING ? "" : PlayerScreen.second(lookup));
            return;
        }
        lookup.want(Extra.GARDEN);
        if (from != lookup.member() || prices != Market.prices() || catalog != ItemDrawer.catalog()) {
            from = lookup.member();
            prices = Market.prices();
            catalog = ItemDrawer.catalog();
            steps = NextStep.of(from, prices, catalog);
            if (!lookup.sample) for (Step p : steps) if (!Notes.book().has(KEY + p.key())) Notes.book().set(KEY + p.key(), Math.round(p.level() * 100));
        }
        float y = header(t("Próximo passo", "Next step"), steps.isEmpty() ? t("Seu perfil está fechado nas opções do SkyBlock, ou já está completo.", "Your profile is hidden in the SkyBlock settings, or already complete.")
                : t("O que ficou para trás do resto do seu perfil, começando pelo que mais pesa.", "What fell behind the rest of your profile, starting with what weighs most."));
        float step = Math.min(168 * s, (bottom - y - (tall ? 70 : 0) * s) / SHOWN);
        float width = Math.min(w - 2 * margin, 1180 * s);
        for (int i = 0; i < Math.min(SHOWN, steps.size()); i++) one(i, steps.get(i), margin, y + i * step, width);
        if (!tall || steps.size() <= SHOWN) return;
        y += SHOWN * step + 8 * s;
        StringBuilder rest = new StringBuilder(t("Depois: ", "After that: "));
        for (int i = SHOWN; i < Math.min(SHOWN + 4, steps.size()); i++) rest.append(i > SHOWN ? ", " : "").append(steps.get(i).name());
        words(rest.toString(), margin, y, width);
    }

    private void one(int i, Step p, float x, float y, float width) {
        Type name = Style.LABEL.at(s);
        Type todo = Style.ROW.at(s);
        float push = p.command().isEmpty() ? 0 : pillWidth(go(p));
        ink.fade(arrive(i * 3));
        ink.rect(x, y, width, line(), Colors.argb(0.2, Colors.WHITE));
        String level = SkyTime.number(p.level());
        float end = ink.text(name, p.name() + "  " + level, x, y + 26 * s, Colors.argb(1, Colors.DIM));
        double gain = p.level() - Notes.book().get(KEY + p.key()) / 100.0;
        if (!lookup.sample && gain >= 0.01) ink.text(name, "  +" + SkyTime.number(gain) + t(" desde a primeira vez aqui", " since your first visit"), end, y + 26 * s, Colors.argb(1, Colors.READY));
        ink.text(todo, todo.fit(p.todo(), width - push - 24 * s), x, y + 56 * s, 0xFFFFFFFF);
        String cost = p.cost() > 0 ? t("Custa cerca de ", "Costs about ") + Prices.format(p.cost()) + ". " : "";
        Type body = Style.BODY.at(s);
        ink.text(body, body.fit(cost + p.why(), width - push - 24 * s), x, y + 82 * s, Colors.argb(1, Colors.DIM));
        bar(x, y + 100 * s, width - push - (push > 0 ? 24 * s : 0), (float) p.part(), Colors.WHITE, 0.9);
        ink.fade(1);
        if (push > 0) pill("go:" + p.key(), go(p), x + width - push, y + 38 * s, push, 32 * s, i == 0, () -> {
            minecraft.gui.setScreen(null);
            KeyCommands.send(p.command());
        });
    }

    private static String go(Step p) { return "/" + (p.command().length() > 26 ? p.command().substring(0, 24).strip() + "..." : p.command()); }

    /** O que a tela mostra agora. */
    public List<Step> steps() { return steps; }
}
