package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.ShardBudget;
import com.exemplo.paivapack.core.ShardBudget.Choice;
import com.exemplo.paivapack.core.ShardEffects;
import com.exemplo.paivapack.core.ShardGoals;
import com.exemplo.paivapack.core.ShardGoals.Area;
import com.exemplo.paivapack.core.ShardGoals.Goal;
import com.exemplo.paivapack.core.ShardStock.Book;
import com.exemplo.paivapack.core.ShardStock.Pin;
import com.exemplo.paivapack.core.ShardStock.Wish;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.ShardAdvisor;
import com.exemplo.paivapack.world.ShardAdvisor.Advice;
import com.exemplo.paivapack.world.ShardAdvisor.Ask;
import com.exemplo.paivapack.world.ShardAdvisor.Line;
import com.exemplo.paivapack.world.ShardKeeper;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** "/ps shards": o que melhorar com o dinheiro que há. Mostra a conta; comprar e fundir continua com o jogador. */
public final class BudgetScreen extends KitScreen {
    private enum Page { BEST, CHEAP, GAIN, READY, OVER }

    private record Entry(Line line, Choice choice) { }

    /** O que já foi feito, até fechar o jogo. */
    private static final java.util.Set<String> DONE = new java.util.HashSet<>();

    private static final int GOOD = 0xFF000000 | Colors.READY;
    private static final float PAD = 16;
    private static final float RAIL = 142;

    private final Scroller rail = new Scroller();
    private final Scroller list = new Scroller();
    private final Scroller side = new Scroller();
    private Page page = Page.BEST;
    private Area area;
    private String selected = "";
    private String typed;

    public BudgetScreen() {
        super("Shards", null);
        Wish wish = wish();
        Area here = ShardGoals.here(SkyBlock.area());
        area = here != null && wish.goal.isEmpty() ? here : ShardGoals.named(wish.goal).area();
        if (wish.goal.isEmpty()) change(w -> w.goal = ShardGoals.of(area).getFirst().id());
        typed = wish().budget == 0 ? "0" : SkyTime.number(wish().budget).toLowerCase(Locale.ROOT).replace(" ", "");
        if (ShardBudget.read(typed) != wish().budget) typed = "" + wish().budget;
        focus = "budget";
    }

    private static Book book() { return ShardKeeper.BOOK.get(); }

    private static Wish wish() { return book().wish; }

    private void change(Consumer<Wish> job) {
        ShardKeeper.BOOK.change(b -> job.accept(b.wish));
        list.jump(0);
    }

    // ---- a janela

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 700), tall = Math.min(h - margin * 2, 440);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(t("O que melhorar", "What to upgrade"), x + PAD, y + 11, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        float tabs = Math.min(420, wide - 160);
        chooser(new String[] {"page:best", "page:cheap", "page:gain", "page:ready", "page:over"},
                new String[] {t("Melhor combinação", "Best mix"), t("Mais baratos", "Cheapest"), t("Maior ganho", "Most gain"), t("Já posso", "Ready"), t("Não cabem", "Over budget")},
                page.ordinal(), -1, x + wide - 36 - tabs, y + 12, tabs, Zone.TOP, n -> {
                    page = Page.values()[n];
                    list.jump(0);
                });
        float top = y + 42, room = tall - 49;
        goals(x + 8, top, room);
        float left = x + 8 + RAIL + 8, inner = wide - RAIL - 24;
        if (!ShardKeeper.BOOK.ready()) {
            k.text(t("Lendo os seus shards", "Reading your shards"), left + 8, top + 12, Kit.SOFT, 9.5F, false);
            return;
        }
        float used = asking(left, top, inner);
        Goal goal = ShardGoals.named(wish().goal);
        Advice a = ShardAdvisor.ask(new Ask(goal, wish().budget, wish().often, wish().mine, wish().fuse, wish().keep));
        used += answer(a, goal, left, top + used, inner);
        if (a != null) entries(a, left, top + used, inner, room - used);
        toastBar(x, y + tall, wide);
    }

    private void goals(float x, float y, float room) {
        k.plate(x, y, RAIL, room, Kit.RECESS);
        scrolling("rail", rail, x, y, RAIL, room, Kit.PANE, start -> {
            float at = start + 5;
            for (Area one : Area.values()) {
                boolean open = one == area;
                boolean over = hit("area:" + one.name().toLowerCase(Locale.ROOT), x + 4, at, RAIL - 10, 18, Zone.RAIL, () -> area = one);
                k.label(t(one.pt, one.en), x + 11, at + 5, RAIL - 26, open || over ? Kit.TEXT : Kit.SOFT, 9, true);
                ring("area:" + one.name().toLowerCase(Locale.ROOT), x + 6, at + 1, RAIL - 14, 16);
                at += 19;
                if (!open) continue;
                for (Goal g : ShardGoals.of(one)) {
                    boolean mine = g.id().equals(wish().goal);
                    boolean on = hit("goal:" + g.id(), x + 4, at, RAIL - 10, 16, Zone.RAIL, () -> {
                        change(w -> w.goal = g.id());
                        selected = "";
                    });
                    k.plate(x + 4, at, RAIL - 10, 16, Kit.faded(Kit.SELECTED, mine ? 1 : on ? 0.55F : 0));
                    if (mine) k.plate(x + 4, at + 4, 2, 8, Kit.ACCENT);
                    k.label(t(g.pt(), g.en()), x + 18, at + 4, RAIL - 34, mine ? Kit.TEXT : Kit.SOFT, 8.5F, false);
                    ring("goal:" + g.id(), x + 6, at + 1, RAIL - 14, 14);
                    at += 17;
                }
                at += 4;
            }
            return at - start + 4;
        });
    }

    /** O orçamento e as quatro permissões. @return a altura */
    private float asking(float x, float y, float w) {
        k.text(t("Orçamento", "Budget"), x, y + 4, Kit.SOFT, 8.5F, false);
        float at = x + k.width(t("Orçamento", "Budget"), 8.5F, false) + 8;
        boolean wrong = ShardBudget.read(typed) < 0;
        field("budget", typed, "10m", at, y, 86, Zone.SEARCH, wrong, 16, text -> {
            typed = text;
            long coins = ShardBudget.read(text);
            if (coins >= 0 && coins != wish().budget) change(w2 -> w2.budget = coins);
        });
        k.label(wrong ? t("Escreva como 500k, 10m, 1,5m ou 1b.", "Write it like 500k, 10m, 1.5m or 1b.") : Words.whole(wish().budget) + " coins", at + 94, y + 4, x + w - at - 94, wrong ? Kit.WARN : Kit.FAINT, 8, false);
        float half = w / 2;
        option("mine", t("Só com o que tenho", "Only what I own"), wish().mine, x, y + 22, half, () -> change(w2 -> w2.mine = !w2.mine));
        option("fuse", t("Pode fundir", "Fusions allowed"), wish().fuse, x + half, y + 22, half, () -> change(w2 -> w2.fuse = !w2.fuse));
        option("keep", t("Não mexer nas reservas", "Leave my reserves alone"), wish().keep, x, y + 38, half, () -> change(w2 -> w2.keep = !w2.keep));
        option("often", t("Contar o que só vale às vezes", "Count part-time bonuses"), wish().often, x + half, y + 38, half, () -> change(w2 -> w2.often = !w2.often));
        return 58;
    }

    private void option(String id, String text, boolean on, float x, float y, float w, Runnable act) {
        toggle(id, x + 2, y, on, Zone.DETAIL, act);
        k.label(text, x + 28, y + 1.5F, w - 34, on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
    }

    /** O resumo da melhor compra. @return a altura */
    private float answer(Advice a, Goal goal, float x, float y, float w) {
        k.plate(x, y, w, 40, Kit.RECESS);
        if (a == null) {
            k.text(t("Fazendo a conta", "Working it out"), x + 11, y + 15, Kit.SOFT, 9.5F, false);
            return 46;
        }
        String gain = "+" + number(a.cart().gain());
        float end = k.text(gain, x + 11, y + 8, a.cart().gain() > 0 ? GOOD : Kit.FAINT, 14, true);
        k.label(t(goal.pt(), goal.en()), x + 17 + end, y + 12, w * 0.4F - end, Kit.TEXT, 9, false);
        String how = a.cart().picks().isEmpty() ? empty(a) : a.cart().proven() ? t("a melhor compra possível", "the best possible buy") : t("a melhor combinação encontrada", "the best mix found");
        k.label(how, x + 11, y + 26, w * 0.56F, Kit.FAINT, 7.5F, false);
        right(t("gasta ", "spends ") + SkyTime.number(a.cart().spent()), x + w - 11, y + 9, Kit.TEXT, 9, false);
        right(t("sobra ", "leaves ") + SkyTime.number(a.ask().budget() - a.cart().spent()), x + w - 11, y + 23, Kit.SOFT, 8.5F, false);
        return 46;
    }

    private static String empty(Advice a) {
        if (a.lines().isEmpty() && a.done() > 0) return t("tudo desta meta já está no nível 10", "everything here is already level 10");
        if (!a.priced() && !a.alone() && !a.ask().mine()) return t("os preços ainda não chegaram", "prices have not arrived yet");
        return a.ask().mine() || a.alone() ? t("o que você tem não fecha nenhum nível", "what you own does not finish any level") : t("nenhum nível cabe neste orçamento", "no level fits this budget");
    }

    // ---- as listas

    private List<Entry> rows(Advice a) {
        long budget = a.ask().budget();
        List<Entry> all = new ArrayList<>();
        switch (page) {
            case BEST -> a.cart().picks().forEach(c -> all.add(new Entry(line(a, c.id()), c)));
            case CHEAP -> {
                for (Line l : a.lines()) if (l.next() != null && l.next().possible() && l.next().cost() <= budget) all.add(new Entry(l, l.next()));
                all.sort(Comparator.comparingDouble((Entry e) -> ShardBudget.each(e.choice)).thenComparing(e -> e.line.shard().name()));
            }
            case GAIN -> {
                for (Line l : a.lines()) if (l.most(budget) != null) all.add(new Entry(l, l.most(budget)));
                all.sort(Comparator.comparingDouble((Entry e) -> -e.choice.gain()).thenComparingLong(e -> e.choice.cost()));
            }
            case READY -> { for (Line l : a.lines()) if (l.most(0) != null) all.add(new Entry(l, l.most(0))); }
            case OVER -> {
                for (Line l : a.lines()) if (l.next() != null && (!l.next().possible() || l.next().cost() > budget)) all.add(new Entry(l, l.next()));
                all.sort(Comparator.comparingLong(e -> e.choice.possible() ? e.choice.cost() : Long.MAX_VALUE));
            }
        }
        return all;
    }

    private static Line line(Advice a, String id) { return a.lines().stream().filter(l -> l.shard().id().equals(id)).findFirst().orElseThrow(); }

    private void entries(Advice a, float x, float y, float w, float room) {
        List<Entry> rows = rows(a);
        float detail = (float) Math.floor(w * 0.4F), left = w - detail - 8;
        Entry now = rows.stream().filter(e -> e.line.shard().id().equals(selected)).findFirst().orElse(rows.isEmpty() ? null : rows.getFirst());
        scrolling("list", list, x, y, left, room, Kit.GLASS, start -> {
            float at = start;
            if (rows.isEmpty()) at += 12 + k.paragraph(nothing(a), x + 4, at + 8, left - 12, Kit.SOFT, 9, false);
            for (Entry e : rows) {
                entry(e, x, at, left - 6, now != null && e.line == now.line);
                at += 31;
            }
            if (page == Page.BEST && !rows.isEmpty()) at = shopping(a, x + 4, at + 8, left - 14);
            if (page == Page.BEST && !a.aside().isEmpty()) at = aside(a, x + 4, at + 8, left - 14);
            return at - start + 6;
        });
        k.plate(x + left + 8, y, detail, room, Kit.RECESS);
        if (now != null) scrolling("detail", side, x + left + 8, y, detail, room, Kit.PANE, start -> about(a, now, x + left + 19, start + 11, detail - 26) - start + 10);
    }

    private String nothing(Advice a) {
        return switch (page) {
            case READY -> t("Nenhum nível fecha só com o que você tem guardado.", "No level can be finished with what you have stored.");
            case OVER -> t("Tudo desta meta cabe no orçamento.", "Everything in this goal fits the budget.");
            default -> t("Nada para mostrar: ", "Nothing to show: ") + empty(a) + ".";
        };
    }

    private void entry(Entry e, float x, float y, float w, boolean active) {
        String key = e.line.shard().id();
        String id = "shard:" + key;
        boolean over = hit(id, x, y, w, 30, Zone.LIST, () -> {
            selected = key;
            side.jump(0);
        });
        k.plate(x, y, w, 30, Kit.faded(Kit.SELECTED, active ? 1 : over ? 0.55F : 0));
        if (active) k.plate(x, y + 9, 2, 12, Kit.ACCENT);
        ring(id, x + 2, y + 2, w - 4, 26);
        var icon = ItemDrawer.of(key);
        item(icon.is(Items.BARRIER) ? new ItemStack(Items.PRISMARINE_SHARD) : icon, x + 18, y + 15, 16); // a lista de itens ainda não chegou
        String gain = "+" + number(e.choice.gain());
        String cost = cost(e.choice);
        float side = Math.max(k.width(gain, 9.5F, true), k.width(cost, 8, false)) + 14;
        k.label(e.line.shard().name(), x + 32, y + 5.5F, w - 34 - side, 0xFF000000 | Rarity.soft(e.line.shard().rarity()), 9.5F, false);
        k.label(e.line.shard().ability() + " " + e.choice.from() + " > " + e.choice.to(), x + 32, y + 18, w - 34 - side, Kit.FAINT, 8, false);
        right(gain, x + w - 9, y + 5, GOOD, 9.5F, true);
        right(cost, x + w - 9, y + 18, Kit.SOFT, 8, false);
    }

    private static String cost(Choice c) { return !c.possible() ? t("sem preço", "no price") : c.cost() == 0 ? t("já tem", "owned") : SkyTime.number(c.cost()); }

    private float shopping(Advice a, float x, float y, float w) {
        if (!a.buy().isEmpty()) {
            y = head(t("Comprar", "Buy"), x, y);
            for (var e : a.buy().entrySet()) y = task("buy:" + e.getKey() + ":" + e.getValue(), name(e.getKey()), Words.whole(e.getValue()), name(e.getKey()), x, y, w);
            y += 6;
        }
        if (!a.steps().isEmpty()) {
            y = head(t("Fundir, nesta ordem", "Fuse, in this order"), x, y);
            for (Fusion.Step s : a.steps()) y = task("fuse:" + s.a() + "+" + s.b() + "=" + s.out() + ":" + s.times(), shard(s.a()) + " + " + shard(s.b()) + " = " + shard(s.out()), s.times() + "x", shard(s.out()), x, y, w);
            y += 6;
        }
        if (!a.used().isEmpty()) {
            y = head(t("Sai do seu estoque", "Taken from your stock"), x, y);
            for (var e : a.used().entrySet()) y = pair(name(e.getKey()), Words.whole(e.getValue()), Kit.SOFT, x, y, w);
            y += 6;
        }
        if (!a.spare().isEmpty()) {
            y = head(t("Sobra das fusões", "Left over from fusing"), x, y);
            for (var e : a.spare().entrySet()) y = pair(name(e.getKey()), Words.whole(e.getValue()), Kit.SOFT, x, y, w);
            y += 6;
        }
        if (!a.buy().isEmpty() || !a.steps().isEmpty()) y += k.paragraph(t("O quadrado marca o que você já fez, e o nome é copiado com um clique. O mod não compra nem funde.", "The box marks what you already did, and a click copies the name. The mod never buys or fuses."), x, y, w, Kit.FAINT, 7.5F, false) + 6;
        if (com.exemplo.paivapack.PaivaPack.config().assistant && !a.cart().picks().isEmpty()) {
            String goal = t(a.ask().goal().pt(), a.ask().goal().en()), budget = Words.whole(a.ask().budget());
            button("ask", t("Pedir uma explicação ao assistente", "Ask the assistant to explain"), x, y, w, Zone.LIST, Tone.QUIET, () -> minecraft.gui.setScreen(new AssistantScreen(this,
                    t("Explique o plano de " + goal + " com " + budget + " coins", "Explain the plan for " + goal + " with " + budget + " coins"))));
            y += 21;
        }
        return y;
    }

    /** Uma linha do que fazer: marcar é só um lembrete, e some quando o plano muda. */
    private float task(String key, String name, String value, String copy, float x, float y, float w) {
        boolean ready = DONE.contains(key);
        boolean box = hit("done:" + key, x - 2, y - 2, 13, 13, Zone.LIST, () -> { if (!DONE.remove(key)) DONE.add(key); });
        k.plate(x, y, 8, 8, ready ? Kit.VIOLET : box ? Kit.CONTROL_HOVER : Kit.CONTROL);
        if (ready) k.glyph(Glyph.CHECK, x + 4, y + 4, Kit.TEXT);
        ring("done:" + key, x - 2, y - 2, 12, 12);
        boolean over = hit("copy:" + key, x + 13, y - 2, w - 13, 13, Zone.LIST, () -> {
            minecraft.keyboardHandler.setClipboard(copy + " Shard");
            toast(t("Nome copiado: ", "Name copied: ") + copy);
        });
        ring("copy:" + key, x + 12, y - 2, w - 12, 13);
        right(value, x + w, y, ready ? Kit.FAINT : Kit.TEXT, 8.5F, false);
        k.label(name, x + 14, y, w - 24 - k.width(value, 8.5F, false), ready ? Kit.FAINT : over ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        return y + 14;
    }

    private float aside(Advice a, float x, float y, float w) {
        y = head(t("Fora da conta", "Not counted"), x, y);
        for (Attributes.Shard s : a.aside()) {
            k.label(s.name(), x, y, w, Kit.SOFT, 8.5F, false);
            y += 11 + k.paragraph(ShardEffects.text(s.id()), x, y + 11, w, Kit.FAINT, 7.5F, false) + 5;
        }
        return y;
    }

    private static String name(String id) {
        Integer at = ShardKeeper.table().byId().get(id);
        return at == null ? id : shard(at);
    }

    private static String shard(int at) { return ShardKeeper.table().shards().get(at).name(); }

    // ---- o detalhe

    private float about(Advice a, Entry e, float x, float y, float w) {
        Line l = e.line;
        Choice c = e.choice;
        String id = l.shard().id();
        k.label(l.shard().name(), x, y, w, 0xFF000000 | Rarity.soft(l.shard().rarity()), 12, true);
        y += 17;
        y += k.paragraph(ShardEffects.text(id), x, y, w, Kit.SOFT, 8, false) + 8;
        if (!l.known()) y += k.paragraph(t("Nível ainda não visto. Abra o Attribute Menu e passe as páginas.", "Level not seen yet. Open the Attribute Menu and flip its pages."), x, y, w, Kit.WARN, 8, false) + 8;
        y = pair(t("Nível agora", "Level now"), "" + c.from(), Kit.TEXT, x, y, w);
        y = pair(t("Nível alvo", "Target level"), "" + c.to(), Kit.TEXT, x, y, w);
        y = pair(t("Shards necessários", "Shards needed"), Words.whole(c.need()), Kit.TEXT, x, y, w);
        y = pair(t("Você tem", "You own"), Words.whole(book().own(id)), Kit.TEXT, x, y, w);
        y = pair(t("Ganho", "Gain"), "+" + number(c.gain()), GOOD, x, y, w);
        y = pair(t("Custo", "Cost"), cost(c), Kit.TEXT, x, y, w);
        if (c.cost() > 0) y = pair(t("Por ponto", "Per point"), SkyTime.number(ShardBudget.each(c)), Kit.TEXT, x, y, w);
        if (c.cost() > a.ask().budget()) y = pair(t("Falta", "Missing"), SkyTime.number(c.cost() - a.ask().budget()), Kit.WARN, x, y, w);
        if (!l.note().isEmpty()) y += k.paragraph(t("Só vale ", "Only works ") + l.note() + ".", x, y + 3, w, Kit.WARN, 8, false) + 6;
        y += 5;
        y = head(t("Nível por nível", "Level by level"), x, y);
        for (Choice s : l.steps()) y = pair(s.to() + "   +" + number(s.gain()), cost(s), s.possible() && s.cost() <= a.ask().budget() ? Kit.TEXT : Kit.FAINT, x, y, w);
        y += 5;
        button("plan", t("Levar ao plano de fusão", "Send to the fusion plan"), x, y, w, Zone.DETAIL, Tone.PRIMARY, () -> {
            ShardKeeper.BOOK.change(b -> {
                b.pin = new Pin();
                b.pin.id = id;
                b.pin.level = c.to();
            });
            minecraft.gui.setScreen(new FusionScreen());
        });
        y += 19;
        button("copy", t("Copiar o nome", "Copy the name"), x, y, w, Zone.DETAIL, Tone.QUIET, () -> {
            minecraft.keyboardHandler.setClipboard(l.shard().name() + " Shard");
            toast(t("Nome copiado", "Name copied"));
        });
        return y + 17;
    }

    // ---- peças

    private void right(String text, float end, float y, int color, float size, boolean bold) { k.text(text, end - k.width(text, size, bold), y, color, size, bold); }

    private float pair(String name, String value, int color, float x, float y, float w) {
        float side = k.text(k.fit(value, w * 0.6F, 8.5F, false), x + w - Math.min(w * 0.6F, k.width(value, 8.5F, false)), y, color, 8.5F, false);
        k.label(name, x, y, w - side - 10, Kit.SOFT, 8.5F, false);
        return y + 14;
    }

    private float head(String text, float x, float y) {
        k.text(text, x, y, Kit.TEXT, 9.5F, true);
        return y + 16;
    }

    private static String number(double v) {
        double r = Math.round(v * 100) / 100.0;
        String text = r == Math.rint(r) ? Words.whole((long) r) : "" + r;
        return t(text.replace("" + r, ("" + r).replace('.', ',')), text);
    }

    /** Para os testes. */
    public static Advice now() {
        Wish w = wish();
        return ShardAdvisor.ask(new Ask(ShardGoals.named(w.goal), w.budget, w.often, w.mine, w.fuse, w.keep));
    }

    @Override
    protected Scroller main() { return list; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (event.key() == GLFW.GLFW_KEY_TAB) tab();
        else if (edit != null && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) edit = null;
        else if (edit != null && event.key() != GLFW.GLFW_KEY_UP && event.key() != GLFW.GLFW_KEY_DOWN) return write(edit.input(), event);
        else return control(event);
        return true;
    }
}
