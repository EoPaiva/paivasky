package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.CraftGoal;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Goal;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.Goals;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/** /metas: o que o jogador quer comprar, quanto falta e em quantos dias, pelo que ele tem guardado por dia. */
public final class GoalScreen extends InkScreen {
    private static final float ROW = 74;

    public GoalScreen(Screen parent) { super("PaivaSky", parent); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        Type body = Style.BODY.at(s);
        String add = t("Escolher item", "Pick an item");
        float at = w - margin - body.width(add);
        word("add", add, at, top, false, () -> minecraft.gui.setScreen(new ItemScreen(this, null, ItemStack.EMPTY)));
        float sum = 170 * s;
        field("coins", "", t("Ou uma quantia: 500m", "Or an amount: 500m"), at - sum - 30 * s, top - 23 * s, sum, 14, this::amount);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Metas", "Goals"), margin, base, Colors.WHITE);
        float from = base + (tall ? 58 : 36) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        if (Goals.goals().isEmpty()) {
            furthest = 0;
            for (String l : body.wrap(t("Escolha um item e clique em Meta, ou escreva uma quantia lá em cima. O mod mostra quanto falta e em quantos dias você chega, pelo que tem guardado por dia na última semana.",
                    "Pick an item and click Goal, or write an amount at the top. The mod shows how much is left and in how many days you get there, from what you have kept per day in the last week."), Math.min(w - 2 * margin, 640 * s))) {
                ink.text(body, l, margin, from, Colors.argb(1, Colors.DIM));
                from += 25 * s;
            }
            pill("start", add, margin, from + 6 * s, pillWidth(add), 34 * s, true, () -> minecraft.gui.setScreen(new ItemScreen(this, null, ItemStack.EMPTY)));
            return;
        }
        float left = (wide ? 320 : 226) * s;
        double pace = Goals.pace();
        side(margin, from, left, pace);
        float x = margin + left + (wide ? 84 : 34) * s;
        table(x, from, w - margin - x, bottom, pace);
    }

    private void amount(String written) {
        double coins = Digits.amount(written.strip());
        if (coins > 0) Goals.start(new Goal("", coins));
    }

    private void side(float x, float y, float width, double pace) {
        ink.text(Style.LABEL.at(s), t("Você tem", "You have"), x, y, Colors.argb(1, Colors.DIM));
        ink.text(Style.HERO.at(s), Prices.format(Goals.coins()), x, y + 44 * s, 0xFFFFFFFF);
        y += 84 * s;
        y = fact(t("Na bolsa", "In your purse"), Prices.format(Goals.purse()), x, y, width);
        y = fact(t("No banco", "In the bank"), Goals.knowsBank() ? Prices.format(Goals.bank()) : "?", x, y, width);
        y = fact(t("Guardado por dia", "Kept per day"), pace > 0 ? Prices.format(pace) : "?", x, y, width);
        Type small = Style.DETAIL.at(s);
        String note = !Goals.knowsBank() ? t("O banco entra na conta no próximo depósito ou saque.", "The bank joins the count at your next deposit or withdrawal.")
                : pace > 0 ? "" : t("A previsão aparece depois de um dia de jogo com o extrato ligado.", "The forecast shows up after a day of play with the coin ledger on.");
        y += 8 * s;
        for (String l : small.wrap(note, width)) {
            ink.text(small, l, x, y, Colors.argb(1, 0x9A9A9A));
            y += 20 * s;
        }
    }

    private float fact(String name, String value, float x, float y, float width) {
        Type number = Style.VALUE.at(s);
        ink.text(Style.BODY.at(s), name, x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, 0xFFFFFFFF);
        return y + 29 * s;
    }

    private void table(float x, float y, float width, float bottom, double pace) {
        Type name = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        float head = y - 18 * s;
        float row = ROW * s;
        window(head, bottom);
        float at = head - scroll;
        List<Goal> all = List.copyOf(Goals.goals());
        double coins = Goals.coins();
        for (int i = 0; i < all.size(); i++, at += row) {
            if (at + row < head || at > bottom) continue;
            Goal goal = all.get(i);
            double price = Goals.price(goal);
            double left = Math.max(0, price - coins);
            boolean done = price > 0 && left == 0;
            ink.fade(arrive(i));
            boolean over = spot("goal:" + i, x - 8 * s, at, width + 16 * s, row - 6 * s, () -> {
                Goals.start(goal);
                enter();
            });
            if (over) {
                ink.round(x - 8 * s, at, width + 16 * s, row - 6 * s, 10 * s, Colors.argb(0.05, Colors.WHITE));
                if (i > 0) tip(List.of(t("Clique para pôr no painel", "Click to show it on the panel")));
            }
            boolean item = !goal.id.isEmpty();
            if (item) item(ItemDrawer.of(goal.id), x, at + 10 * s, 24 * s, false);
            float text = x + (item ? 38 * s : 0);
            float line = at + 28 * s;
            String cost = price > 0 ? Prices.format(price) : t("sem preço", "no price");
            float end = x + width;
            // Os botões por cima da linha: quem está embaixo do mouse por último ganha o clique
            float off = body.width(t("Tirar", "Remove"));
            word("remove:" + i, t("Tirar", "Remove"), end - off, line, false, () -> {
                Goals.goals().remove(goal);
                Goals.changed();
            });
            end -= off + 22 * s;
            if (item) {
                float plus = 24 * s;
                pill("more:" + i, "+", end - plus, at + 10 * s, plus, plus, false, () -> more(goal, 1));
                pill("less:" + i, "-", end - 2 * plus - 6 * s, at + 10 * s, plus, plus, false, () -> more(goal, -1));
                end -= 2 * plus + 28 * s;
            }
            ink.text(value, cost, end - value.width(cost), line, 0xFFFFFFFF);
            ink.text(name, name.fit(Goals.name(goal), end - value.width(cost) - 20 * s - text), text, line, Colors.argb(1, done ? Colors.READY : Colors.WHITE));
            String state = price <= 0 ? "" : done ? item ? t("Já dá para comprar", "You can afford it") : t("Você chegou lá", "You got there") : t("Faltam ", "Missing ") + Prices.format(left);
            int days = Goal.days(left, pace);
            String when = price <= 0 || done ? "" : days < 0 ? Goals.when(days) : t("em ", "in ") + Goals.when(days);
            ink.text(body, state, text, at + 50 * s, Colors.argb(1, done ? Colors.READY : Colors.DIM));
            ink.text(body, when, x + width - body.width(when), at + 50 * s, Colors.argb(1, Colors.DIM));
            bar(x, at + 60 * s, width, price > 0 ? (float) Math.min(1, coins / price) : 0, done ? Colors.READY : Colors.WHITE, 0.8);
            ink.fade(1);
        }
        noWindow();
        float content = all.size() * row;
        furthest = Math.max(0, content - (bottom - head));
        rail(x + width + 20 * s, head, bottom, content);
    }

    private static void more(Goal goal, int by) {
        goal.amount = Math.clamp(goal.amount + by, 1, CraftGoal.MOST);
        Goals.changed();
    }
}
