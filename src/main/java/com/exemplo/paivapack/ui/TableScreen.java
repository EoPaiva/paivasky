package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Superpairs.Book;
import com.exemplo.paivapack.core.Superpairs.End;
import com.exemplo.paivapack.core.Superpairs.Report;
import com.exemplo.paivapack.core.Superpairs.Round;
import com.exemplo.paivapack.core.Superpairs.Streak;
import com.exemplo.paivapack.core.Superpairs.View;
import com.exemplo.paivapack.inventory.TableLog;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A seca de ultrarraros da Experimentation Table: a de agora, as que acabaram e cada rodada. */
public final class TableScreen extends InkScreen {
    private enum Page { NOW, ROUNDS }

    private static final float ROW = 54;
    /** O segundo clique, que confirma, tem este tempo. */
    private static final long SURE = 5000;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

    private Page page = Page.NOW;
    private String stake = "";
    private String target = "";
    private long asked;
    private Report report;
    private int made = -1;

    public TableScreen() { super("PaivaSky", null); }

    private void go(Runnable change) {
        change.run();
        input = null;
        typing = null;
        made = -1;
        enter();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float at = w - margin;
        for (Page p : List.of(Page.ROUNDS, Page.NOW)) {
            String name = p == Page.NOW ? t("A seca", "The drought") : t("Rodadas", "Rounds");
            at -= pillWidth(name);
            pill("page:" + p.name().toLowerCase(Locale.ROOT), name, at, top - 20 * s, pillWidth(name), 28 * s, page == p, () -> go(() -> page = p));
            at -= 10 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        float width = w - 2 * margin;
        if (!TableLog.BOOK.ready()) {
            title(big, t("Lendo as suas rodadas", "Reading your rounds"), margin, base, Colors.WHITE);
            return;
        }
        if (report == null || made != TableLog.BOOK.changes()) {
            made = TableLog.BOOK.changes();
            report = TableLog.report(new View(stake, target));
        }
        Streak n = report.now();
        title(big, big.at(s).fit(page == Page.ROUNDS ? t("Suas rodadas", "Your rounds") : head(n), width), margin, base, n.misses() == 0 && report.got() != null && page == Page.NOW ? Colors.READY : Colors.WHITE);
        float y = filters(margin, base + (tall ? 44 : 24) * s, width);
        if (page == Page.NOW) now(margin, y, width, bottom);
        else rounds(margin, y, width, bottom);
    }

    private String head(Streak n) {
        String what = target.isEmpty() ? t("ultrarraro", "ultra-rare") : target;
        if (n.misses() == 0 && report.got() != null) return t("Saiu na última rodada", "It came on the last round");
        if (n.misses() == 0) return t("Nenhuma rodada contada", "No rounds counted yet");
        return n.misses() + (n.misses() == 1 ? t(" rodada sem ", " round without ") : t(" rodadas sem ", " rounds without ")) + what;
    }

    // ---- peças

    private void right(Style style, String text, float end, float base, int color) { ink.text(style.at(s), text, end - style.at(s).width(text), base, Colors.argb(1, color)); }

    private void dim(String text, float x, float base, float width) { ink.text(Style.DETAIL.at(s), Style.DETAIL.at(s).fit(text, width), x, base, Colors.argb(1, Colors.DIM)); }

    private void rule(float x, float y, float width) { ink.rect(x, y, width, line(), Colors.argb(0.1, Colors.WHITE)); }

    private float story(String text, float x, float y, float width) {
        for (String l : Style.BODY.at(s).wrap(text, Math.min(width, 680 * s))) {
            ink.text(Style.BODY.at(s), l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        return y;
    }

    private static String when(long at) { return Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DAY); }

    private static String xp(long xp, int known, int all) { return known == 0 && all > 0 ? "?" : SkyTime.number(xp); }

    private float filters(float x, float y, float width) {
        float at = x;
        for (String one : Stream.concat(Stream.of(""), TableLog.RULES.stakes().stream()).toList()) {
            String name = one.isEmpty() ? t("Todas as dificuldades", "Every difficulty") : one;
            if (at > x && at + Style.BODY.at(s).width(name) > x + width) {
                at = x;
                y += 26 * s;
            }
            at = word("stake:" + one, name, at, y, stake.equals(one), () -> go(() -> stake = one)) + 24 * s;
        }
        y += 14 * s;
        field("target", "", target.isEmpty() ? t("Só um raro: digite o nome", "Just one of them: type its name") : target, x, y, Math.min(width, 320 * s), 40, text -> {
            List<String> found = found(text);
            if (found.size() == 1) go(() -> target = found.getFirst());
        });
        String typedNow = "target".equals(typing) && input != null ? input.text() : "";
        at = x + Math.min(width, 320 * s) + 24 * s;
        float line = y + 24 * s;
        if (!target.isEmpty()) at = word("any", t("Voltar a todos", "Back to all of them"), at, line, false, () -> go(() -> target = "")) + 20 * s;
        String pick = TableLog.BOOK.get().pick;
        List<String> names = !typedNow.isBlank() ? found(typedNow) : pick.isEmpty() || pick.equals(target) || found(pick).isEmpty() ? List.of() : List.of(pick);
        for (String n : names) {
            if (at + Style.BODY.at(s).width(n) > x + width) break;
            at = word("pick:" + n, n, at, line, false, () -> go(() -> target = n)) + 20 * s;
        }
        return y + 56 * s;
    }

    private static List<String> found(String text) {
        String want = text.strip().toLowerCase(Locale.ROOT);
        if (want.isEmpty()) return List.of();
        return Stream.concat(TableLog.RULES.ultra().stream(), TableLog.RULES.other().stream()).filter(n -> n.toLowerCase(Locale.ROOT).contains(want)).limit(6).toList();
    }

    // ---- agora

    private void now(float x, float y, float width, float bottom) {
        Streak n = report.now();
        Book b = TableLog.BOOK.get();
        float from = y;
        window(from, bottom);
        y -= scroll;
        if (report.attempts() == 0) {
            y = story(t("Jogue o Superpairs em Supreme, Transcendent ou Metaphysical e o mod começa a contar: as rodadas, o XP de Enchanting e quando um ultrarraro apareceu ou veio de verdade. Chronomatron e Ultrasequencer não contam.",
                    "Play Superpairs on Supreme, Transcendent or Metaphysical and the mod starts counting: the rounds, the Enchanting XP, and when an ultra-rare showed up or really came. Chronomatron and Ultrasequencer do not count."), x, y + 14 * s, width);
        } else {
            List<String[]> facts = new ArrayList<>();
            facts.add(new String[] {t("XP nessas rodadas", "XP in those rounds"), xp(n.xp(), n.known(), n.misses())});
            facts.add(new String[] {t("Sem ver nenhum", "Without seeing one"), n.unseen() + (n.unseen() == 1 ? t(" rodada", " round") : t(" rodadas", " rounds"))});
            facts.add(new String[] {t("Maior seca", "Longest drought"), "" + report.mostMisses()});
            facts.add(new String[] {t("Seca com mais XP", "Drought with most XP"), SkyTime.number(report.mostXp())});
            facts.add(new String[] {t("Rodadas ao todo", "Rounds in total"), report.attempts() + ", " + xp(report.xp(), report.known(), report.attempts()) + " XP"});
            y = facts(facts, x, y + 14 * s, width);
            String cover = TableLog.cover(n.known(), n.misses());
            if (!cover.isEmpty()) {
                dim(cover + t(": nas outras o jogo não mostrou.", ": the game did not show the others."), x, y, width);
                y += 22 * s;
            }
            if (n.gaps() > 0) {
                dim(n.gaps() == 1 ? t("Uma rodada acabou sem o mod ver o resultado; ela não conta como falha.", "One round ended without the mod seeing the result; it does not count as a miss.")
                        : n.gaps() + t(" rodadas acabaram sem o mod ver o resultado; não contam como falha.", " rounds ended without the mod seeing the result; they do not count as misses."), x, y, width);
                y += 22 * s;
            }
            if (n.before() > 0) {
                dim(t("Antes de uma rodada em que ele pode ter saído, eram ", "Before a round where it may have come, there were ") + n.before() + t(" sem obter.", " without it."), x, y, width);
                y += 22 * s;
            }
            y = last(t("Último visto", "Last seen"), report.seen(), false, x, y + 8 * s, width);
            y = last(t("Último obtido", "Last obtained"), report.got(), true, x, y, width);
        }
        if (b.needed > 0) {
            y += 16 * s;
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(t("RNG Meter: ", "RNG Meter: ") + b.pick, width - 260 * s), x, y + 14 * s, Colors.argb(1, Colors.WHITE));
            right(Style.VALUE, SkyTime.number(b.stored) + t(" de ", " of ") + SkyTime.number(b.needed), x + width, y + 14 * s, b.stored >= b.needed ? Colors.READY : Colors.WHITE);
            bar(x, y + 28 * s, width, (float) Math.clamp(b.stored / b.needed, 0, 1), Colors.WHITE, 0.9);
            dim(b.stored >= b.needed ? t("Cheio: o jogo garante esse item na próxima rodada.", "Full: the game guarantees that item next round.") : t("Como o menu da mesa mostrou em ", "As the table menu showed on ") + when(b.metered), x, y + 50 * s, width);
            y += 64 * s;
        }
        if (!report.ends().isEmpty()) {
            y += 22 * s;
            ink.text(Style.ROW.at(s), t("Secas que acabaram", "Droughts that ended"), x, y, Colors.argb(1, Colors.WHITE));
            y += 12 * s;
            for (End e : report.ends().reversed()) {
                if (y + ROW * s >= from && y <= bottom) {
                    ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(String.join(", ", e.round().got), width - 300 * s), x, y + 24 * s, Colors.argb(1, Colors.WHITE));
                    dim(when(e.round().start) + ", " + e.round().stake + (e.sure() ? t(", garantido pelo RNG Meter", ", guaranteed by the RNG Meter") : ""), x, y + 42 * s, width - 300 * s);
                    right(Style.VALUE, t("na ", "on round ") + (e.misses() + 1) + t("ª rodada", ""), x + width, y + 24 * s, Colors.WHITE);
                    right(Style.DETAIL, xp(e.xp(), e.known(), e.misses()) + t(" XP antes dele", " XP before it"), x + width, y + 42 * s, Colors.DIM);
                    rule(x, y + ROW * s - line(), width);
                }
                y += ROW * s;
            }
        }
        if (report.attempts() > 0 && stake.isEmpty() && target.isEmpty()) {
            y += 22 * s;
            boolean sure = System.currentTimeMillis() - asked < SURE;
            String name = sure ? t("Clique de novo para recomeçar", "Click again to start over") : t("Recomeçar a contagem", "Start the count over");
            pill("reset", name, x, y, pillWidth(name), 32 * s, sure, () -> {
                if (System.currentTimeMillis() - asked < SURE) {
                    asked = 0;
                    TableLog.reset();
                } else asked = System.currentTimeMillis();
            });
            dim(t("As rodadas e os recordes continuam guardados.", "Your rounds and records are kept."), x + pillWidth(name) + 18 * s, y + 21 * s, width - pillWidth(name) - 18 * s);
            y += 40 * s;
        }
        end(x, from, width, bottom, y + scroll - from + 10 * s);
    }

    private float last(String label, Round r, boolean got, float x, float y, float width) {
        Set<String> names = r == null ? Set.of() : got ? r.got : r.seen;
        ink.text(Style.ROW.at(s), label, x, y + 22 * s, Colors.argb(1, Colors.DIM));
        String name = r == null ? t("nenhum ainda", "none yet") : String.join(", ", names) + ", " + when(r.start);
        Type value = Style.VALUE.at(s);
        String fit = value.fit(name, width - Style.ROW.at(s).width(label) - 30 * s);
        ink.text(value, fit, x + width - value.width(fit), y + 22 * s, Colors.argb(1, r == null ? Colors.DIM : got ? Colors.READY : Colors.WHITE));
        rule(x, y + 38 * s - line(), width);
        return y + 38 * s;
    }

    private float facts(List<String[]> all, float x, float y, float width) {
        Type small = Style.LABEL.at(s);
        Type number = Style.ROW.at(s);
        float at = x;
        for (String[] f : all) {
            float need = Math.max(small.width(f[0]), number.width(f[1]));
            if (at > x && at + need > x + width) {
                at = x;
                y += 54 * s;
            }
            ink.text(small, f[0], at, y, Colors.argb(1, Colors.DIM));
            ink.text(number, f[1], at, y + 25 * s, Colors.argb(1, Colors.WHITE));
            at += need + 36 * s;
        }
        return y + 54 * s;
    }

    private void end(float x, float from, float width, float bottom, float content) {
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    // ---- cada rodada

    private void rounds(float x, float from, float width, float bottom) {
        List<Round> all = TableLog.BOOK.get().rounds.stream().filter(r -> stake.isEmpty() || r.stake.equals(stake)).filter(r -> target.isEmpty() || r.seen.contains(target)).toList().reversed();
        if (all.isEmpty()) {
            furthest = 0;
            story(t("Nenhuma rodada guardada com esse filtro.", "No rounds kept with this filter."), x, from + 14 * s, width);
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += ROW * s) {
            if (y + ROW * s < from || y > bottom) continue;
            Round r = all.get(i);
            ink.fade(arrive(i));
            String what = !r.got.isEmpty() ? String.join(", ", r.got) : !r.done ? r.lost ? t("Resultado não visto", "Result not seen") : t("Em jogo", "Being played")
                    : r.seen.isEmpty() ? t("Nenhum raro à vista", "No rare in sight") : t("Visto, não obtido: ", "Seen, not obtained: ") + String.join(", ", r.seen);
            ink.text(Style.ROW.at(s), Style.ROW.at(s).fit(what, width - 200 * s), x, y + 24 * s, Colors.argb(1, r.got.isEmpty() ? Colors.WHITE : Colors.READY));
            dim(when(r.start) + ", " + r.stake + (TableLog.RULES.stakes().contains(r.stake) ? "" : t(", não conta: não dá ultrarraro", ", does not count: gives no ultra-rares")), x, y + 42 * s, width - 200 * s);
            right(Style.VALUE, r.xp < 0 ? t("XP não visto", "XP not seen") : SkyTime.number(r.xp) + " XP", x + width, y + 33 * s, r.xp < 0 ? Colors.DIM : Colors.WHITE);
            rule(x, y + ROW * s - line(), width);
            ink.fade(1);
        }
        end(x, from, width, bottom, all.size() * ROW * s);
    }
}
