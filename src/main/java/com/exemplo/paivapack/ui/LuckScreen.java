package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DropList;
import com.exemplo.paivapack.core.LuckBook;
import com.exemplo.paivapack.core.LuckBook.Look;
import com.exemplo.paivapack.core.LuckBook.Streak;
import com.exemplo.paivapack.core.LuckBook.Target;
import com.exemplo.paivapack.core.LuckRules;
import com.exemplo.paivapack.core.LuckRules.Chance;
import com.exemplo.paivapack.core.Odds;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.LuckKeeper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** A sorte do jogador: os itens que ele acompanha, a seca de cada um, a chance de verdade e um simulador à parte. */
public final class LuckScreen extends InkScreen {
    private enum Page { TARGETS, DETAIL, SIMULATE }

    private enum Period { ALL, MONTH, YEAR }

    private record Fact(String name, String value, int color) { }

    private static final float ROW = 66;
    private static final int FOUND = 14;
    /** Com menos do que isto a taxa pessoal ainda não diz nada. */
    private static final int FEW = 100;
    private static final List<String> FAMILIES = List.of("", "slayer", "chest", "fish", "shaft");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Page page = Page.TARGETS;
    private Period period = Period.ALL;
    private String family = "";
    private boolean natural;
    private boolean archived;
    private String query = "";
    private Target open;
    private boolean sure;
    private int read = -1;
    private final Map<Target, Look> looks = new HashMap<>();
    private List<String> found = List.of();
    private final Map<String, ItemStack> icons = new HashMap<>();

    public LuckScreen() { super("PaivaSky", null); }

    private static LuckBook book() { return LuckKeeper.book(); }

    private long from() {
        return switch (period) {
            case ALL -> 0;
            case MONTH -> System.currentTimeMillis() - 30 * 86_400_000L;
            case YEAR -> LocalDate.now().withDayOfYear(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        };
    }

    private Look look(Target t) { return looks.computeIfAbsent(t, one -> book().look(one, from(), natural)); }

    /** As contas são refeitas só quando algo muda, não a cada quadro. */
    private void redo() { read = -1; }

    private void changed() {
        LuckKeeper.save();
        redo();
    }

    private void go(Page next, Target target) {
        page = next;
        open = target;
        sure = false;
        input = null;
        enter();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (read != LuckKeeper.changes()) {
            read = LuckKeeper.changes();
            looks.clear();
            if (open != null && !book().targets().contains(open)) go(Page.TARGETS, null); // outro perfil
        }
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String simulate = t("Simular", "Simulate");
        String mine = t("Meus alvos", "My targets");
        float at = w - margin - pillWidth(simulate);
        pill("page:simulate", simulate, at, top - 20 * s, pillWidth(simulate), 28 * s, page == Page.SIMULATE, () -> go(Page.SIMULATE, null));
        at -= pillWidth(mine) + 10 * s;
        pill("page:targets", mine, at, top - 20 * s, pillWidth(mine), 28 * s, page != Page.SIMULATE, () -> go(Page.TARGETS, null));
        float base = top + (tall ? 88 : 46) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        if (!LuckKeeper.ready()) {
            title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Lendo as suas chances", "Reading your chances"), margin, base, Colors.WHITE);
            return;
        }
        switch (page) {
            case TARGETS -> targets(margin, base, w - 2 * margin, bottom, tall);
            case DETAIL -> detail(margin, base, w - 2 * margin, bottom, tall, wide);
            case SIMULATE -> simulate(margin, base, w - 2 * margin, bottom, tall, wide);
        }
    }

    // ---- os alvos

    private boolean shown(Target t) { return t.archived == archived && (family.isEmpty() || t.pools.stream().anyMatch(p -> of(p, family))); }

    private static boolean of(String pool, String family) { return pool.startsWith(family) || family.equals("shaft") && pool.startsWith("corpse"); }

    private static String familyName(String family) {
        return switch (family) {
            case "slayer" -> "Slayer";
            case "chest" -> t("Baús", "Chests");
            case "fish" -> t("Pesca", "Fishing");
            case "shaft" -> "Mineshaft";
            default -> t("Tudo", "All");
        };
    }

    private void targets(float x, float base, float width, float bottom, boolean tall) {
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Meus alvos", "My targets"), x, base, Colors.WHITE);
        float y = base + (tall ? 30 : 12) * s;
        float box = Math.min(360 * s, width * 0.42F);
        field("search", query, t("Buscar um item para acompanhar", "Find an item to follow"), x, y, box, 40, text -> search(text));
        float line = y + 23 * s;
        float right = x + box + 40 * s;
        for (Period p : Period.values()) {
            String name = switch (p) {
                case ALL -> t("Desde o começo", "Since the start");
                case MONTH -> t("30 dias", "30 days");
                case YEAR -> t("Este ano", "This year");
            };
            right = word("period:" + p, name, right, line, period == p, () -> {
                period = p;
                redo();
            }) + 22 * s;
        }
        y += 62 * s;
        float at = x;
        for (String f : FAMILIES) at = word("family:" + (f.isEmpty() ? "all" : f), familyName(f), at, y, family.equals(f), () -> {
            family = f;
            enter();
        }) + 24 * s;
        if (archived || book().targets().stream().anyMatch(o -> o.archived)) word("archived", t("Arquivados", "Archived"), at + 14 * s, y, archived, () -> {
            archived = !archived;
            enter();
        });
        float from = y + 18 * s;
        String typed = input != null ? input.text() : query;
        if (!typed.isBlank()) {
            results(x, from, width, bottom);
            return;
        }
        List<Target> all = book().targets().stream().filter(this::shown).sorted(Comparator.comparing((Target o) -> !o.favorite).thenComparing(o -> -look(o).now())).toList();
        if (all.isEmpty()) {
            furthest = 0;
            empty(x, from + 30 * s, width);
            return;
        }
        list(all, x, from, width, bottom);
    }

    private void empty(float x, float y, float width) {
        Type body = Style.BODY.at(s);
        String text = !book().targets().isEmpty() ? t("Nenhum alvo aqui.", "No target here.")
                : t("Procure um item e clique em Acompanhar. O mod conta cada chance que você teve de verdade: um boss seu de slayer, um baú de dungeon que você olhou, uma criatura fisgada, um Mineshaft. O que ele não viu vira lacuna, nunca uma tentativa perdida. Tudo fica só neste computador.",
                "Find an item and click Follow. The mod counts every real chance you had: a slayer boss of yours, a dungeon chest you looked at, a sea creature, a Mineshaft. What it did not see becomes a gap, never a miss. Everything stays on this computer.");
        for (String l : body.wrap(text, Math.min(width, 680 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        if (!book().targets().isEmpty()) return;
        float at = x;
        for (String idea : List.of("Necron's Handle", "Warden Heart", "Judgement Core")) {
            pill("idea:" + idea, idea, at, y + 8 * s, pillWidth(idea), 32 * s, false, () -> follow(idea));
            at += pillWidth(idea) + 10 * s;
        }
    }

    private void list(List<Target> all, float x, float from, float width, float bottom) {
        Type small = Style.LABEL.at(s);
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        Type number = Style.HERO.at(s);
        Type value = Style.VALUE.at(s);
        boolean room = width > 760 * s;
        String[] heads = room ? new String[] {t("Seca de agora", "Dry now"), t("Maior seca", "Longest"), t("Tentativas", "Tries"), t("Saiu", "Dropped")}
                : new String[] {t("Seca de agora", "Dry now"), t("Tentativas", "Tries"), t("Saiu", "Dropped")};
        float column = (room ? 128 : 104) * s;
        for (int i = 0; i < heads.length; i++) ink.text(small, heads[i], x + width - column * (heads.length - 1 - i) - small.width(heads[i]), from + 14 * s, Colors.argb(1, Colors.DIM));
        from += 24 * s;
        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += ROW * s) {
            if (y + ROW * s < from || y > bottom) continue;
            Target t = all.get(i);
            Look l = look(t);
            ink.fade(arrive(i));
            boolean over = spot("target:" + t.item, x, y, width, ROW * s, () -> go(Page.DETAIL, t));
            boolean star = spot("star:" + t.item, x, y, 26 * s, ROW * s, () -> {
                t.favorite = !t.favorite;
                changed();
            });
            float dot = 10 * s;
            if (t.favorite) ink.round(x + 2 * s, y + (ROW * s - dot) / 2, dot, dot, dot / 2, 0xFFFFFFFF);
            else ink.ring(x + 2 * s, y + (ROW * s - dot) / 2, dot, dot, dot / 2, line(), Colors.argb(star ? 1 : 0.4, Colors.WHITE));
            if (star) tip(List.of(t.favorite ? t("Tirar dos favoritos", "Remove from favorites") : t("Pôr nos favoritos", "Add to favorites")));
            float size = 32 * s;
            ItemStack icon = icon(t.item);
            if (!icon.isEmpty()) item(icon, x + 28 * s, y + (ROW * s - size) / 2, size, false);
            float text = x + 74 * s;
            float left = x + width - column * heads.length - text;
            ink.text(name, name.fit(t.item, left), text, y + 29 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
            ink.text(detail, detail.fit(t.paused > 0 ? t("Pausado", "Paused") : pools(t), left), text, y + 49 * s, Colors.argb(1, Colors.DIM));
            String now = (l.broken() ? "+" : "") + l.now();
            int c = 0;
            right(number, now, x + width - column * (heads.length - 1 - c++), y + 45 * s, Colors.WHITE);
            if (room) right(value, "" + l.best(), x + width - column * (heads.length - 1 - c++), y + 39 * s, Colors.WHITE);
            right(value, "" + l.tries(), x + width - column * (heads.length - 1 - c++), y + 39 * s, Colors.WHITE);
            right(value, "" + l.hits(), x + width - column * (heads.length - 1 - c), y + 39 * s, l.hits() > 0 ? Colors.READY : Colors.DIM);
            ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
            ink.fade(1);
        }
        noWindow();
        float content = all.size() * ROW * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    private static String pools(Target t) {
        if (t.pools.isEmpty()) return t("Escolha de onde ele vem", "Choose where it comes from");
        List<String> names = t.pools.stream().map(LuckRules::title).toList();
        return names.size() <= 3 ? String.join(", ", names) : String.join(", ", names.subList(0, 3)) + t(" e mais ", " and ") + (names.size() - 3) + t("", " more");
    }

    private ItemStack icon(String item) { return icons.computeIfAbsent(item, LuckScreen::draw); }

    static ItemStack draw(String item) {
        for (DropList.Thing t : DropList.all()) if (LuckRules.label(t).equals(item)) return DropListScreen.icon(t);
        String id = ItemDrawer.id(item);
        return id == null ? ItemStack.EMPTY : ItemDrawer.of(id);
    }

    // ---- a busca

    @Override
    protected void typed(String text) { if ("search".equals(typing)) search(text); }

    private void search(String text) {
        query = text.strip();
        scroll = scrollTo = 0;
        if (query.isEmpty()) {
            found = List.of();
            return;
        }
        Set<String> names = new LinkedHashSet<>();
        for (DropList.Thing t : DropList.all()) names.add(LuckRules.label(t));
        names.addAll(LuckRules.items());
        names.addAll(book().seen());
        found = names.stream().filter(n -> {
            String id = ItemDrawer.id(n);
            return Search.matches(n, query) || id != null && Search.matches(id.replace('_', ' '), query.replace('_', ' '));
        }).sorted(Comparator.comparingInt(String::length)).limit(FOUND).toList();
    }

    private void follow(String item) {
        Target t = book().follow(item, System.currentTimeMillis());
        changed();
        query = "";
        go(Page.DETAIL, t);
    }

    private void results(float x, float from, float width, float bottom) {
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        if (found.isEmpty()) {
            furthest = 0;
            ink.text(Style.BODY.at(s), t("Nenhum item com esse nome. Os que não são raros aparecem aqui depois de caírem uma vez.", "No item by that name. Common ones show up here after they drop once."), x, from + 34 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        String add = t("Acompanhar", "Follow");
        String open = t("Abrir", "Open");
        for (String item : found) {
            Target mine = book().target(item);
            boolean over = spot("follow:" + item, x, y, width, 54 * s, () -> follow(item));
            ItemStack icon = icon(item);
            if (!icon.isEmpty()) item(icon, x, y + 12 * s, 30 * s, false);
            String label = mine == null ? add : open;
            float end = x + width - pillWidth(label);
            pill("add:" + item, label, end, y + 12 * s, pillWidth(label), 30 * s, over, () -> follow(item));
            ink.text(name, name.fit(item, end - x - 60 * s), x + 44 * s, y + 24 * s, Colors.argb(1, Colors.WHITE));
            Map<String, Chance> rules = LuckRules.of(item);
            String where = rules.isEmpty() ? t("Sem chance publicada: o mod conta, mas não calcula", "No published odds: the mod counts but does not calculate")
                    : String.join(", ", rules.entrySet().stream().limit(3).map(e -> LuckRules.title(e.getKey()) + " " + Odds.percent(e.getValue().low())).toList());
            ink.text(detail, detail.fit(where, end - x - 60 * s), x + 44 * s, y + 43 * s, Colors.argb(1, Colors.DIM));
            y += 54 * s;
        }
        noWindow();
        float content = found.size() * 54 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    // ---- um alvo

    private void detail(float x, float base, float width, float bottom, boolean tall, boolean wide) {
        Target t = open;
        Look l = look(t);
        float size = (tall ? 46 : 32) * s;
        ItemStack icon = icon(t.item);
        float text = x;
        if (!icon.isEmpty()) {
            item(icon, x, base - size * 0.86F, size, false);
            text += size + 18 * s;
        }
        title(tall ? Style.TITLE : Style.TITLE_SMALL, (tall ? Style.TITLE : Style.TITLE_SMALL).at(s).fit(t.item, width - (text - x)), text, base, Colors.WHITE);
        float y = base + (tall ? 36 : 22) * s;
        float at = x;
        at = word("favorite", t.favorite ? t("Favorito", "Favorite") : t("Favoritar", "Favorite"), at, y, t.favorite, () -> {
            t.favorite = !t.favorite;
            changed();
        }) + 24 * s;
        at = word("pause", t.paused > 0 ? t("Continuar", "Resume") : t("Pausar", "Pause"), at, y, t.paused > 0, () -> {
            book().pause(t, System.currentTimeMillis());
            changed();
        }) + 24 * s;
        at = word("archive", t.archived ? t("Desarquivar", "Unarchive") : t("Arquivar", "Archive"), at, y, t.archived, () -> {
            t.archived = !t.archived;
            changed();
            go(Page.TARGETS, null);
        }) + 24 * s;
        at = word("restart", sure ? t("Clique de novo: a conta recomeça e o que passou continua guardado", "Click again: the count restarts and the past stays saved") : t("Recomeçar a conta", "Restart the count"), at, y, sure, () -> {
            if (sure) {
                t.restarts.add(System.currentTimeMillis());
                changed();
            }
            sure = !sure;
        }) + 24 * s;
        if (l.sure() > 0 || natural) word("natural", t("Sem as garantidas", "Without guaranteed ones"), at, y, natural, () -> {
            natural = !natural;
            redo();
        });
        float from = y + (tall ? 24 : 12) * s;
        window(from, bottom);
        float gap = (wide ? 96 : 44) * s;
        boolean two = width > 720 * s;
        float left = two ? (width - gap) * 0.5F : width;
        float end = facts(t, l, x, from - scroll, left);
        float other = history(t, l, two ? x + left + gap : x, two ? from - scroll : end + 26 * s, two ? width - left - gap : width);
        noWindow();
        float content = Math.max(end, other) + scroll - from + 10 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private float facts(Target t, Look l, float x, float y, float width) {
        Type giant = Style.TITLE.at(s);
        Type body = Style.BODY.at(s);
        y += 62 * s;
        String now = "" + l.now();
        ink.text(giant, now, x, y, 0xFFFFFFFF);
        String said = l.tries() == 0 ? t("nenhuma chance vista ainda", "no chance seen yet") : l.now() == 0 ? t("saiu na última tentativa", "it dropped on the last try")
                : l.now() == 1 ? t("tentativa sem sair", "try without it") : t("tentativas sem sair", "tries without it");
        if (l.broken()) said = t("Pelo menos ", "At least ") + said;
        ink.text(body, body.fit(said, width - giant.width(now) - 16 * s), x + giant.width(now) + 16 * s, y, Colors.argb(1, Colors.DIM));
        y += 22 * s;
        List<Fact> facts = new ArrayList<>();
        Map<String, Chance> rules = LuckRules.of(t.item);
        for (String pool : t.pools) {
            Chance c = rules.get(pool);
            facts.add(new Fact(LuckRules.title(pool), c == null ? t("chance não publicada", "odds not published") : chance(c), c == null ? Colors.DIM : Colors.WHITE));
        }
        String meter = meter(t);
        if (meter != null) facts.add(new Fact(t("Com o seu medidor agora", "With your meter now"), meter, Colors.MOON));
        Chance dry = l.now() == 0 ? null : LuckBook.some(t.item, l.dry());
        if (dry != null) facts.add(new Fact(t("Chance de uma seca destas", "Odds of a streak like this"), range(1 - dry.high(), 1 - dry.low()), Colors.WHITE));
        Chance all = l.tries() == 0 ? null : LuckBook.some(t.item, l.each());
        if (all != null) facts.add(new Fact(t("Ao menos um nas " + l.tries() + " vistas", "At least one in the " + l.tries() + " seen"), range(all.low(), all.high()), Colors.WHITE));
        if (!rules.isEmpty()) facts.add(new Fact(t("A próxima chance", "The next chance"), t("não muda com a seca", "does not change with the streak"), Colors.DIM));
        if (l.tries() > 0) facts.add(new Fact(t("A sua taxa", "Your own rate"), l.hits() + t(" em ", " in ") + l.tries() + (l.hits() > 0 ? "  " + Odds.percent(Math.min(1, l.rate())) : ""), Colors.WHITE));
        facts.add(new Fact(t("Maior seca", "Longest streak"), "" + l.best(), Colors.WHITE));
        facts.add(new Fact(t("Itens que vieram", "Items received"), "" + l.items(), l.items() > 0 ? Colors.READY : Colors.WHITE));
        if (l.sure() > 0) facts.add(new Fact(t("Garantidos pelo medidor", "Guaranteed by the meter"), "" + l.sure(), Colors.MOON));
        if (l.gaps() > 0) facts.add(new Fact(t("Histórico incompleto", "Incomplete history"), l.gaps() + (l.gaps() == 1 ? t(" lacuna", " gap") : t(" lacunas", " gaps")), Colors.DIM));
        if (l.first() > 0) facts.add(new Fact(t("Contando desde", "Counting since"), day(l.first()), Colors.WHITE));
        if (l.last() > 0) facts.add(new Fact(t("Saiu pela última vez", "Last dropped"), DropScreen.ago(System.currentTimeMillis() - l.last()), Colors.WHITE));
        Type value = Style.VALUE.at(s);
        for (Fact f : facts) {
            y += 29 * s;
            String shown = value.fit(f.value, width * 0.62F);
            ink.text(body, body.fit(f.name, width - value.width(shown) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
            ink.text(value, shown, x + width - value.width(shown), y, Colors.argb(1, f.color));
        }
        y += 36 * s;
        float at = x;
        if (!rules.isEmpty()) {
            String use = t("Simular com esta chance", "Simulate with these odds");
            pill("use", use, at, y - 14 * s, pillWidth(use), 30 * s, false, () -> {
                var one = book().scenario();
                one.chance = Odds.percent(rules.getOrDefault(t.pools.isEmpty() ? "" : t.pools.getFirst(), rules.values().iterator().next()).low());
                one.done = l.now();
                changed();
                go(Page.SIMULATE, null);
            });
            y += 40 * s;
        }
        Type small = Style.DETAIL.at(s);
        List<String> notes = new ArrayList<>();
        if (l.tries() > 0 && l.tries() < FEW) notes.add(t("Poucas tentativas: a sua taxa ainda pode ser só acaso.", "Few tries: your rate may still be pure chance."));
        if (rules.keySet().stream().anyMatch(p -> p.startsWith("slayer"))) notes.add(t("Chance por boss, sem Magic Find, para quem já liberou o item. O Magic Find aumenta.", "Odds per boss, without Magic Find, once the item is unlocked. Magic Find raises them."));
        if (rules.keySet().stream().anyMatch(p -> p.startsWith("chest"))) notes.add(t("Chance por baú que apareceu. O primeiro número é sem bônus, o segundo com todos. Cada baú olhado conta uma vez, e um sorteio da Kismet conta como outro.",
                "Odds per chest that showed up. The first number has no bonuses, the second has them all. Each chest you look at counts once, and a Kismet reroll counts as another."));
        if (!rules.isEmpty()) notes.add(t("Fonte: ", "Source: ") + LuckRules.SOURCE + t(", conferida em ", ", checked on ") + LocalDate.parse(LuckRules.version()).format(DAY) + ".");
        for (String n : notes) {
            for (String line : small.wrap(n, width)) {
                ink.text(small, line, x, y, Colors.argb(1, 0x9A9A9A));
                y += 20 * s;
            }
            y += 6 * s;
        }
        return y;
    }

    private static String chance(Chance c) { return range(c.low(), c.high()) + (c.low() == c.high() ? "  " + Odds.oneIn(c.low()) : ""); }

    private static String range(double low, double high) {
        String a = Odds.percent(Math.clamp(low, 0, 1));
        String b = Odds.percent(Math.clamp(high, 0, 1));
        return a.equals(b) ? a : a + t(" a ", " to ") + b;
    }

    /** O medidor do slayer só vale para o item escolhido nele. */
    private static String meter(Target t) {
        for (var e : Notes.book().under("rng.meta.").entrySet()) {
            int cut = e.getKey().indexOf('.');
            if (cut < 0 || !LuckRules.name(e.getKey().substring(cut + 1), "").equals(t.item)) continue;
            long stored = Notes.book().get("rng.agora." + e.getKey().substring(0, cut));
            String full = Math.min(100, stored * 100 / Math.max(1, e.getValue())) + "%";
            if (stored >= e.getValue()) return full + t(", garantido", ", guaranteed");
            Chance c = t.pools.stream().map(p -> LuckRules.of(t.item).get(p)).filter(o -> o != null).reduce((a, b) -> b).orElse(null);
            return c == null ? full : full + ", " + Odds.percent(Odds.metered(c.low(), stored, e.getValue()));
        }
        return null;
    }

    private static String day(long when) { return Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault()).toLocalDate().format(DAY); }

    /** De onde ele vem, e cada seca que já acabou, da mais nova à mais velha. */
    private float history(Target t, Look l, float x, float y, float width) {
        Type small = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        y += 20 * s;
        ink.text(small, t("Contar as chances de", "Count chances from"), x, y, Colors.argb(1, Colors.DIM));
        y += 30 * s;
        Set<String> all = new LinkedHashSet<>(LuckRules.of(t.item).keySet());
        all.addAll(t.pools);
        if (all.isEmpty()) all.addAll(book().pools().keySet());
        float at = x;
        if (all.isEmpty()) ink.text(body, t("As origens aparecem aqui quando o mod as vir.", "Sources show up here once the mod sees them."), x, y, Colors.argb(1, Colors.DIM));
        for (String pool : all) {
            String name = LuckRules.title(pool);
            if (at > x && at + body.width(name) > x + width) {
                at = x;
                y += 29 * s;
            }
            at = word("pool:" + pool, name, at, y, t.pools.contains(pool), () -> {
                if (!t.pools.remove(pool)) t.pools.add(pool);
                changed();
            }) + 20 * s;
        }
        y += 46 * s;
        ink.text(small, t("Quanto demorou cada vez", "How long each one took"), x, y, Colors.argb(1, Colors.DIM));
        y += 8 * s;
        if (l.streaks().isEmpty()) {
            y += 24 * s;
            for (String line : body.wrap(t("Ainda não saiu desde que o mod conta. Quando sair, a seca aparece aqui.", "It has not dropped since the mod started counting. When it does, the streak shows up here."), width)) {
                ink.text(body, line, x, y, Colors.argb(1, Colors.DIM));
                y += 24 * s;
            }
            return y;
        }
        double most = Math.max(1, l.best());
        List<Streak> past = l.streaks().reversed();
        for (int i = 0; i < Math.min(40, past.size()); i++) {
            Streak k = past.get(i);
            y += 30 * s;
            String many = (k.misses() + 1) + (k.misses() == 0 ? t(" tentativa", " try") : t(" tentativas", " tries")) + (k.count() > 1 ? "  x" + k.count() : "");
            String seal = k.sure() ? t("garantido", "guaranteed") : t("por acaso", "by chance");
            String date = day(k.when());
            ink.text(value, many, x, y, 0xFFFFFFFF);
            float end = x + width - body.width(date);
            ink.text(body, date, end, y, Colors.argb(1, Colors.DIM));
            float from = end - 18 * s - body.width(seal);
            long id = k.id();
            word("seal:" + id, seal, from, y, k.sure(), () -> {
                book().sure(id, t.item, !k.sure());
                changed();
            });
            if (over(from - 6 * s, y - 19 * s, body.width(seal) + 12 * s, 27 * s)) tip(List.of(t("O medidor garantiu este?", "Did the meter guarantee this one?"), t("Clique para trocar. Garantido não conta como sorte.", "Click to switch. Guaranteed does not count as luck.")));
            bar(x, y + 8 * s, width, (float) (k.misses() / most), k.sure() ? Colors.MOON : Colors.WHITE, 0.6);
            y += 8 * s;
        }
        return y + 10 * s;
    }

    // ---- o simulador

    private void simulate(float x, float base, float width, float bottom, boolean tall, boolean wide) {
        LuckBook.Scenario one = book().scenario();
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Simular", "Simulate"), x, base, Colors.WHITE);
        Type body = Style.BODY.at(s);
        Type small = Style.LABEL.at(s);
        float y = base + (tall ? 36 : 22) * s;
        ink.text(body, body.fit(t("Um cenário seu. Não entra no histórico nem muda os seus recordes.", "Your own scenario. It never touches your history or your records."), width), x, y, Colors.argb(1, Colors.DIM));
        float from = y + (tall ? 30 : 14) * s;
        window(from, bottom);
        float gap = (wide ? 110 : 44) * s;
        boolean two = width > 720 * s;
        float left = two ? Math.min(340 * s, width * 0.36F) : width;
        float at = from - scroll;
        at = ask("chance", t("Chance por tentativa", "Odds per try"), one.chance, t("1% ou 1 em 100", "1% or 1 in 100"), x, at, left, text -> { one.chance = text.strip(); });
        at = ask("done", t("Já fez sem sair", "Already done without it"), "" + one.done, "0", x, at, left, text -> { one.done = count(text, one.done); });
        at = ask("next", t("Ainda vai fazer", "Still going to do"), "" + one.next, "100", x, at, left, text -> { one.next = count(text, one.next); });
        double p = Odds.read(one.chance);
        float rx = two ? x + left + gap : x;
        float ry = two ? from - scroll : at + 10 * s;
        float rw = two ? width - left - gap : width;
        if (p < 0) {
            for (String l : body.wrap(t("Escreva a chance como 1%, 0,25% ou 1 em 400.", "Write the odds as 1%, 0.25% or 1 in 400."), rw)) {
                ry += 26 * s;
                ink.text(body, l, rx, ry, Colors.argb(1, Colors.DANGER));
            }
            noWindow();
            furthest = 0;
            return;
        }
        String big = Odds.percent(Odds.some(p, one.next));
        Type hero = Style.TITLE.at(s);
        ry += 58 * s;
        ink.text(hero, hero.fit(big, rw), rx, ry, 0xFFFFFFFF);
        ry += 28 * s;
        for (String l : body.wrap(t("de sair pelo menos um nas próximas " + one.next, "of at least one in the next " + one.next), rw)) {
            ink.text(body, l, rx, ry, Colors.argb(1, Colors.DIM));
            ry += 24 * s;
        }
        ry = line(t("A próxima tentativa", "The next try"), Odds.percent(p) + "  " + Odds.oneIn(p), rx, ry, rw);
        if (one.done > 0) {
            ry = line(t("Ficar " + one.done + " sem sair", "Going " + one.done + " without it"), Odds.percent(Odds.none(p, one.done)), rx, ry, rw);
            ry = line(t("Já ter saído em " + one.done, "Having it within " + one.done), Odds.percent(Odds.some(p, one.done)), rx, ry, rw);
        }
        ry += 34 * s;
        ink.text(small, t("Tentativas para chegar em", "Tries to reach"), rx, ry, Colors.argb(1, Colors.DIM));
        for (int q : new int[] {50, 90, 95, 99}) {
            long n = Odds.tries(p, q / 100.0);
            ry += 32 * s;
            ink.text(body, q + "%", rx, ry, Colors.argb(1, Colors.DIM));
            Type value = Style.VALUE.at(s);
            String shown = n < 0 ? t("impossível", "impossible") : dotted(n);
            ink.text(value, shown, rx + rw - value.width(shown), ry, 0xFFFFFFFF);
            bar(rx, ry + 9 * s, rw, n < 0 ? 0 : (float) (n / (double) Math.max(1, Odds.tries(p, 0.99))), Colors.WHITE, 0.6);
        }
        ry += 38 * s;
        Type detail = Style.DETAIL.at(s);
        for (String l : detail.wrap(t("Cada tentativa é um sorteio novo. A seca não deixa a próxima mais fácil nem mais difícil.", "Each try is a fresh draw. A streak makes the next one neither easier nor harder."), rw)) {
            ink.text(detail, l, rx, ry, Colors.argb(1, 0x9A9A9A));
            ry += 20 * s;
        }
        noWindow();
        float content = Math.max(at, ry) + scroll - from + 8 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private static String dotted(long n) { return String.format(java.util.Locale.ROOT, "%,d", n).replace(",", t(".", ",")); }

    private static long count(String text, long before) {
        String digits = text.replaceAll("[ .,]", "");
        return digits.isEmpty() ? 0 : digits.matches("\\d{1,9}") ? Digits.large(digits) : before;
    }

    private float ask(String name, String label, String value, String empty, float x, float y, float width, Consumer<String> done) {
        ink.text(Style.LABEL.at(s), label, x, y + 18 * s, Colors.argb(1, Colors.DIM));
        field(name, value, empty, x, y + 22 * s, width, 20, text -> {
            done.accept(text);
            LuckKeeper.save();
        });
        return y + 82 * s;
    }

    private float line(String name, String value, float x, float y, float width) {
        Type type = Style.VALUE.at(s);
        y += 29 * s;
        ink.text(Style.BODY.at(s), Style.BODY.at(s).fit(name, width - type.width(value) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(type, value, x + width - type.width(value), y, 0xFFFFFFFF);
        return y;
    }
}
