package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Goal;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.core.SteadyPurse;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** O que o jogador está juntando moedas para comprar. A primeira meta fica no painel. */
public final class Goals {
    private static final String PURSE = "metas.bolsa";
    private static final String BANK = "metas.banco";
    private static final long EVERY = 1000;
    /** As que já não alcançavam quando foram olhadas: só delas vale avisar. */
    private static final Set<Goal> behind = new HashSet<>();
    private static List<Row> rows = List.of();
    private static long counted;
    /** O banco muda antes da bolsa: por este tempo as moedas podem estar contadas nos dois. */
    private static final long MOVED = SteadyPurse.SURE + 1000;
    private static long banked;

    private Goals() { }

    public static void register() {
        Hud.add(new Panel("metas", "Meta de moedas", "Coin goal", Stack.Side.RIGHT, () -> PaivaPack.config().coinGoals, Goals::rows, () -> List.of(
                Row.big("Hyperion", "64%", Colors.WHITE), Row.of(t("Falta", "Left"), "324M"), Row.of(t("No seu ritmo", "At your pace"), when(9)))));
        SkyBlock.onRead(() -> {
            if (!PaivaPack.config().coinGoals) return;
            double purse = Purse.coins();
            if (purse >= 0) Notes.book().set(PURSE, Math.round(purse));
            if (purse < 0 || System.currentTimeMillis() - banked < MOVED) return;
            for (Goal g : List.copyOf(goals())) {
                double price = price(g);
                if (price <= 0) continue;
                if (coins() < price) behind.add(g);
                else if (behind.remove(g)) {
                    com.exemplo.paivapack.world.Highlights.goal(name(g), price, g.since);
                    Alerts.show(t("Já dá: ", "You can afford: ") + name(g), Colors.READY);
                }
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().coinGoals || !SkyBlock.active()) return;
            double bank = Goal.bank(Texts.plain(message));
            if (bank < 0) return;
            Notes.book().set(BANK, Math.round(bank));
            banked = System.currentTimeMillis();
        });
    }

    public static List<Goal> goals() { return PaivaPack.config().goals; }

    /** O item passa a ser o do painel. */
    public static void start(Goal goal) {
        goals().removeIf(g -> g == goal || !goal.id.isEmpty() && g.id.equals(goal.id));
        goals().addFirst(goal);
        changed();
    }

    public static void changed() {
        PaivaPack.config().save();
        counted = 0;
    }

    public static boolean has(String id) { return goals().stream().anyMatch(g -> g.id.equals(id)); }

    /** Quanto a meta custa agora, ou zero se o preço não é conhecido. */
    public static double price(Goal g) {
        if (g.id.isEmpty()) return g.coins;
        Prices prices = Market.prices();
        return prices == null ? 0 : prices.buy(g.id) * g.amount;
    }

    public static String name(Goal g) { return g.id.isEmpty() ? Prices.format(g.coins) + t(" moedas", " coins") : ItemDrawer.name(g.id) + (g.amount > 1 ? "  " + g.amount + "x" : ""); }

    public static double purse() { return Notes.book().get(PURSE); }

    /** O saldo da última vez que o jogador guardou ou tirou moedas; o jogo não o mostra fora do banco. */
    public static double bank() { return Notes.book().get(BANK); }

    public static boolean knowsBank() { return Notes.book().has(BANK); }

    public static double coins() { return purse() + bank(); }

    public static double pace() { return PaivaPack.config().coinLedger ? Goal.pace(Notes.book(), Purse.today()) : 0; }

    /** Quantos dias a mais a primeira meta leva se o jogador comprar este item; zero para o próprio item dela. */
    static int delay(String id, double coins) {
        if (goals().isEmpty() || goals().getFirst().id.equals(id)) return 0;
        return Goal.delay(price(goals().getFirst()), coins(), coins, pace());
    }

    public static String when(int days) {
        if (days < 0) return t("sem previsão", "no forecast");
        if (days == 0) return t("já dá", "now");
        return days == 1 ? t("1 dia", "1 day") : days + t(" dias", " days");
    }

    private static List<Row> rows() {
        if (goals().isEmpty()) return List.of();
        long now = System.currentTimeMillis();
        if (now - counted < EVERY) return rows;
        counted = now;
        Goal g = goals().getFirst();
        double price = price(g);
        double left = price - coins();
        if (price <= 0) rows = List.of(Row.text(name(g)));
        else if (left <= 0) rows = List.of(Row.big(name(g), "100%", Colors.READY), Row.text(t("Já dá para comprar", "You can afford it"), Colors.READY));
        else rows = List.of(Row.big(name(g), (int) (100 * coins() / price) + "%", Colors.WHITE), Row.of(t("Falta", "Left"), Prices.format(left)), Row.of(t("No seu ritmo", "At your pace"), when(Goal.days(left, pace()))));
        return rows;
    }
}
