package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Upgrades;
import com.exemplo.paivapack.core.Upgrades.Goal;
import com.exemplo.paivapack.core.Upgrades.Kind;
import com.exemplo.paivapack.core.Upgrades.Mode;
import com.exemplo.paivapack.core.Upgrades.State;
import com.exemplo.paivapack.core.Upgrades.Step;
import com.exemplo.paivapack.core.Upgrades.Upgrade;
import com.exemplo.paivapack.core.WornItem.Stat;
import com.exemplo.paivapack.inventory.Flipper;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Upgrader;
import com.exemplo.paivapack.inventory.Upgrader.Found;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** O que comprar para ficar mais forte: o plano para o dinheiro que se tem, ou tudo o que há, do que rende mais por moeda ao que rende menos. */
public final class UpgradeScreen extends InkScreen {
    /** @param gain no plano, o que ele acrescenta depois dos de cima */
    private record Line(Upgrade upgrade, int times, double gain, double cost) {
        double percent() { return cost / (gain * 100); }
    }

    private static boolean everything;
    private Found found;
    private List<Line> lines = List.of();
    private Found from;
    private boolean fromAll;
    private String chosen;
    /** Enquanto o jogador não escolhe, a seleção acompanha o primeiro da lista. */
    private boolean touched;

    public UpgradeScreen() { super("PaivaSky", null); }

    private static String name(Goal goal) {
        return switch (goal) {
            case HIT -> t("Dano", "Damage");
            case MAGIC -> t("Magia", "Magic");
            case LIFE -> t("Vida", "Life");
        };
    }

    private static String of(Goal goal) {
        return switch (goal) {
            case HIT -> t("de dano por golpe", "damage per hit");
            case MAGIC -> t("de dano mágico", "magic damage");
            case LIFE -> t("de vida efetiva", "effective health");
        };
    }

    private static String name(Mode mode) {
        return switch (mode) {
            case OUT -> t("Fora", "Outside");
            case DUNGEON -> "Dungeon";
            case MASTER -> "Master Mode";
        };
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 36) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 84 : 42) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Próximo upgrade", "Next upgrade"), margin, base, Colors.WHITE);
        float bottom = h - (tall ? 72 : 36) * s;
        float y = base + (tall ? 46 : 32) * s;
        if (!Upgrader.ready()) {
            ask(margin, y + 20 * s);
            return;
        }
        Config c = PaivaPack.config();
        float x = margin;
        for (Goal goal : Goal.values()) x = word("goal:" + goal, name(goal), x, y, goal == Upgrader.goal(), () -> set(() -> c.upgradeGoal = goal.ordinal())) + (wide ? 26 : 18) * s;
        source(w - margin, y);
        found = Upgrader.find();
        float at = choices(margin, y + (tall ? 30 : 14) * s, wide);
        at = missing(margin, at, tall);
        float side = (wide ? 420 : 270) * s;
        float right = w - margin - side - (wide ? 80 : 34) * s;
        load();
        table(margin, at, right, bottom, wide);
        side(w - margin - side, at, side, bottom, tall);
        Type small = Style.DETAIL.at(s);
        String note = t("Estimativa pelas fórmulas do jogo. Bônus de conjunto, habilidades, pets e encantamentos de dano em % ficam de fora.", "Estimate from the game formulas. Set bonuses, abilities, pets and % damage enchants are left out.");
        String keys = t("   Setas escolhem   Enter compra   Tab troca o objetivo", "   Arrows pick   Enter buys   Tab changes the goal");
        ink.text(small, small.fit(small.width(note + keys) <= w - 2 * margin ? note + keys : note, w - 2 * margin), margin, h - (tall ? 34 : 13) * s, Colors.argb(1, 0x8A8A8A));
    }

    /** O que falta para a primeira conta. */
    private void ask(float x, float y) {
        Type row = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        if (SkyBlock.inDungeon()) {
            ink.text(row, t("Leia seus atributos fora da dungeon", "Read your stats outside the dungeon"), x, y, 0xFFFFFFFF);
            ink.text(body, body.fit(t("Aqui dentro o jogo aumenta os números e a conta sairia errada.", "In here the game raises the numbers and the result would be wrong."), w - 2 * x), x, y + 28 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        float width = Math.min(w - 2 * x, 640 * s);
        ink.text(row, t("Segure sua arma e leia seus atributos", "Hold your weapon and read your stats"), x, y, 0xFFFFFFFF);
        y += 28 * s;
        for (String text : body.wrap(t("O mod abre o /stats do jogo, lê os atributos, a armadura e o equipamento, e volta para cá.", "The mod opens the game's /stats, reads your stats, armor and equipment, and comes back here."), width)) {
            ink.text(body, text, x, y, Colors.argb(1, Colors.DIM));
            y += 24 * s;
        }
        String go = t("Ler agora", "Read now");
        pill("read", go, x, y, pillWidth(go), 32 * s, true, this::read);
    }

    private void read() {
        onClose();
        Upgrader.read();
    }

    /** De que arma são os números, no canto, e como ler de novo. */
    private void source(float right, float y) {
        Type body = Style.BODY.at(s);
        String again = t("Ler de novo", "Read again");
        float x = right - body.width(again);
        if (SkyBlock.inDungeon()) x = right + 22 * s; // lá dentro os números são outros
        else word("read", again, x, y, false, this::read);
        String weapon = Upgrader.weapon();
        String text = weapon == null ? t("Sem arma", "No weapon") : weapon;
        ink.text(body, text, x - 22 * s - body.width(text), y, Colors.argb(1, weapon == null ? Flipper.GOLD : 0xDADADA));
    }

    private float choices(float margin, float y, boolean wide) {
        Config c = PaivaPack.config();
        float high = 30 * s;
        float x = margin;
        String plan = t("Meu plano", "My plan");
        String all = t("Tudo", "Everything");
        if (pill("plan", plan, x, y, pillWidth(plan), high, !everything, () -> show(false))) tip(List.of(t("O melhor uso do dinheiro escolhido ao lado", "The best use of the money picked on the right")));
        x += pillWidth(plan) + 8 * s;
        pill("all", all, x, y, pillWidth(all), high, everything, () -> show(true));
        x += pillWidth(all) + 22 * s;
        for (Mode m : Mode.values()) {
            String text = name(m);
            if (pill("mode:" + m, text, x, y, pillWidth(text), high, m == Upgrader.mode(), () -> set(() -> c.upgradeMode = m.ordinal())))
                tip(List.of(m == Mode.OUT ? t("Os números de fora da dungeon", "The numbers outside dungeons") : t("Suas peças valem mais lá dentro, e as estrelas também", "Your gear is worth more inside, and so are its stars")));
            x += pillWidth(text) + 8 * s;
        }
        x += 16 * s;
        String budget = c.upgradeBudget > 0 ? Prices.format(c.upgradeBudget) : "";
        field("budget", budget, t("Usar: a bolsa, ", "Use: purse, ") + Prices.format(Flipper.purse()), x, y - 4 * s, Math.min((wide ? 240 : 190) * s, w - margin - x), 12, text -> set(() -> c.upgradeBudget = Math.max(0, Digits.amount(text))));
        return y + high;
    }

    /** Uma linha para cada coisa que a conta ainda não viu. @return onde a tabela começa */
    private float missing(float x, float y, boolean tall) {
        Type body = Style.BODY.at(s);
        String text = null;
        if (Upgrader.goal() != Goal.LIFE && Upgrader.weapon() == null) {
            text = t("Você não estava com uma arma na mão. Segure e leia de novo.", "You were not holding a weapon. Hold it and read again.");
        } else if (Upgrader.accessories() == 0) {
            text = t("Faltam os acessórios: abra a bolsa e passe por todas as páginas.", "Accessories are missing: open the bag and go through every page.");
        } else if (Upgrader.power() == 0 || Upgrader.maxwell().isEmpty()) {
            text = t("Falta o seu poder: na bolsa, volte para Your Bags ou fale com o Maxwell.", "Your power is missing: from the bag, go back to Your Bags or talk to Maxwell.");
        } else if (Upgrades.starter(Upgrader.maxwell())) {
            text = t("O seu poder é um dos iniciais: o mod não tem os números dele para comparar com as pedras.", "Yours is a starter power: the mod has no numbers to compare it with the stones.");
        }
        if (text == null) return y + (tall ? 44 : 26) * s;
        y += (tall ? 40 : 28) * s;
        String open = t("Abrir a bolsa", "Open the bag");
        boolean bag = Upgrader.goal() == Goal.LIFE || Upgrader.weapon() != null;
        String fit = body.fit(text, w - 2 * x - body.width(open) - 24 * s);
        ink.text(body, fit, x, y, Colors.argb(1, Flipper.GOLD));
        if (bag) word("bag", open, x + body.width(fit) + 20 * s, y, true, () -> go(Upgrader.BAG));
        return y + (tall ? 36 : 26) * s;
    }

    private void show(boolean all) {
        everything = all;
        chosen = null;
        touched = false;
        enter();
    }

    private void set(Runnable change) {
        change.run();
        PaivaPack.config().save();
        Upgrader.changed();
        chosen = null;
        touched = false;
    }

    private void go(String command) {
        onClose();
        KeyCommands.send(command);
    }

    // ---- a lista ----

    private void load() {
        if (found == from && fromAll == everything && (found == null || picked() != null || lines.isEmpty())) return;
        from = found;
        fromAll = everything;
        List<Line> all = new ArrayList<>();
        Goal goal = Upgrader.goal();
        if (found != null && everything) for (Upgrade u : found.list()) all.add(new Line(u, u.times(), u.gain(found.now(), goal, u.times()), u.cost() * u.times()));
        else if (found != null) for (Step step : found.plan().steps()) all.add(new Line(step.upgrade(), step.times(), step.gain(), step.cost()));
        lines = all;
        if (!touched || picked() == null) chosen = lines.isEmpty() ? null : lines.getFirst().upgrade.key();
    }

    private Line picked() {
        for (Line l : lines) if (l.upgrade.key().equals(chosen)) return l;
        return null;
    }

    private void table(float x, float top, float right, float bottom, boolean wide) {
        Type label = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        if (lines.isEmpty()) {
            String text = found == null ? t("Fazendo as contas", "Doing the math") : everything ? t("Nada do que o mod conhece melhora isto.", "Nothing the mod knows improves this.")
                    : Upgrader.money() <= 0 ? t("Escreva em cima quanto quer gastar.", "Type above how much to spend.") : t("Nada cabe nesse dinheiro. Veja em Tudo.", "Nothing fits this money. See Everything.");
            ink.text(Style.ROW.at(s), text, x, top + 14 * s, 0xFFFFFFFF);
            furthest = 0;
            return;
        }
        float each = right;
        float cost = each - (wide ? 140 : 88) * s;
        float gain = cost - (wide ? 130 : 84) * s;
        head(label, t("Cada 1%", "Each 1%"), each, top);
        head(label, t("Preço", "Price"), cost, top);
        head(label, t("Ganho", "Gain"), gain, top);
        ink.text(label, label.fit(everything ? t("Do que rende mais por moeda ao que rende menos", "From the best value per coin to the worst") : t("Compre nesta ordem", "Buy in this order"), gain - 60 * s - x), x, top, Colors.argb(1, Colors.DIM));
        float start = top + 12 * s;
        float step = 46 * s;
        float content = lines.size() * step;
        furthest = Math.max(0, content - (bottom - start));
        window(start, bottom);
        int first = (int) (scroll / step);
        for (int i = first; i < lines.size(); i++) {
            float y = start + i * step - scroll;
            if (y > bottom) break;
            Line l = lines.get(i);
            Upgrade u = l.upgrade;
            boolean mine = u.key().equals(chosen);
            boolean over = spot("up:" + u.key(), x - 8 * s, y, right - x + 8 * s, step, () -> {
                chosen = u.key();
                touched = true;
            });
            ink.fade(arrive((i - first) * 2));
            if (mine) ink.rect(x - 14 * s, y + 9 * s, 2 * s, step - 18 * s, 0xFFFFFFFF);
            item(icon(u), x, y + 9 * s, 28 * s, false);
            float room = gain - x - 42 * s - (wide ? 90 : 62) * s;
            ink.text(body, body.fit((l.times > 1 ? l.times + "x " : "") + Upgrader.title(u), room), x + 42 * s, y + 20 * s, Colors.argb(1, mine || over ? Colors.WHITE : 0xDADADA));
            ink.text(label, label.fit(Upgrader.where(u), room), x + 42 * s, y + 37 * s, Colors.argb(1, Colors.DIM));
            float mid = y + 28 * s;
            cell(value, percent(l.gain), gain, mid, Colors.READY);
            cell(body, l.cost == 0 ? t("grátis", "free") : Prices.format(l.cost), cost, mid, 0xDADADA);
            cell(body, l.cost == 0 ? "" : Prices.format(l.percent()), each, mid, Colors.DIM);
        }
        ink.fade(1);
        noWindow();
        rail(right + 14 * s, start, bottom, content);
    }

    private static ItemStack icon(Upgrade u) {
        if (u.kind() == Kind.ENCHANT) return new ItemStack(Items.ENCHANTED_BOOK);
        if (u.kind() == Kind.STAR && !u.item().endsWith("_MASTER_STAR")) return new ItemStack(Items.NETHER_STAR);
        return u.item().isEmpty() ? new ItemStack(Items.GOLD_INGOT) : ItemDrawer.of(u.item());
    }

    private void head(Type type, String text, float right, float y) { cell(type, text, right, y, Colors.DIM); }

    private void cell(Type type, String text, float right, float y, int color) { ink.text(type, text, right - type.width(text), y, Colors.argb(1, color)); }

    private static String percent(double part) { return String.format(Locale.ROOT, part >= 0.1 ? "+%.1f%%" : part >= 0.001 ? "+%.2f%%" : "+%.3f%%", part * 100); }

    // ---- o plano e o escolhido ----

    private void side(float x, float y, float width, float bottom, boolean tall) {
        if (found == null) return;
        Type hero = (tall ? Style.HERO : Style.MARK).at(s);
        Type label = Style.LABEL.at(s);
        Goal goal = Upgrader.goal();
        if (!everything && !lines.isEmpty()) {
            y += (tall ? 30 : 10) * s;
            ink.text(hero, percent(found.plan().gain()), x, y, Colors.argb(1, Colors.READY));
            int buys = lines.size();
            String text = of(goal) + t(" com ", " with ") + Prices.format(found.plan().cost());
            String count = buys == 1 ? t(", em 1 compra", ", in 1 purchase") : t(", em ", ", in ") + buys + t(" compras", " purchases");
            ink.text(label, label.fit(label.width(text + count) <= width ? text + count : text, width), x, y + 22 * s, Colors.argb(1, Colors.DIM));
            y += (tall ? 76 : 52) * s;
        }
        Line l = picked();
        if (l != null) card(l, goal, x, y, width, bottom, tall);
    }

    private void card(Line l, Goal goal, float x, float y, float width, float bottom, boolean tall) {
        Upgrade u = l.upgrade;
        Type row = Style.ROW.at(s);
        Type label = Style.LABEL.at(s);
        item(icon(u), x, y - 12 * s, 34 * s, false);
        ink.text(row, row.fit((l.times > 1 ? l.times + "x " : "") + Upgrader.title(u), width - 48 * s), x + 48 * s, y + 3 * s, 0xFFFFFFFF);
        ink.text(label, label.fit(Upgrader.where(u), width - 48 * s), x + 48 * s, y + 21 * s, Colors.argb(1, Colors.DIM));
        y += (tall ? 62 : 48) * s;
        float foot = bottom - 46 * s;
        State now = found.now();
        State after = u.apply(now, l.times, goal);
        if (u.kind() == Kind.POWER && Upgrades.combat(u.place()) > 0) y = line(t("Pede", "Needs"), "Combat " + Upgrades.combat(u.place()), Colors.WHITE, x, y, width);
        if (after.power() != now.power()) y = line("Accessory Power", number(now.power()) + " → " + number(after.power()), Colors.WHITE, x, y, width);
        for (Stat stat : Stat.values()) {
            double change = after.stat(stat) - now.stat(stat);
            String was = number(now.stat(stat));
            String will = number(after.stat(stat));
            if (was.equals(will) || y > foot - 4 * s) continue;
            y = line(stat.label, was + " → " + will, change < 0 ? Colors.DANGER : Colors.WHITE, x, y, width);
        }
        String command = Upgrader.command(u);
        float at = bottom - 32 * s;
        String go = u.item().isEmpty() ? t("Ir ao Hub", "Go to the Hub") : t("Comprar", "Buy");
        pill("buy", go, x, at, pillWidth(go), 32 * s, true, () -> go(command));
        Catalog.Entry e = u.kind() == Kind.ACCESSORY && ItemDrawer.catalog() != null ? ItemDrawer.catalog().get(u.item()) : null;
        if (e != null && e.crafted()) word("recipe", t("Receita", "Recipe"), x + pillWidth(go) + 20 * s, at + 21 * s, false, () -> go("viewrecipe " + u.item()));
    }

    private static String number(double n) { return String.format(Locale.ROOT, Math.abs(n) < 100 && n != Math.rint(n) ? "%,.1f" : "%,.0f", n); }

    private float line(String name, String text, int color, float x, float y, float width) {
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        ink.text(body, body.fit(name, width - value.width(text) - 12 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(value, text, x + width - value.width(text), y, Colors.argb(1, color));
        return y + 26 * s;
    }

    @Override
    protected boolean key(int key) {
        if (!Upgrader.ready()) {
            if (key != GLFW.GLFW_KEY_ENTER && key != GLFW.GLFW_KEY_KP_ENTER || SkyBlock.inDungeon()) return false;
            read();
            return true;
        }
        Line l = picked();
        if (key == GLFW.GLFW_KEY_TAB) set(() -> PaivaPack.config().upgradeGoal = (Upgrader.goal().ordinal() + 1) % Goal.values().length);
        else if (l == null) return false;
        else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) go(Upgrader.command(l.upgrade));
        else if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
            int at = Math.clamp(lines.indexOf(l) + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), 0, lines.size() - 1);
            chosen = lines.get(at).upgrade.key();
            touched = true;
            float step = 46 * s;
            scrollTo = Math.clamp(scrollTo, (at + 1) * step - h * 0.45F, at * step);
        } else return false;
        return true;
    }
}
