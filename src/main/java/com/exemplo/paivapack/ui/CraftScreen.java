package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.CraftGoal;
import com.exemplo.paivapack.core.CraftPlan;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.inventory.Crafting;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.Stash;
import com.exemplo.paivapack.paint.Colors;

import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/** O caminho até fabricar um item: o que já tem, onde está, o que falta e quanto custa. */
public final class CraftScreen extends InkScreen {
    private static final long EVERY = 500;
    private static final float ROW = 38;
    private final Map<CraftGoal, Double> done = new HashMap<>();
    private CraftPlan plan;
    private Map<String, Long> carried = Map.of();
    private double cost;
    private long counted;
    private float shown;

    public CraftScreen(Screen parent) { super("PaivaSky", parent); }

    private static CraftGoal goal() { return Crafting.goals().isEmpty() ? null : Crafting.goals().getFirst(); }

    private void count() {
        long now = System.currentTimeMillis();
        if (now - counted < EVERY) return;
        counted = now;
        Map<String, Long> have = Stash.all();
        carried = Stash.carried();
        done.clear();
        List<CraftPlan> plans = Crafting.share(have).plans(); // o que o primeiro usa não conta para o segundo
        for (int i = 0; i < plans.size(); i++) {
            CraftGoal g = Crafting.goals().get(i);
            CraftPlan p = plans.get(i);
            done.put(g, Crafting.progress(g, p));
            if (g != goal()) continue;
            plan = p;
            cost = p.cost(Crafting::price);
        }
    }

    private void change(Runnable what) {
        what.run();
        Crafting.changed();
        counted = 0;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        count();
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        Type body = Style.BODY.at(s);
        String add = t("Escolher item", "Pick an item");
        word("add", add, w - margin - body.width(add), top, false, () -> minecraft.gui.setScreen(new ItemScreen(this, null, ItemStack.EMPTY)));
        float base = top + (tall ? 88 : 46) * s;
        CraftGoal goal = goal();
        if (goal == null) {
            title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Montar um item", "Craft planner"), margin, base, Colors.WHITE);
            float line = base + 56 * s;
            for (String l : body.wrap(t("Escolha um item e clique em Montar. O mod abre a receita inteira, desconta o que você já tem no inventário, nos sacks e nas mochilas, e mostra o que falta e quanto custa.",
                    "Pick an item and click Plan it. The mod opens the whole recipe, discounts what you already have in your inventory, sacks and backpacks, and shows what is missing and what it costs."), Math.min(w - 2 * margin, 640 * s))) {
                ink.text(body, l, margin, line, Colors.argb(1, Colors.DIM));
                line += 25 * s;
            }
            pill("start", add, margin, line + 6 * s, pillWidth(add), 34 * s, true, () -> minecraft.gui.setScreen(new ItemScreen(this, null, ItemStack.EMPTY)));
            return;
        }
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        title(big, big.at(s).fit(ItemDrawer.name(goal.id), w - 2 * margin), margin, base, Colors.WHITE);
        float from = base + (tall ? 58 : 36) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float left = (wide ? 320 : 226) * s;
        side(goal, margin, from, left, bottom);
        float x = margin + left + (wide ? 84 : 34) * s;
        table(goal, x, from, w - margin - x, bottom);
    }

    private void side(CraftGoal goal, float x, float y, float width, float bottom) {
        Type label = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        boolean waiting = plan == null || plan.waiting();
        double part = done.getOrDefault(goal, 0D);
        shown = Ease.follow(shown, (float) part, seconds, 7);
        ink.text(label, t("Já tem", "You have"), x, y, Colors.argb(1, Colors.DIM));
        ink.text(Style.HERO.at(s), waiting ? "..." : Crafting.percent(part), x, y + 44 * s, Colors.argb(1, !waiting && plan.ready() ? Colors.READY : Colors.WHITE));
        bar(x, y + 60 * s, width, shown, !waiting && plan.ready() ? Colors.READY : Colors.WHITE, 1);
        y += 92 * s;
        ink.text(label, waiting ? t("Falta", "Missing") : plan.cut() ? t("Falta (conta parcial)", "Missing (partial count)") : Crafting.left(plan), x, y, Colors.argb(1, Colors.DIM));
        ink.text(Style.MARK.at(s), waiting ? "..." : plan.ready() ? t("Nada", "Nothing") : plan.cut() && plan.missing().isEmpty() ? t("Receita grande demais", "Recipe too big") : cost > 0 ? Prices.format(cost) : t("Sem preço", "No price"), x, y + 32 * s, 0xFFFFFFFF);
        y += 66 * s;
        ink.text(body, t("Quantidade", "Amount"), x, y + 18 * s, Colors.argb(1, Colors.DIM));
        float size = 28 * s;
        String n = "" + goal.amount;
        pill("less", "-", x + width - 3.2F * size, y, size, size, false, () -> change(() -> goal.amount = Math.max(1, goal.amount - 1)));
        ink.text(Style.VALUE.at(s), n, x + width - 1.6F * size - Style.VALUE.at(s).width(n) / 2, y + 19 * s, 0xFFFFFFFF);
        pill("more", "+", x + width - size, y, size, size, false, () -> change(() -> goal.amount = Math.min(CraftGoal.MOST, goal.amount + 1)));
        y += 52 * s;
        float at = word("recipe", t("Abrir a receita", "Open recipe"), x, y, false, () -> KeyCommands.send("recipe " + goal.id));
        word("remove", t("Tirar", "Remove"), at + 22 * s, y, false, () -> {
            change(() -> Crafting.goals().remove(goal));
            plan = null;
            enter();
        });
        y += 44 * s;
        if (Crafting.goals().size() < 2) return;
        ink.text(label, t("Também montando", "Also planning"), x, y, Colors.argb(1, Colors.DIM));
        y += 28 * s;
        for (CraftGoal other : List.copyOf(Crafting.goals())) {
            if (other == goal) continue;
            if (y > bottom) break;
            String percent = Crafting.percent(done.getOrDefault(other, 0D));
            word("goal:" + other.id, body.fit(ItemDrawer.name(other.id), width - body.width(percent) - 14 * s), x, y, false, () -> {
                Crafting.start(other.id);
                counted = 0;
                shown = 0;
                enter();
            });
            ink.text(body, percent, x + width - body.width(percent), y, Colors.argb(1, Colors.DIM));
            y += 29 * s;
        }
    }

    private void table(CraftGoal goal, float x, float y, float width, float bottom) {
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        if (plan == null || plan.waiting()) {
            furthest = 0;
            ink.text(Style.ROW.at(s), Crafting.impossible(goal.id) ? t("Esse item não se fabrica na bancada.", "This item has no crafting recipe.") : t("Buscando a receita...", "Getting the recipe..."),
                    x, y + 6 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        float head = y - 14 * s;
        window(head, bottom);
        float row = ROW * s;
        float action = 108 * s;
        float money = 92 * s;
        float amount = 128 * s;
        float at = y - scroll - 14 * s;
        int order = 0;
        Prices prices = Market.prices();
        for (CraftPlan.Step step : plan.steps()) {
            float in = arrive(order);
            int index = order++;
            if (at + row > head && at < bottom) {
                ink.fade(in);
                boolean ready = step.missing() <= 0;
                float indent = step.depth() * 24 * s;
                boolean over = step.crafted() ? spot("part:" + index, x - 8 * s, at, width - action, row, () -> change(() -> goal.turn(step.id()))) : over(x - 8 * s, at, width - action, row);
                if (over) ink.round(x - 8 * s, at, width + 16 * s, row, 10 * s, Colors.argb(0.05, Colors.WHITE));
                item(ItemDrawer.of(step.id()), x + indent, at + 8 * s, 22 * s, false);
                float text = x + indent + 34 * s;
                float line = at + 24 * s;
                float right = x + width - action - money - amount;
                ink.text(name, name.fit(ItemDrawer.name(step.id()), right - text - 10 * s), text, line, Colors.argb(ready ? 0.5 : 1, Colors.WHITE));
                String have = SkyTime.number(step.have()) + "/" + SkyTime.number(step.need());
                ink.text(value, have, right + amount - 12 * s - value.width(have), line, Colors.argb(1, ready ? Colors.READY : Colors.WHITE));
                double each = Crafting.price(step.id()) * step.missing();
                String price = ready ? "" : step.open() ? t("fabricar", "craft") : each > 0 ? Prices.format(each) : "";
                ink.text(name, price, right + amount + money - 12 * s - name.width(price), line, Colors.argb(1, Colors.DIM));
                action(step, index, x + width - action, at + 5 * s, action, prices);
                if (over) tip(where(step));
                ink.fade(1);
            }
            at += row;
        }
        noWindow();
        float content = plan.steps().size() * row;
        furthest = Math.max(0, content - (bottom - head));
        rail(x + width + 20 * s, head, bottom, content);
    }

    private void action(CraftPlan.Step step, int index, float x, float y, float width, Prices prices) {
        long lacking = step.need() - carried.getOrDefault(step.id(), 0L);
        long sacks = Stash.inSacks(step.id());
        String text;
        String command;
        if (lacking > 0 && sacks > 0) {
            text = t("Pegar do sack", "From sack");
            command = "gfs " + step.id() + " " + Math.min(lacking, sacks);
        } else if (step.missing() <= 0) return;
        else if (step.open()) {
            text = t("Receita", "Recipe");
            command = "recipe " + step.id();
        } else if (prices != null && prices.buy(step.id()) > 0) {
            text = prices.bazaar(step.id()) ? t("Bazar", "Bazaar") : t("Leilão", "Auction");
            command = Improve.market(prices, step.id(), ItemDrawer.name(step.id()));
        } else return;
        pill("do:" + index, text, x, y, width, 28 * s, false, () -> KeyCommands.send(command));
    }

    private static List<String> where(CraftPlan.Step step) {
        List<String> lines = new ArrayList<>(List.of(ItemDrawer.name(step.id())));
        Stash.places(step.id()).forEach((place, n) -> lines.add(place + ": " + SkyTime.number(n)));
        if (lines.size() == 1) lines.add(t("Você ainda não tem nenhum", "You have none yet"));
        if (step.crafted()) lines.add(step.open() ? t("Clique para comprar pronto", "Click to buy it ready-made") : t("Clique para fabricar em vez de comprar", "Click to craft it instead of buying"));
        return lines;
    }
}
