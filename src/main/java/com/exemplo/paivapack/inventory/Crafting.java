package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.CraftGoal;
import com.exemplo.paivapack.core.CraftPlan;
import com.exemplo.paivapack.core.CraftShare;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Os itens que o jogador está juntando para fabricar. O primeiro da lista fica no painel. */
public final class Crafting {
    private static final int LISTED = 5;
    private static final long EVERY = 1000;
    private static final Map<String, Cofl.Recipe> recipes = new HashMap<>();
    private static List<Row> rows = List.of();
    private static long counted;
    private static CraftGoal told;
    private static CraftShare share = CraftShare.NONE;
    private static long sharedAt;

    private Crafting() { }

    public static void register() {
        Hud.add(new Panel("montar", "Montando", "Crafting", Stack.Side.RIGHT, () -> PaivaPack.config().craftGoals, Crafting::rows, () -> List.of(
                Row.big("Terminator", "72%", Colors.WHITE), Row.of("Tessellated Ender Pearl", "4/12"), Row.of("Judgement Core", "0/1"),
                Row.of(t("Falta", "Missing"), "186M"))));
    }

    public static List<CraftGoal> goals() { return PaivaPack.config().crafts; }

    /** O item passa a ser o do painel. */
    public static CraftGoal start(String id) {
        CraftGoal goal = goals().stream().filter(g -> g.id.equals(id)).findFirst().orElseGet(() -> new CraftGoal(id));
        goals().remove(goal);
        goals().addFirst(goal);
        changed();
        return goal;
    }

    public static void changed() {
        PaivaPack.config().save();
        counted = 0;
        sharedAt = 0;
        told = null;
    }

    public static boolean crafted(String id) {
        Catalog all = ItemDrawer.catalog();
        Catalog.Entry e = all == null ? null : all.get(id);
        return e != null && e.crafted();
    }

    /** Uma receita não muda durante o jogo: depois de chegar, não é pedida de novo. */
    private static Cofl.Recipe recipe(String id) {
        Cofl.Recipe known = recipes.get(id);
        if (known != null || !Cofl.known(id)) return known;
        Cofl.Recipe fresh = CoflPrices.ask(Cofl.recipe(id), Cofl::readRecipe).value();
        if (fresh != null) recipes.put(id, fresh);
        return fresh;
    }

    /** Verdadeiro se o site já respondeu que esse item não tem receita. */
    public static boolean impossible(String id) {
        return !recipes.containsKey(id) && CoflPrices.ask(Cofl.recipe(id), Cofl::readRecipe).state() == CoflPrices.State.NOTHING;
    }

    /** O que se vende no Bazar é mais fácil comprar; o resto se fabrica. O jogador pode trocar. */
    private static boolean open(CraftGoal goal, String part) {
        Prices prices = Market.prices();
        return (prices == null || !prices.bazaar(part)) != goal.turned.contains(part);
    }

    public static CraftPlan plan(CraftGoal goal, Map<String, Long> have) {
        return CraftPlan.of(goal.id, goal.amount, Crafting::recipe, have, Crafting::crafted, part -> open(goal, part));
    }

    /** O que o jogador tem, dividido entre tudo o que ele está montando. */
    public static CraftShare share() {
        if (goals().isEmpty()) return CraftShare.NONE;
        long now = System.currentTimeMillis();
        if (now - sharedAt < EVERY) return share;
        sharedAt = now;
        CraftShare fresh = share(Stash.all());
        if (!fresh.same(share)) share = fresh;
        return share;
    }

    public static CraftShare share(Map<String, Long> have) {
        return CraftShare.of(have, goals().stream().<java.util.function.Function<Map<String, Long>, CraftPlan>>map(g -> left -> plan(g, left)).toList());
    }

    /** O que a descrição de um item diz: quanto dele já tem destino e quanto dá para vender. */
    static void kept(List<Row> rows, String id) {
        if (!PaivaPack.config().craftGoals || !PaivaPack.config().craftKeep) return;
        CraftShare s = share();
        List<Integer> users = s.users(id);
        if (users.isEmpty() || users.getLast() >= goals().size()) return;
        long free = Math.max(0, s.free(id));
        String who = users.size() == 1 ? ItemDrawer.name(goals().get(users.getFirst()).id) : users.size() + t(" itens", " items");
        rows.add(Row.of(t("Separado para montar", "Kept for crafting"), SkyTime.number(s.kept(id)) + " (" + who + ")", Colors.WHITE));
        rows.add(Row.of(t("Livre para vender", "Free to sell"), free == 0 ? t("nada", "none") : (s.partial() ? t("até ", "up to ") : "") + SkyTime.number(free) + t(" de ", " of ") + SkyTime.number(s.have().get(id)),
                free == 0 ? Colors.DANGER : Colors.READY));
    }

    public static double price(String id) {
        Prices prices = Market.prices();
        return prices == null ? 0 : prices.buy(id);
    }

    public static double progress(CraftGoal goal, CraftPlan now) { return CraftPlan.progress(now, plan(goal, Map.of()), Crafting::price); }

    /** O nome da conta do que falta, que diz quando algum preço ficou de fora. */
    public static String left(CraftPlan plan) {
        int unknown = plan.unpriced(Crafting::price);
        return t("Falta", "Missing") + (unknown > 0 && !plan.waiting() ? t(" (" + unknown + " sem preço)", " (" + unknown + " unpriced)") : "");
    }

    /** Um item inteiro que ainda falta só vira 100% quando está mesmo pronto. */
    public static String percent(double part) { return (int) (part * 100) + "%"; }

    private static List<Row> rows() {
        if (goals().isEmpty()) return List.of();
        long now = System.currentTimeMillis();
        if (now - counted < EVERY) return rows;
        counted = now;
        CraftGoal goal = goals().getFirst();
        CraftPlan plan = plan(goal, Stash.all());
        String name = ItemDrawer.name(goal.id) + (goal.amount > 1 ? "  " + goal.amount + "x" : "");
        List<Row> fresh = new ArrayList<>();
        if (plan.waiting()) fresh.add(Row.text(name));
        else {
            fresh.add(Row.big(name, percent(progress(goal, plan)), plan.ready() ? Colors.READY : Colors.WHITE));
            plan.missing().entrySet().stream().sorted(Comparator.comparingDouble(e -> -price(e.getKey()) * e.getValue())).limit(LISTED)
                    .forEach(e -> fresh.add(Row.of(ItemDrawer.name(e.getKey()), SkyTime.number(e.getValue()))));
            double cost = plan.cost(Crafting::price);
            if (cost > 0) fresh.add(Row.of(left(plan), Prices.format(cost)));
            if (plan.cut()) fresh.add(Row.text(t("Receita grande demais: conta parcial", "Recipe too big: partial count")));
            if (plan.ready()) fresh.add(Row.text(t("Tudo pronto para fabricar", "Ready to craft"), Colors.READY));
            if (plan.ready() && told != goal) Alerts.show(name + t(": tudo pronto para fabricar", ": ready to craft"), Colors.READY);
            told = plan.ready() ? goal : null;
        }
        rows = fresh;
        return rows;
    }
}
