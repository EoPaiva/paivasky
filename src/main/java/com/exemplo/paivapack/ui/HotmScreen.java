package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Hotm;
import com.exemplo.paivapack.core.Hotm.Answer;
import com.exemplo.paivapack.core.Hotm.Build;
import com.exemplo.paivapack.core.Hotm.Perk;
import com.exemplo.paivapack.core.Hotm.Plan;
import com.exemplo.paivapack.core.Hotm.State;
import com.exemplo.paivapack.core.Later;
import com.exemplo.paivapack.core.PowderPace.Method;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.HotmKeeper;
import com.exemplo.paivapack.world.MineProfit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A build que o jogador quer no Heart of the Mountain: o pó, os tokens e as horas que faltam. Nada é comprado nem resetado daqui. */
public final class HotmScreen extends InkScreen {
    private enum Page { TREE, TIME, BUILDS }

    private static final int MOST = 8;

    private Page page = Page.TREE;
    private boolean reset;
    private int chosen = Math.max(0, HotmKeeper.BOOK.get().pinned);
    private String perk = "";
    private int doomed = -1;
    private boolean ended;
    private final Later<List<Answer>> work = new Later<>();
    private List<Answer> answers = List.of();
    private State state = new State();
    private Map<String, Long> free = Map.of();
    private long made;
    private int edits;

    public HotmScreen() { super("PaivaSky", null); }

    private static Hotm.Book book() { return HotmKeeper.BOOK.get(); }

    private Build build() { return chosen < book().builds.size() ? book().builds.get(chosen) : null; }

    private void go(Page next) {
        page = next;
        doomed = -1;
        input = null;
        typing = null;
        enter();
    }

    private void change(java.util.function.Consumer<Hotm.Book> job) {
        HotmKeeper.BOOK.change(job);
        edits++;
        made = 0;
    }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now - made < 1000) return;
        made = now;
        state = HotmKeeper.state();
        free = Map.copyOf(state.free);
        chosen = Math.clamp(chosen, 0, Math.max(0, book().builds.size() - 1));
        State s = state;
        List<Build> all = book().builds.stream().map(HotmKeeper::copy).toList();
        List<Method> methods = HotmKeeper.methods();
        boolean from = reset;
        record Key(int edits, int changes, Map<String, Long> free, boolean reset) { }
        List<Answer> made = work.ask(new Key(edits, HotmKeeper.BOOK.changes(), free, reset), () -> all.stream().map(b -> Hotm.answer(HotmKeeper.TREE, s, b, from, methods)).toList());
        if (made != null) answers = made;
        if (!work.fresh()) this.made = now - 950; // a conta está saindo
    }

    private Answer answer() { return chosen < answers.size() ? answers.get(chosen) : null; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        mark("Heart of the Mountain", margin, top);
        float at = w - margin;
        for (Page p : List.of(Page.BUILDS, Page.TIME, Page.TREE)) {
            String name = switch (p) {
                case TREE -> t("Árvore", "Tree");
                case TIME -> t("Prazo", "Time");
                case BUILDS -> "Builds";
            };
            at -= pillWidth(name);
            pill("page:" + p.name().toLowerCase(Locale.ROOT), name, at, top - 20 * s, pillWidth(name), 28 * s, page == p, () -> go(p));
            at -= 10 * s;
        }
        float base = top + (tall ? 52 : 38) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.FIGURE : Style.FIGURE_SMALL;
        if (!HotmKeeper.BOOK.ready()) {
            title(big, t("Lendo a sua árvore", "Reading your tree"), margin, base, Colors.WHITE);
            return;
        }
        refresh();
        float y = base + (tall ? 30 : 16) * s;
        float width = w - 2 * margin;
        if (page == Page.BUILDS) {
            builds(big, margin, base, y, width, bottom);
            return;
        }
        Answer a = answer();
        title(big, big.at(s).fit(head(a), width), margin, base, a != null && !a.plan().each().isEmpty() && a.plan().paid() && a.plan().short_() == 0 && !low(a.plan()) ? Colors.READY : Colors.WHITE);
        y += 14 * s;
        at = word("reset:off", t("A partir de agora", "From now on"), margin, y, !reset, () -> simulate(false)) + 24 * s;
        at = word("reset:on", t("Se eu resetar", "If I reset"), at, y, reset, () -> simulate(true)) + 24 * s;
        Build b = build();
        if (b != null) {
            String name = name(b, chosen);
            float room = margin + width - at;
            dim(Style.DETAIL.at(s).fit(name, room), margin + width - Math.min(room, Style.DETAIL.at(s).width(name)), y, room);
        }
        y += 18 * s;
        if (page == Page.TIME) time(a, margin, y, width, bottom);
        else tree(a, margin, y, width, bottom);
    }

    private void simulate(boolean on) {
        reset = on;
        made = 0;
        edits++;
    }

    private static String name(Build b, int i) { return b.name.isEmpty() ? "Build " + (i + 1) : b.name; }

    private boolean low(Plan p) { return state.tier > 0 && p.tier() > state.tier; }

    private String head(Answer a) {
        if (a == null || a.plan().each().isEmpty()) return build() == null || build().want.isEmpty() ? t("Plano de HOTM", "HOTM plan") : t("Build completa", "Build complete");
        if (!a.plan().paid()) return Double.isNaN(a.time().hours()) ? t("Falta pó", "Powder missing") : t("Faltam ", "") + HotmKeeper.time(a.time().hours()) + t("", " to go");
        if (low(a.plan())) return t("Falta o tier ", "Needs tier ") + a.plan().tier();
        int n = a.plan().short_();
        if (n > 0) return n == 1 ? t("Falta 1 token", "1 token missing") : t("Faltam " + n + " tokens", n + " tokens missing");
        return t("Já dá para comprar", "You can buy it now");
    }

    // ---- peças

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    private void dim(String text, float x, float base, float width) { ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(text, width), x, base, Colors.argb(1, Colors.DIM)); }

    private float say(String text, float x, float y, float width, int color) {
        Type body = Style.DETAIL.at(s);
        for (String l : body.wrap(text, width)) {
            ink.text(body, l, x, y, Colors.argb(1, color));
            y += 21 * s;
        }
        return y;
    }

    private void rule(float x, float y, float width) { ink.rect(x, y, width, line(), Colors.argb(0.1, Colors.WHITE)); }

    private void end(float x, float from, float width, float bottom, float content) {
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    // ---- a árvore

    private void tree(Answer a, float x, float y, float width, float bottom) {
        List<Perk> all = List.copyOf(HotmKeeper.TREE.perks().values());
        float cellH = Math.min(74 * s, (bottom - y) / 10);
        float cellW = Math.min(112 * s, width * 0.52F / 7);
        float size = Math.min(cellH * 0.74F, cellW * 0.8F);
        Build b = build();
        Plan p = a == null ? null : a.plan();
        Map<Long, Perk> at = new HashMap<>();
        for (Perk one : all) at.put(one.tier() * 100L + one.x(), one);
        for (Perk one : all) {
            float cx = x + cellW * (one.x() + 0.5F);
            float cy = y + cellH * (10 - one.tier() + 0.5F);
            Perk side = at.get(one.tier() * 100L + one.x() + 1);
            Perk above = at.get(one.tier() * 100L + 100 + one.x());
            if (side != null) ink.rect(cx + size / 2, cy, cellW - size, line(), Colors.argb(lit(one, p) && lit(side, p) ? 0.7 : 0.14, Colors.WHITE));
            if (above != null) ink.rect(cx, cy - cellH + size / 2, line(), cellH - size, Colors.argb(lit(one, p) && lit(above, p) ? 0.7 : 0.14, Colors.WHITE));
        }
        for (Perk one : all) {
            float left = x + cellW * (one.x() + 0.5F) - size / 2;
            float up = y + cellH * (10 - one.tier() + 0.5F) - size / 2;
            int now = level(one);
            Integer want = b == null ? null : b.want.get(one.name());
            boolean link = p != null && p.path().contains(one.name());
            boolean over = spot("perk:" + one.name(), left, up, size, size, () -> {
                perk = one.name();
                input = null;
                typing = null;
                scroll = scrollTo = 0;
            });
            boolean todo = want != null && want > now;
            float round = 6 * s;
            if (todo) ink.round(left, up, size, size, round, Kit.VIOLET);
            else ink.ring(left, up, size, size, round, link ? Math.max(2, line() * 2) : line(), Colors.argb(over ? 1 : link ? 0.9 : want != null ? 0.9 : now > 0 ? 0.5 : 0.18, want != null ? Colors.READY : Colors.WHITE));
            if (one.name().equals(perk)) ink.ring(left - 4 * s, up - 4 * s, size + 8 * s, size + 8 * s, round + 4 * s, line(), 0xFFFFFFFF);
            String text = todo ? "" + want : link ? "+1" : now > 0 ? "" + now : "";
            Type type = Style.LABEL.at(s);
            ink.text(type, text, left + (size - type.width(text)) / 2, up + size / 2 + 4.6F * s, todo ? Kit.TEXT : Colors.argb(1, want != null ? Colors.READY : now > 0 || link ? Colors.WHITE : Colors.DIM));
            if (over) tip(List.of(one.name(), t("Agora ", "Now ") + now + t(" de ", " of ") + one.max(), want != null ? t("Na build: ", "In the build: ") + want : link ? t("Precisa abrir para ligar a build", "Has to be opened to link the build") : t("Clique para ver", "Click to see it")));
        }
        float gap = 40 * s;
        side(a, x + cellW * 7 + gap, y, width - cellW * 7 - gap, bottom);
    }

    /** Já aberto, na build ou no caminho dela. */
    private boolean lit(Perk one, Plan p) {
        Build b = build();
        return level(one) > 0 || b != null && b.want.containsKey(one.name()) || p != null && p.path().contains(one.name());
    }

    private int level(Perk p) { return reset && !p.name().equals(Hotm.CORE) ? 0 : state.level.getOrDefault(p.name(), 0); }

    private void aim(Perk p, int level) {
        int to = Hotm.clamp(HotmKeeper.TREE, p.name(), level);
        change(b -> {
            if (b.builds.isEmpty()) {
                b.builds.add(new Build());
                b.pinned = chosen = 0;
            }
            Map<String, Integer> want = b.builds.get(chosen).want;
            if (to == 0) want.remove(p.name());
            else want.put(p.name(), to);
        });
    }

    private void side(Answer a, float x, float y, float width, float bottom) {
        float from = y;
        window(from, bottom);
        y -= scroll;
        Perk p = HotmKeeper.TREE.perks().get(perk);
        if (p == null) {
            y = say(state.when == 0 ? t("Abra o Heart of the Mountain no jogo uma vez para o mod ler seus níveis. Dá para montar a build antes disso: o que não foi visto conta como zero.",
                    "Open the Heart of the Mountain in game once so the mod can read your levels. You can plan before that: whatever was not seen counts as zero.")
                    : t("Clique em um perk para escolher o nível que você quer.", "Click a perk to choose the level you want."), x, y + 16 * s, width, Colors.DIM) + 10 * s;
        } else y = chosen(p, a, x, y + 18 * s, width) + 14 * s;
        if (a != null && !a.plan().each().isEmpty()) y = needs(a, x, y, width);
        end(x, from, width, bottom, y + scroll - from + 10 * s);
    }

    private float chosen(Perk p, Answer a, float x, float y, float width) {
        ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(p.name(), width), x, y, 0xFFFFFFFF);
        int now = level(p);
        Build b = build();
        int want = b == null ? 0 : b.want.getOrDefault(p.name(), 0);
        String kind = p.name().equals(Hotm.CORE) ? "" : p.type().isEmpty() ? t(", só token", ", token only") : ", " + p.type();
        String state = !this.state.level.containsKey(p.name()) ? t(", ainda não visto no menu", ", not seen in the menu yet") : now == 0 ? t(", bloqueado", ", locked") : this.state.off.contains(p.name()) ? t(", desligado", ", turned off") : "";
        dim("Tier " + p.tier() + kind + t(", nível ", ", level ") + now + t(" de ", " of ") + p.max() + state, x, y + 21 * s, width);
        y += 38 * s;
        if (p.max() == 1) {
            String put = want > 0 ? t("Tirar da build", "Remove from build") : t("Pôr na build", "Add to build");
            pill("set", put, x, y, pillWidth(put), 30 * s, want > 0, () -> aim(p, want > 0 ? 0 : 1));
            y += 44 * s;
        } else {
            float at = x;
            IntConsumer to = n -> aim(p, n);
            for (int step : new int[] {-10, -1}) at = step("" + step, at, y, () -> to.accept(Math.max(0, Math.max(want, 0) + step)));
            field("target", want == 0 ? "" : "" + want, t("nível", "level"), at + 6 * s, y - 3 * s, 64 * s, 3, text -> {
                if (text.isBlank()) return;
                try {
                    to.accept(Integer.parseInt(text.strip()));
                } catch (NumberFormatException e) {
                    // não era um número: a build fica como estava
                }
            });
            at += 82 * s;
            int start = want == 0 ? now : want;
            for (int step : new int[] {1, 10}) at = step("+" + step, at, y, () -> to.accept(start + step));
            String most = t("Máximo", "Max");
            if (at + pillWidth(most) > x + width) {
                at = x;
                y += 38 * s;
            }
            pill("max", most, at, y, pillWidth(most), 30 * s, want == p.max(), () -> to.accept(p.max()));
            y += 50 * s;
            if (want > 0) {
                y += 6 * s;
                word("drop", t("Tirar da build", "Remove from build"), x + 8 * s, y, false, () -> to.accept(0));
                y += 22 * s;
            }
        }
        Long cost = a == null ? null : a.plan().each().get(p.name());
        if (want > 0 && cost == null) y = say(t("Você já tem esse nível.", "You already have this level."), x, y + 6 * s, width, Colors.READY);
        else if (cost != null) {
            String pay = (cost > 0 ? Words.whole(cost) + t(" de pó", " powder") : "") + (now == 0 && !p.name().equals(Hotm.CORE) ? (cost > 0 ? t(" e ", " and ") : "") + "1 token" : "");
            y = say(t("Custa ", "Costs ") + pay, x, y + 6 * s, width, Colors.WHITE);
        }
        if (this.state.odd.containsKey(p.name())) y = say(t("O menu mostra outro preço para o próximo nível, e vale o do menu.", "The menu shows another price for the next level, and the menu wins."), x, y, width, Colors.DIM);
        return y;
    }

    private float step(String text, float x, float y, Runnable run) {
        pill("step:" + text, text, x, y, 44 * s, 30 * s, false, run);
        return x + 52 * s;
    }

    private float needs(Answer a, float x, float y, float width) {
        Plan p = a.plan();
        Type small = Style.LABEL.at(s);
        Type number = Style.VALUE.at(s);
        float each = Math.min(110 * s, width / 4);
        y += 12 * s;
        float end = x + width;
        ink.text(small, t("Pó", "Powder"), x, y, Colors.argb(1, Colors.DIM));
        right(small, t("Custa", "Costs"), end - 2 * each, y, Colors.DIM);
        right(small, t("Livre", "Free"), end - each, y, Colors.DIM);
        right(small, t("Falta", "Missing"), end, y, Colors.DIM);
        y += 10 * s;
        for (String type : Hotm.TYPES) {
            if (!p.cost().containsKey(type)) continue;
            long lacks = p.missing().get(type);
            rule(x, y, width);
            y += 24 * s;
            ink.text(number, number.fit(type, width - 3 * each), x, y, 0xFFFFFFFF);
            right(number, SkyTime.number(p.cost().get(type)), end - 2 * each, y, Colors.WHITE);
            right(number, p.have().containsKey(type) ? SkyTime.number(p.have().get(type)) : "?", end - each, y, Colors.WHITE);
            right(number, lacks == 0 ? t("nada", "none") : SkyTime.number(lacks), end, y, lacks == 0 ? Colors.READY : Colors.DANGER);
            y += 11 * s;
        }
        rule(x, y, width);
        y += 24 * s;
        ink.text(number, "Tokens", x, y, 0xFFFFFFFF);
        right(number, "" + p.tokens(), end - 2 * each, y, Colors.WHITE);
        right(number, p.spare() < 0 ? "?" : "" + p.spare(), end - each, y, Colors.WHITE);
        right(number, p.short_() == 0 ? p.spare() < 0 && p.tokens() > 0 ? "?" : t("nada", "none") : "" + p.short_(), end, y, p.short_() > 0 ? Colors.DANGER : p.spare() < 0 && p.tokens() > 0 ? Colors.DIM : Colors.READY);
        y += 30 * s;
        if (low(p)) y = say(t("A build pede o tier " + p.tier() + " e você está no " + state.tier + ". Isso vem com XP de HOTM, não com pó.", "The build needs tier " + p.tier() + " and you are at " + state.tier + ". That takes HOTM XP, not powder."), x, y, width, Colors.DANGER);
        if (!a.next().isEmpty()) y = say(t("Próximo: ", "Next: ") + a.next(), x, y, width, Colors.WHITE);
        if (!p.path().isEmpty()) y = say(t("No caminho: ", "On the way: ") + String.join(", ", p.path()) + ".", x, y, width, Colors.DIM);
        if (!p.exact()) y = say(t("É o melhor caminho encontrado; pode existir um com menos tokens.", "The best path found; one with fewer tokens may exist."), x, y, width, Colors.DIM);
        if (!p.unseen().isEmpty() && state.when > 0) y = say(t("Níveis não vistos no menu contam como zero: ", "Levels not seen in the menu count as zero: ") + String.join(", ", p.unseen()) + ".", x, y, width, Colors.DIM);
        if (reset) y = say(t("Só uma simulação. O Core of the Mountain e os tiers ficam; o pó gasto no Core não volta.", "Only a simulation. Core of the Mountain and the tiers stay; powder spent on the Core does not come back."), x, y, width, Colors.DIM);
        return y;
    }

    // ---- o prazo

    private void time(Answer a, float x, float y, float width, float bottom) {
        float from = y;
        window(from, bottom);
        y += 14 * s - scroll;
        List<Method> methods = HotmKeeper.methods();
        if (a != null && !a.plan().each().isEmpty() && !a.plan().paid()) {
            Hotm.Plan p = a.plan();
            if (Double.isNaN(a.time().hours())) y = say(t("O mod ainda não viu você ganhar todos os pós que faltam. Minere alguns minutos com a lista Powders ligada no Tab e o prazo aparece.",
                    "The mod has not yet seen you earn every powder that is missing. Mine for a few minutes with the Powders widget on in the Tab list and the time shows up."), x, y, Math.min(width, 760 * s), Colors.DIM) + 8 * s;
            else {
                if (!Double.isNaN(a.quick()) && !Double.isNaN(a.slow())) y = say(t("Entre ", "Between ") + HotmKeeper.time(a.quick()) + t(" e ", " and ") + HotmKeeper.time(a.slow()) + t(", pela sua melhor e pior sessão.", ", from your best and worst session."), x, y, width, Colors.DIM);
                if (a.time().each().size() > 1) y = say(t("O mais rápido divide assim:", "The quickest split is:"), x, y, width, Colors.DIM);
                y += 8 * s;
                for (var e : a.time().each().entrySet()) {
                    ink.text(Style.ROW.at(s), MineProfit.name(e.getKey()), x, y + 14 * s, 0xFFFFFFFF);
                    right(Style.VALUE.at(s), HotmKeeper.time(e.getValue()), x + width, y + 14 * s, Colors.WHITE);
                    bar(x, y + 26 * s, width, (float) (e.getValue() / a.time().hours()), Colors.WHITE, 0.9);
                    y += 48 * s;
                }
            }
            y += 6 * s;
            float at = x;
            for (String type : Hotm.TYPES) {
                long n = p.missing().getOrDefault(type, 0L);
                if (n > 0) at = fact(t("Falta de ", "Missing ") + type, Words.whole(n), at, y);
            }
            y += 62 * s;
        }
        ink.text(Style.ROW.at(s), t("Seu ritmo", "Your pace"), x, y, 0xFFFFFFFF);
        y += 12 * s;
        if (methods.isEmpty()) y = say(t("Medindo ritmo. São precisos três minutos minerando no mesmo lugar.", "Measuring pace. It takes three minutes mining in the same place."), x, y + 16 * s, width, Colors.DIM);
        for (Method m : methods) {
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(MineProfit.name(m.place()), width * 0.4F), x, y + 24 * s, 0xFFFFFFFF);
            dim(SkyTime.span(m.time()) + t(" medidos em ", " measured in ") + (m.sessions() == 1 ? t("1 sessão", "1 session") : m.sessions() + t(" sessões", " sessions")), x, y + 43 * s, width * 0.5F);
            StringBuilder line = new StringBuilder();
            m.hour().forEach((k, v) -> line.append(line.isEmpty() ? "" : ", ").append(k).append(' ').append(SkyTime.number(v)));
            right(Style.VALUE.at(s), line + t(" por hora", " per hour"), x + width, y + 24 * s, Colors.WHITE);
            Double alone = a == null ? null : a.alone().get(m.place());
            if (alone != null && !a.plan().paid()) right(Style.DETAIL.at(s), Double.isNaN(alone) ? t("sozinho não dá todos os pós", "does not give every powder alone") : t("só aqui, ", "only here, ") + HotmKeeper.time(alone), x + width, y + 43 * s, Colors.DIM);
            y += 58 * s;
            rule(x, y - line(), width);
        }
        y += 22 * s;
        y = say(t("Eventos de pó em dobro, bônus diários, pausas e a devolução de um reset ficam fora do ritmo.", "Double powder events, daily bonuses, breaks and reset refunds are left out of the pace."), x, y, width, Colors.DIM);
        if (a != null && !a.others().isEmpty()) {
            y += 18 * s;
            ink.text(Style.ROW.at(s), t("Outros caminhos na árvore", "Other paths in the tree"), x, y, 0xFFFFFFFF);
            y += 24 * s;
            for (List<String> way : a.others()) y = say(String.join(", ", way), x, y, width, Colors.DIM) + 4 * s;
        }
        end(x, from, width, bottom, y + scroll - from);
    }

    private float fact(String label, String value, float x, float y) {
        Type small = Style.LABEL.at(s);
        Type number = Style.ROW.at(s);
        ink.text(small, label, x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x, y + 25 * s, 0xFFFFFFFF);
        return x + Math.max(small.width(label), number.width(value)) + 36 * s;
    }

    // ---- as builds, lado a lado

    private void builds(Style big, float x, float base, float y, float width, float bottom) {
        title(big, t("Suas builds", "Your builds"), x, base, Colors.WHITE);
        float from = y;
        window(from, bottom);
        y += 8 * s - scroll;
        List<Build> all = List.copyOf(book().builds);
        if (all.isEmpty()) y = say(t("Crie uma build, clique nos perks da árvore e compare quantas quiser aqui.", "Create a build, click the perks in the tree and compare them here."), x, y + 12 * s, width, Colors.DIM) + 10 * s;
        for (int i = 0; i < all.size(); i++) {
            int at = i;
            Build b = all.get(i);
            Answer a = i < answers.size() ? answers.get(i) : null;
            boolean main = book().pinned == i;
            field("name:" + i, name(b, i), "Build " + (i + 1), x, y, Math.min(280 * s, width * 0.4F), 24, text -> {
                if (ended) return;
                ended = true; // o campo pode terminar duas vezes: por Enter e por perder o foco
                change(k -> b.name = text.strip());
            });
            if (input == null) ended = false;
            float to = x + width;
            String drop = doomed == i ? t("Apagar mesmo", "Really delete") : t("Apagar", "Delete");
            to -= pillWidth(drop);
            pill("delete:" + i, drop, to, y + 4 * s, pillWidth(drop), 28 * s, doomed == i, () -> {
                if (doomed != at) {
                    doomed = at;
                    return;
                }
                doomed = -1;
                change(k -> {
                    k.builds.remove(at);
                    if (k.pinned == at) k.pinned = k.builds.isEmpty() ? -1 : 0;
                    else if (k.pinned > at) k.pinned--;
                });
                answers = List.of();
            });
            to -= 10 * s;
            String pin = main ? t("Na tela", "On screen") : t("Mostrar na tela", "Show on screen");
            to -= pillWidth(pin);
            pill("pin:" + i, pin, to, y + 4 * s, pillWidth(pin), 28 * s, main, () -> change(k -> k.pinned = main ? -1 : at));
            to -= 10 * s;
            String open = t("Abrir", "Open");
            to -= pillWidth(open);
            pill("open:" + i, open, to, y + 4 * s, pillWidth(open), 28 * s, false, () -> {
                chosen = at;
                go(Page.TREE);
            });
            y += 62 * s;
            if (a != null) {
                float f = x;
                for (String type : Hotm.TYPES) f = fact(t("Falta de ", "Missing ") + type, SkyTime.number(a.plan().missing().getOrDefault(type, 0L)), f, y);
                if (f + 260 * s > x + width) {
                    f = x;
                    y += 54 * s;
                }
                f = fact("Tokens", a.plan().short_() == 0 ? t("bastam", "enough") : t("faltam ", "") + a.plan().short_() + t("", " missing"), f, y);
                f = fact("Tier", low(a.plan()) ? t("falta o ", "needs ") + a.plan().tier() : t("alcançado", "reached"), f, y);
                fact(t("Tempo", "Time"), a.plan().paid() ? t("nenhum", "none") : Double.isNaN(a.time().hours()) ? t("sem ritmo ainda", "no pace yet") : HotmKeeper.time(a.time().hours()), f, y);
                y += 40 * s;
            }
            rule(x, y, width);
            y += 20 * s;
        }
        if (all.size() < MOST) {
            String add = t("Nova build", "New build");
            pill("new", add, x, y, pillWidth(add), 32 * s, false, () -> add(new Build()));
            Build now = build();
            if (now != null) {
                String copy = t("Copiar ", "Copy ") + name(now, chosen);
                pill("copy", copy, x + pillWidth(add) + 12 * s, y, pillWidth(copy), 32 * s, false, () -> {
                    Build c = HotmKeeper.copy(now);
                    c.name = "";
                    add(c);
                });
            }
            y += 44 * s;
        }
        end(x, from, width, bottom, y + scroll - from);
    }

    private void add(Build b) {
        change(k -> {
            k.builds.add(b);
            if (k.pinned < 0) k.pinned = 0;
            chosen = k.builds.size() - 1;
        });
        go(Page.TREE);
    }
}
