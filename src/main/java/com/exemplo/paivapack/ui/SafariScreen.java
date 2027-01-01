package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import java.util.function.Consumer;
import com.exemplo.paivapack.world.SafariParty;
import com.exemplo.paivapack.core.InviteList;
import com.exemplo.paivapack.core.HotspotPlan;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariBook;
import com.exemplo.paivapack.core.SafariBook.Book;
import com.exemplo.paivapack.core.SafariBook.Run;
import com.exemplo.paivapack.core.SafariBook.Sparkle;
import com.exemplo.paivapack.core.SafariGoals;
import com.exemplo.paivapack.core.SafariGoals.Goal;
import com.exemplo.paivapack.core.SafariGoals.Measure;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariStats;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.exemplo.paivapack.world.SafariKeeper;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** O seu Safari: partidas, recordes, brilhantes, números, lucro e conquistas. */
public final class SafariScreen extends KitScreen {
    public enum Page { RUNS, RECORDS, SPARKLES, NUMBERS, PROFIT, GOALS, MARKS, GROUP, NAMES, NOTICES, CHAT, FEAST, GENERAL, MODES, PARTY, MIRIA, HISTORY, HELPERS, HUDS, LOOKS, SKYBLOCK, CRITTERS, PAID, ALWAYS, DROPS, RESET }

    /** As que aparecem no alto; as outras ficam dentro de Ajustes. */
    private static final int TABS = 8;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final int GOOD = 0xFF000000 | Colors.READY;
    private static final float PAD = 16;

    private record Line(String name, long count, double coins, int color) { }

    final Scroller list = new Scroller();
    final Scroller side = new Scroller();
    final SafariSettings settings = new SafariSettings(this);
    private final SafariOptions options = new SafariOptions(this);
    private final Scroller rail = new Scroller();
    /** A categoria de ajustes em que o jogador estava. */
    private Page inner = Page.GENERAL;
    private Page page;
    /** 0 esta sessão, 1 hoje, 2 sete dias, 3 tudo. */
    private int span = 3;
    /** 0 todas, 1 abertas, 2 as que faltam. */
    private int filter;
    private Run selected;

    private int madeAt = -1;
    private long madeOn;
    private int madeSpan = -1;
    private List<Run> runs = List.of();
    private SafariBook.Sum sum;
    private List<Line> lines = List.of();
    private String typed = "";
    private String friend = "";
    private boolean asked;

    public SafariScreen(Page first) {
        super("Safari", null);
        page = first;
        focus = "page:" + first.name().toLowerCase(Locale.ROOT);
        SafariKeeper.price();
        SafariKeeper.ask();
    }

    private static Book book() { return SafariKeeper.BOOK.get(); }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (madeAt == SafariKeeper.BOOK.changes() && madeSpan == span && now - madeOn < 5000) return;
        madeAt = SafariKeeper.BOOK.changes();
        madeSpan = span;
        madeOn = now;
        runs = SafariBook.within(book(), span, SafariKeeper.session(), now, ZoneId.systemDefault()).reversed();
        sum = SafariBook.sum(runs);
        if (selected == null || !runs.contains(selected)) selected = runs.isEmpty() ? null : runs.getFirst();
        Map<String, Integer> shards = new HashMap<>();
        long feathers = 0;
        long essence = 0;
        for (Run r : runs) {
            r.shards.forEach((c, n) -> shards.merge(c, n, Integer::sum));
            feathers += r.feathers;
            essence += r.essence;
        }
        List<Line> made = new ArrayList<>();
        shards.forEach((c, n) -> made.add(new Line(c, n, n * SafariKeeper.worth(c), 0xFF000000 | Rarity.soft(SafariList.named(c).tier()))));
        if (feathers > 0) made.add(new Line("Rainbow Feather", feathers, feathers * SafariKeeper.worth("feather"), Kit.TEXT));
        if (essence > 0) made.add(new Line("Safari Essence", essence, essence * SafariKeeper.worth("essence"), Kit.TEXT));
        made.sort(Comparator.comparingDouble((Line l) -> -l.coins));
        lines = made;
    }

    // ---- a janela

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 680), tall = Math.min(h - margin * 2, 430);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text("Safari", x + PAD, y + 11, Kit.TEXT, 12.5F, true);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        String[] ids = new String[TABS];
        String[] names = {t("Partidas", "Runs"), t("Recordes", "Records"), "Sparklings", t("Números", "Numbers"), t("Lucro", "Profit"), t("Conquistas", "Achievements"), t("Ajustes", "Settings"), t("Grupo", "Party")};
        for (int i = 0; i < TABS; i++) ids[i] = "page:" + Page.values()[i].name().toLowerCase(Locale.ROOT);
        float tabs = Math.min(530, wide - (wide < 460 ? 84 : 110));
        chooser(ids, names, inside() ? Page.MARKS.ordinal() : page.ordinal(), -1, x + wide - 36 - tabs, y + 12, tabs, Zone.TOP, n -> {
            go(n == Page.MARKS.ordinal() ? inner : Page.values()[n]);
        });
        float top = y + 42, room = tall - 49;
        if (!SafariKeeper.BOOK.ready()) {
            k.text(t("Lendo o seu histórico", "Reading your history"), x + PAD, top + 12, Kit.SOFT, 9.5F, false);
            return;
        }
        refresh();
        if (inside()) {
            inner = page;
            float listed = wide < 480 ? 96 : 124;
            rail(x, top, listed, room);
            x += listed;
            wide -= listed;
        }
        content(x, top, wide, room);
        toastBar(x, y + tall, wide);
    }

    private void content(float x, float top, float wide, float room) {
        switch (page) {
            case NAMES -> settings.names(x, top, wide, room);
            case NOTICES -> settings.notices(x, top, wide, room);
            case CHAT -> settings.chat(x, top, wide, room);
            case FEAST -> settings.feast(x, top, wide, room);
            case RUNS -> runs(x, top, wide, room);
            case RECORDS -> scrolling("list", list, x + 8, top, wide - 16, room, Kit.GLASS, at -> records(x + PAD, at + 6, wide - 2 * PAD) - at + 8);
            case SPARKLES -> sparkles(x, top, wide, room);
            case NUMBERS -> scrolling("list", list, x + 8, top, wide - 16, room, Kit.GLASS, at -> numbers(x + PAD, at + 6, wide - 2 * PAD) - at + 8);
            case PROFIT -> profit(x, top, wide, room);
            case GOALS -> goals(x, top, wide, room);
            case GROUP -> group(x, top, wide, room);
            case MARKS -> marks(x, top, wide, room);
            default -> options.paint(page, x, top, wide, room);
        }
    }

    void go(Page to) {
        page = to;
        edit = null;
        list.jump(0);
        side.jump(0);
    }

    void notice(com.exemplo.paivapack.core.SafariStyle.Notice n) {
        settings.choose(n);
        go(Page.NOTICES);
    }

    private void rail(float x, float top, float w, float room) {
        scrolling("rail", rail, x + 8, top, w - 8, room, Kit.GLASS, start -> {
            float y = start + 2;
            for (Page p : SafariOptions.RAIL) {
                String id = "set:" + p.name().toLowerCase(Locale.ROOT);
                boolean over = hit(id, x + 10, y, w - 16, 17, Zone.LIST, () -> go(p));
                if (p == page) k.plate(x + 10, y, w - 16, 17, Kit.SELECTED);
                k.label(SafariOptions.name(p), x + 16, y + 4, w - 28, p == page || over ? Kit.TEXT : Kit.SOFT, 8.5F, p == page);
                ring(id, x + 10, y, w - 16, 17);
                y += 18;
            }
            return y - start + 2;
        });
    }

    private boolean inside() { return page == Page.MARKS || page.ordinal() >= TABS; }

    private void spans(float x, float y, float w) {
        chooser(new String[] {"span:session", "span:day", "span:week", "span:all"}, new String[] {t("Sessão", "Session"), t("Hoje", "Today"), t("7 dias", "7 days"), t("Tudo", "All")}, span, -1, x, y, w, Zone.LIST, n -> {
            span = n;
            list.jump(0);
        });
    }

    // ---- peças

    private void right(String text, float end, float y, int color, float size, boolean bold) { k.text(text, end - k.width(text, size, bold), y, color, size, bold); }

    /** Um nome e um valor na mesma linha. */
    private float pair(String name, String value, int color, float x, float y, float w) {
        float side = k.text(k.fit(value, w * 0.6F, 8.5F, false), x + w - Math.min(w * 0.6F, k.width(value, 8.5F, false)), y, color, 8.5F, false);
        k.label(name, x, y, w - side - 10, Kit.SOFT, 8.5F, false);
        return y + 14;
    }

    private float head(String text, float x, float y) {
        k.text(text, x, y, Kit.TEXT, 9.5F, true);
        return y + 16;
    }

    private static String date(long at) { return DAY.format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())); }

    private static String mode(Run r) { return r.old ? t("De um log", "From a log") : switch (r.mode) { case 1 -> "Full Clear"; case 2 -> "Sparkling"; default -> "Unique"; }; }

    private static String coins(Run r) { return r.coins < 0 ? t("sem preço", "no price") : SkyTime.number(r.coins); }

    private static int tint(Biome b) { return 0xFF000000 | Colors.soft(b.color); }

    private static int tint(Critter c) { return 0xFF000000 | Rarity.soft(c.tier()); }

    // ---- partidas

    private void runs(float x, float top, float wide, float room) {
        float detail = (float) Math.floor(wide * 0.44F), w = wide - detail - 16;
        spans(x + 10, top, w - 8);
        float from = top + 24;
        if (SafariKeeper.scan() != null) preview(SafariKeeper.scan(), x + PAD, from + 8, w - 16);
        else if (runs.isEmpty()) {
            k.paragraph(book().runs.isEmpty() ? t("Entre no Critter Safari e a partida fica guardada aqui quando você sair.", "Enter the Critter Safari and the run is saved here when you leave.")
                    : t("Nenhuma partida neste período.", "No runs in this period."), x + PAD, from + 10, w - 16, Kit.SOFT, 9, false);
        } else {
            scrolling("list", list, x + 8, from, w, room - 46, Kit.GLASS, at -> {
                for (Run r : runs) {
                    run(r, x + 8, at, w - 6);
                    at += 31;
                }
                return runs.size() * 31 + 4;
            });
        }
        if (SafariKeeper.scan() == null) button("import", t("Importar dos logs", "Import from logs"), x + 10, top + room - 19, w - 8, Zone.LIST, Tone.LINK, () -> SafariKeeper.read(List.of()));
        k.plate(x + wide - detail, top, detail - 8, room, Kit.RECESS);
        Run r = selected;
        if (r != null) scrolling("detail", side, x + wide - detail, top, detail - 8, room, Kit.PANE, at -> about(r, x + wide - detail + 11, at + 12, detail - 30) - at + 10);
    }

    /** O que os logs têm, antes de somar. */
    private void preview(SafariKeeper.Scan s, float x, float y, float w) {
        y = head(t("Partidas antigas", "Old runs"), x, y);
        if (s.reading()) {
            k.text(t("Lendo os logs...", "Reading the logs..."), x, y, Kit.SOFT, 9, false);
            button("import:no", t("Cancelar", "Cancel"), x, y + 22, w, Zone.LIST, Tone.QUIET, SafariKeeper::forgetScan);
            return;
        }
        if (s.failed()) {
            y += k.paragraph(t("Essa pasta não abriu.", "That folder could not be opened."), x, y, w, Kit.WARN, 9, false) + 10;
            button("import:no", t("Voltar", "Back"), x, y, w, Zone.LIST, Tone.QUIET, SafariKeeper::forgetScan);
            return;
        }
        var f = s.found();
        y = pair(t("Arquivos lidos", "Files read"), "" + f.files(), Kit.TEXT, x, y, w);
        y = pair(t("Partidas novas", "New runs"), "" + s.fresh(), s.fresh() > 0 ? GOOD : Kit.TEXT, x, y, w);
        y = pair(t("Já guardadas", "Already saved"), "" + (f.runs().size() - s.fresh()), Kit.TEXT, x, y, w);
        if (f.others() > 0) y = pair(t("Arquivos de outra conta", "Files of another account"), "" + f.others(), Kit.FAINT, x, y, w);
        if (f.unknown() > 0) y = pair(t("Arquivos sem dono certo", "Files with no clear owner"), "" + f.unknown(), Kit.FAINT, x, y, w);
        if (f.broken() > 0) y = pair(t("Arquivos que não abriram", "Files that did not open"), "" + f.broken(), Kit.WARN, x, y, w);
        y += 6;
        y += k.paragraph(t("Elas entram no perfil em que você está agora. Nada sai do seu computador, e as sequências sem sparkling não mudam. Para ler outra pasta, arraste-a para esta tela.",
                "They go to the profile you are on now. Nothing leaves your computer, and your dry streaks do not change. To read another folder, drag it onto this screen."), x, y, w, Kit.FAINT, 8, false) + 10;
        float at = x;
        if (s.fresh() > 0) at += button("import:yes", t("Importar ", "Import ") + s.fresh(), x, y, w * 0.6F, Zone.LIST, Tone.PRIMARY, () -> {
            int n = SafariKeeper.load();
            toast(n + (n == 1 ? t(" partida importada", " run imported") : t(" partidas importadas", " runs imported")));
        }) + 6;
        button("import:no", s.fresh() > 0 ? t("Cancelar", "Cancel") : t("Voltar", "Back"), at, y, w - (at - x), Zone.LIST, Tone.QUIET, SafariKeeper::forgetScan);
    }

    @Override
    public void onFilesDrop(List<java.nio.file.Path> files) {
        if (!SafariKeeper.BOOK.ready()) return;
        if (files.size() == 1 && files.getFirst().toString().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            page = Page.GROUP;
            try {
                if (java.nio.file.Files.size(files.getFirst()) < 1 << 20) sheet(java.nio.file.Files.readString(files.getFirst()));
            } catch (java.io.IOException e) {
                toast(t("Esse arquivo não abriu", "That file could not be opened"));
            }
            return;
        }
        page = Page.RUNS;
        SafariKeeper.read(files);
    }

    private void run(Run r, float x, float y, float w) {
        String id = "run:" + r.start;
        boolean active = r == selected;
        boolean over = hit(id, x, y, w, 30, Zone.LIST, () -> {
            selected = r;
            side.jump(0);
        });
        k.plate(x, y, w, 30, Kit.faded(Kit.SELECTED, active ? 1 : over ? 0.55F : 0));
        if (active) k.plate(x, y + 9, 2, 12, Kit.ACCENT);
        ring(id, x + 2, y + 2, w - 4, 26);
        k.text(date(r.start), x + 10, y + 5.5F, Kit.TEXT, 9.5F, false);
        k.label(mode(r) + ", " + r.caught() + t(" capturas", " catches"), x + 10, y + 18, w - 110, Kit.FAINT, 8, false);
        right(r.time > 0 ? SkyTime.clock(r.time) : "-", x + w - 10, y + 5.5F, Kit.TEXT, 9.5F, false);
        right(r.sparklings.isEmpty() ? coins(r) : r.sparklings.size() + " sparkling", x + w - 10, y + 18, r.sparklings.isEmpty() ? Kit.FAINT : Kit.GOLD, 8, false);
    }

    private float about(Run r, float x, float y, float w) {
        k.text(date(r.start), x, y, Kit.TEXT, 12.5F, true);
        y += 17;
        k.label(mode(r) + (r.hotspot.isEmpty() ? "" : ", hotspot " + r.hotspot), x, y, w, Kit.FAINT, 8, false);
        y += 17;
        y = pair(t("Tempo", "Time"), r.time > 0 ? SkyTime.clock(r.time) : t("não visto", "not seen"), Kit.TEXT, x, y, w);
        if (r.full > 0) y = pair(t("As 37 criaturas", "All 37 critters"), SkyTime.clock(r.full), GOOD, x, y, w);
        y = pair(t("Rendeu", "Earned"), coins(r), r.coins < 0 ? Kit.FAINT : GOOD, x, y, w);
        y = pair(t("Grupo", "Party"), "" + r.size, Kit.TEXT, x, y, w);
        if (r.essence > 0) y = pair("Safari Essence", Words.whole(r.essence), Kit.TEXT, x, y, w);
        if (r.xp > 0) y = pair("Hunting XP", Words.whole(r.xp), Kit.TEXT, x, y, w);
        if (r.feathers > 0) y = pair("Rainbow Feather", "" + r.feathers, Kit.TEXT, x, y, w);
        for (String s : r.sparklings) {
            String[] p = s.split(":", 2);
            y = pair("Sparkling " + (p.length > 1 ? p[1] : s), p[0], Kit.GOLD, x, y, w);
        }
        for (Biome b : Biome.values()) {
            y += 6;
            Long split = r.splits.get(b.label);
            k.text(b.label, x, y, tint(b), 9, true);
            right(split == null ? "" : SkyTime.clock(split), x + w, y, Kit.SOFT, 8.5F, false);
            y += 14;
            List<Critter> got = b.critters().stream().filter(c -> r.all.containsKey(c.name())).toList();
            if (got.isEmpty()) {
                k.text(t("nenhuma captura", "no catches"), x, y, Kit.FAINT, 8, false);
                y += 12;
            }
            for (Critter c : got) {
                int own = r.own.getOrDefault(c.name(), 0), all = r.all.get(c.name());
                y = pair(c.name(), all == own ? "" + own : own + t(" suas de ", " yours of ") + all, Kit.TEXT, x, y, w) - 1;
            }
        }
        return y;
    }

    // ---- recordes

    private float records(float x, float y, float w) {
        float cell = Math.min(110, (w - 90) / 3);
        String[] kinds = {"solo", "unique", "full"};
        String[] names = {t("Sozinho", "Solo"), "Unique", "Full Clear"};
        for (int i = 0; i < 3; i++) right(names[i], x + w - (2 - i) * cell, y, Kit.FAINT, 8, false);
        y += 16;
        for (Biome b : Biome.values()) {
            k.text(b.label, x, y, tint(b), 10, true);
            for (int i = 0; i < 3; i++) time(SafariKeeper.best(kinds[i], b.label), x + w - (2 - i) * cell, y);
            k.box(x, y + 17, w, k.block(), Kit.LINE);
            y += 24;
        }
        y += 8;
        right(t("Sozinho", "Solo"), x + w - cell, y, Kit.FAINT, 8, false);
        right("Duo", x + w, y, Kit.FAINT, 8, false);
        y += 16;
        for (String boss : List.of("Wumpa", "Doomspiral")) {
            k.text(boss, x, y, tint(SafariList.named(boss)), 10, true);
            time(SafariKeeper.best("solo", boss), x + w - cell, y);
            time(SafariKeeper.best("duo", boss), x + w, y);
            k.box(x, y + 17, w, k.block(), Kit.LINE);
            y += 24;
        }
        k.text(t("As 37 criaturas", "All 37 critters"), x, y, Kit.TEXT, 10, true);
        time(SafariKeeper.best("todas", "todas"), x + w, y);
        y += 26;
        return y + k.paragraph(t("Só contam partidas vistas desde o começo. Quem foi puxado para dentro no meio não marca recorde. Na Wumpa, sozinho é ter pegado você mesmo as outras oito do gelo; no Doomspiral, ter juntado os quatro incensos.",
                "Only runs seen from the start count. Being summoned into a run sets no record. For the Wumpa, solo means you caught the other eight Icy critters yourself; for the Doomspiral, holding all four incense."), x, y, w, Kit.FAINT, 8, false);
    }

    private void time(long best, float end, float y) { right(best > 0 ? SkyTime.clock(best) : "-", end, y, best > 0 ? Kit.TEXT : Kit.FAINT, 10, false); }

    // ---- brilhantes

    private void sparkles(float x, float top, float wide, float room) {
        float detail = (float) Math.floor(wide * 0.4F), w = wide - detail - 16;
        Set<String> found = SafariKeeper.stats() == null ? Set.of() : SafariKeeper.stats().found();
        Book b = book();
        scrolling("list", list, x + 8, top, w, room, Kit.GLASS, start -> {
            float at = start + 6, left = x + PAD, room2 = w - 22;
            long have = SafariList.all().stream().filter(c -> SafariBook.times(b, found, c.name()) > 0).count();
            int sets = SafariBook.sets(b, found);
            k.text(have + "/37", left, at, Kit.TEXT, 14, true);
            String note = SafariKeeper.loading() ? t("Buscando o seu perfil", "Looking up your profile") : SafariKeeper.stats() == null ? t("Só as vistas pelo mod", "Only the ones the mod saw") : sets > 0 ? t("coleção ", "collection ") + sets + "x" : t("tipos na coleção", "types in the collection");
            k.label(note, left + 50, at + 4, room2 - 50, Kit.FAINT, 8, false);
            at += 24;
            for (Biome biome : Biome.values()) {
                k.text(biome.label, left, at, tint(biome), 9.5F, true);
                at += 15;
                int i = 0;
                float half = room2 / 2;
                for (Critter c : biome.critters()) {
                    int n = SafariBook.times(b, found, c.name());
                    float cx = left + i % 2 * half;
                    k.label(c.name(), cx, at, half - 40, n > 0 ? tint(c) : Kit.FAINT, 8.5F, false);
                    right(n > 0 ? n + "x" : "-", cx + half - 14, at, n > 0 ? Kit.TEXT : Kit.FAINT, 8.5F, false);
                    if (++i % 2 == 0) at += 13;
                }
                at += i % 2 == 0 ? 7 : 20;
            }
            return at - start;
        });
        k.plate(x + wide - detail, top, detail - 8, room, Kit.RECESS);
        scrolling("detail", side, x + wide - detail, top, detail - 8, room, Kit.PANE, start -> {
            float left = x + wide - detail + 11, w2 = detail - 30, at = head(t("Últimas", "Latest"), left, start + 12);
            if (b.sparkles.isEmpty()) return at + k.paragraph(t("As sparklings do seu grupo aparecem aqui.", "Your party's sparklings show up here."), left, at, w2, Kit.SOFT, 8.5F, false) - start + 10;
            for (Sparkle s : b.sparkles.reversed()) {
                k.label(s.critter, left, at, w2 - 60, s.mine ? Kit.GOLD : Kit.TEXT, 9, false);
                if (s.fresh) right(t("nova", "new"), left + w2, at, GOOD, 8, false);
                k.label((s.mine ? t("você", "you") : s.player) + ", " + date(s.at), left, at + 11, w2, Kit.FAINT, 7.5F, false);
                at += 27;
            }
            return at - start;
        });
    }

    // ---- números

    private float numbers(float x, float y, float w) {
        Book b = book();
        SafariStats s = SafariKeeper.stats();
        float half = (w - 28) / 2;
        SafariBook.Sum all = SafariBook.sum(b.runs);
        float l = head(t("Vistos pelo mod", "Seen by the mod"), x, y);
        l = pair(t("Partidas", "Runs"), Words.whole(b.totals.runs), Kit.TEXT, x, l, half);
        l = pair(t("Tempo no Safari", "Time in Safari"), SkyTime.span(b.totals.time), Kit.TEXT, x, l, half);
        l = pair(t("Tempo médio", "Average time"), all.average() == 0 ? "-" : SkyTime.clock(all.average()), Kit.TEXT, x, l, half);
        l = pair(t("Suas capturas", "Your catches"), Words.whole(b.totals.caught), Kit.TEXT, x, l, half);
        l = pair(t("Suas sparklings", "Your sparklings"), "" + b.totals.mine, Kit.TEXT, x, l, half);
        l = pair(t("Partidas sem sparkling", "Runs without a sparkling"), b.totals.dry + t(", máximo ", ", most ") + b.totals.driest, Kit.TEXT, x, l, half);
        l = pair(t("Repetidas sem nova", "Duplicates without a new one"), b.totals.same + t(", máximo ", ", most ") + b.totals.sameMost, Kit.TEXT, x, l, half);
        l = pair(t("Concursos da Miria", "Miria's contests"), "" + b.totals.contests, Kit.TEXT, x, l, half);
        l = pair("Emerald Dye", "" + b.totals.dyes, Kit.TEXT, x, l, half);
        float x2 = x + half + 28;
        float r = head(t("No seu perfil", "On your profile"), x2, y);
        if (s == null) r += k.paragraph(SafariKeeper.loading() ? t("Buscando...", "Looking it up...") : t("Não deu para ver o seu perfil agora.", "Could not see your profile right now."), x2, r, half, Kit.FAINT, 8.5F, false);
        else {
            r = pair("Safari Weight", s.weight() < 0 ? t("API fechada", "API off") : Words.whole(Math.round(s.weight())), s.weight() < 0 ? Kit.FAINT : Kit.GOLD, x2, r, half);
            r = pair("Sparklings", Words.whole(s.sparklings()), Kit.TEXT, x2, r, half);
            r = pair(t("Capturas", "Catches"), Words.whole(s.caught()), Kit.TEXT, x2, r, half);
            r = pair("Safari Essence", Words.whole(s.essence()), Kit.TEXT, x2, r, half);
            String[] tickets = {"Basic", "Economy", "Premium", "First Class"};
            for (int i = 0; i < tickets.length; i++) r = pair("Ticket " + tickets[i], Words.whole(s.tickets().get(i)), Kit.TEXT, x2, r, half);
        }
        y = Math.max(l, r) + 14;
        List<Map.Entry<String, Integer>> most = b.totals.species.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(10).toList();
        if (most.isEmpty()) return y;
        y = head(t("As que você mais captura", "Your most caught"), x, y);
        for (var e : most) y = bar(e.getKey(), Words.whole(e.getValue()), (float) e.getValue() / most.getFirst().getValue(), tint(SafariList.named(e.getKey())), x, y, w);
        return y;
    }

    private float bar(String name, String value, float part, int color, float x, float y, float w) {
        k.label(name, x, y, 104, Kit.TEXT, 8.5F, false);
        k.plate(x + 110, y + 3, w - 180, 4, Kit.CONTROL);
        k.plate(x + 110, y + 3, Math.max(4, (w - 180) * Math.clamp(part, 0, 1)), 4, color);
        right(value, x + w, y, Kit.TEXT, 8.5F, false);
        return y + 15;
    }

    // ---- lucro

    private void profit(float x, float top, float wide, float room) {
        spans(x + 10, top, Math.min(260, wide - 20));
        scrolling("list", list, x + 8, top + 24, wide - 16, room - 24, Kit.GLASS, start -> {
            float left = x + PAD, w = wide - 2 * PAD, at = start + 8;
            if (runs.isEmpty()) return 20 + k.paragraph(t("Nenhuma partida neste período.", "No runs in this period."), left, at, w, Kit.SOFT, 9, false);
            boolean priced = sum.unpriced() < sum.runs();
            k.text(priced ? SkyTime.number(sum.coins()) : t("Sem preço", "No price"), left, at, priced ? GOOD : Kit.FAINT, 16, true);
            at += 24;
            String each = priced ? SkyTime.number(sum.coins() / (sum.runs() - sum.unpriced())) + t(" por partida", " per run") : "";
            String hour = Double.isNaN(sum.hour()) ? "" : (each.isEmpty() ? "" : ", ") + SkyTime.number(sum.hour()) + t(" por hora de Safari", " per hour in Safari");
            k.label(each + hour, left, at, w, Kit.SOFT, 8.5F, false);
            at += 14;
            k.label(sum.runs() + t(" partidas, ", " runs, ") + SkyTime.span(sum.time()) + (sum.unpriced() > 0 ? ", " + sum.unpriced() + t(" sem preço fora da conta", " without a price left out") : ""), left, at, w, Kit.FAINT, 8, false);
            at += 22;
            at = head(t("O que vale mais, no preço de agora", "What is worth most, at the current price"), left, at);
            double most = lines.isEmpty() ? 1 : Math.max(1, lines.getFirst().coins);
            for (Line l : lines) at = bar(l.count + "x " + l.name, l.coins > 0 ? SkyTime.number(l.coins) : t("sem preço", "no price"), (float) (l.coins / most), l.color, left, at, w);
            return at - start + 8;
        });
    }

    // ---- conquistas

    private void goals(float x, float top, float wide, float room) {
        Book b = book();
        chooser(new String[] {"goals:all", "goals:open", "goals:left"}, new String[] {t("Todas", "All"), t("Abertas", "Unlocked"), t("Faltam", "Left")}, filter, -1, x + 10, top, 210, Zone.LIST, n -> {
            filter = n;
            list.jump(0);
        });
        List<Goal> all = SafariGoals.all();
        long open = all.stream().filter(g -> b.goals.containsKey(g.id())).count();
        right(open + "/" + all.size(), x + wide - PAD, top + 4, Kit.SOFT, 9.5F, true);
        List<Goal> shown = all.stream().filter(g -> filter == 0 || b.goals.containsKey(g.id()) == (filter == 1)).toList();
        scrolling("list", list, x + 8, top + 24, wide - 16, room - 24, Kit.GLASS, start -> {
            if (shown.isEmpty()) return 20 + k.paragraph(t("Nenhuma aberta ainda.", "None unlocked yet."), x + PAD, start + 8, wide - 2 * PAD, Kit.SOFT, 9, false);
            float half = (wide - 2 * PAD - 14) / 2;
            for (int i = 0; i < shown.size(); i++) goal(shown.get(i), b, x + PAD + i % 2 * (half + 14), start + 4 + i / 2 * 42F, half);
            return (shown.size() + 1) / 2 * 42F + 8;
        });
    }

    private void goal(Goal g, Book b, float x, float y, float w) {
        Long when = b.goals.get(g.id());
        boolean hidden = g.secret() && when == null;
        int color = when == null ? Kit.FAINT : 0xFF000000 | Rarity.soft(g.tier());
        k.plate(x, y + 3, 3, 30, when == null ? Kit.CONTROL : color);
        String value = when != null ? DAY.format(Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault())) : "";
        float side = value.isEmpty() ? 0 : k.width(value, 7.5F, false) + 8;
        k.label(hidden ? t("Secreta", "Secret") : t(g.pt(), g.en()), x + 10, y + 3, w - 12 - side, when == null ? Kit.SOFT : color, 9.5F, true);
        if (side > 0) right(value, x + w, y + 4.5F, Kit.FAINT, 7.5F, false);
        k.label(hidden ? t("Continue jogando para descobrir.", "Keep playing to find out.") : t(g.aboutPt(), g.aboutEn()), x + 10, y + 16, w - 12, Kit.FAINT, 8, false);
        if (hidden || when != null || g.measure() == Measure.EVENT) return;
        long now = Math.min(SafariGoals.progress(g, b, SafariKeeper.stats()), g.goal());
        String told = SkyTime.number(now) + "/" + SkyTime.number(g.goal());
        float wide = w - 18 - k.width(told, 7.5F, false);
        k.plate(x + 10, y + 30, wide, 3, Kit.CONTROL);
        if (now > 0) k.plate(x + 10, y + 30, Math.max(3, wide * now / g.goal()), 3, Kit.VIOLET);
        right(told, x + w, y + 27, Kit.FAINT, 7.5F, false);
    }

    // ---- marcas

    private static void save(Runnable change) {
        change.run();
        PaivaPack.config().save();
    }

    private void marks(float x, float top, float wide, float room) {
        Config c = PaivaPack.config();
        float left = x + PAD, w = wide - 2 * PAD;
        chooser(new String[] {"which:needed", "which:both", "which:paid", "which:all"}, new String[] {t("Faltam", "Needed"), t("Faltam e rendem", "Needed and best paid"), t("Só rendem", "Best paid only"), t("Todas", "All")},
                Math.clamp(c.critterWhich, 0, 3), -1, x + 10, top, wide - 210, Zone.LIST, n -> save(() -> c.critterWhich = n));
        chooser(new String[] {"paint:rarity", "paint:biome", "paint:own"}, new String[] {t("Raridade", "Rarity"), t("Bioma", "Biome"), t("Cada uma", "Each")}, Math.clamp(c.critterPaint, 0, 2), -1, x + wide - 190, top, 180, Zone.LIST, n -> save(() -> c.critterPaint = n));
        scrolling("list", list, x + 8, top + 24, wide - 16, room - 24, Kit.GLASS, start -> {
            float at = start + 6;
            k.text(t("Marcar criaturas", "Mark critters"), left, at, Kit.TEXT, 9.5F, false);
            toggle("marks:critters", left + w / 2 - 34, at, c.safariMarks, Zone.LIST, () -> save(() -> c.safariMarks = !c.safariMarks));
            k.text(t("Marcar recursos", "Mark resources"), left + w / 2, at, Kit.TEXT, 9.5F, false);
            toggle("marks:places", left + w - 20, at, c.safariPlaces, Zone.LIST, () -> save(() -> c.safariPlaces = !c.safariPlaces));
            at += 19;
            at += k.paragraph(t("Clique no nome para seguir o filtro, marcar sempre ou nunca. Clique na cor para trocar. As que rendem são as dez com mais moedas por partida, no preço de agora.",
                    "Click a name to follow the filter, always mark it or never. Click the color to change it. Best paid are the ten with the most coins per run, at the current price."), left, at, w, Kit.FAINT, 8, false) + 10;
            at = settings.marks(left, at + 4, w);
            for (Biome b : Biome.values()) {
                k.text(b.label, left, at, tint(b), 9.5F, true);
                at += 15;
                int i = 0;
                for (Critter one : b.critters()) at = mark(c, one.name(), one.name(), 0xFF000000 | (c.critterPaint == 2 ? CritterMarks.own(one.name()) : c.critterPaint == 1 ? tint(b) : tint(one)), left, at, w, i++);
                at += i % 2 == 0 ? 7 : 22;
            }
            k.text(t("Recursos", "Resources"), left, at, Kit.TEXT, 9.5F, true);
            at += 15;
            String[] names = {t("Ninhos de abelha", "Bee nests"), t("Paredes do Snoozle", "Snoozle walls"), t("Montes", "Mounds"), t("Itens no chão", "Floor items")};
            int i = 0;
            for (String place : CritterMarks.PLACES) at = mark(c, place, names[i], 0xFF000000 | CritterMarks.placeColor(place), left, at, w, i++);
            at += 7;
            k.text(t("Cada item do chão", "Each floor item"), left, at, Kit.TEXT, 9.5F, true);
            at += 15;
            i = 0;
            for (String item : CritterMarks.DROPS.keySet()) at = mark(c, item, item, 0xFF000000 | CritterMarks.dropColor(item), left, at, w, i++);
            at = mark(c, CritterMarks.REWARD, "XP / Essence / Shard", 0xFF000000 | CritterMarks.dropColor(CritterMarks.REWARD), left, at, w, i++);
            at += i % 2 == 0 ? 7 : 22;
            return at - start + 4;
        });
    }

    // ---- grupo

    private static InviteList.Book invites() { return SafariParty.INVITES.get(); }

    private static void invites(Consumer<InviteList.Book> job) { SafariParty.INVITES.change(job); }

    private void sheet(String csv) {
        int[] n = {0};
        invites(b -> n[0] = InviteList.read(b, csv));
        toast(n[0] < 0 ? t("Isso não é uma planilha de convites", "That is not an invite sheet") : n[0] == 0 ? t("Nada de novo na planilha", "Nothing new in the sheet") : n[0] + t(" marcações da planilha", " marks from the sheet"));
    }

    private void group(float x, float top, float wide, float room) {
        if (!SafariParty.INVITES.ready()) return;
        if (!asked) {
            asked = true;
            SafariParty.check(false);
        }
        Config c = PaivaPack.config();
        float left = x + PAD, side1 = Math.min(200, (wide - 40) * 0.42F), right = left + side1 + 22, w = wide - 2 * PAD - side1 - 22;
        scrolling("list", list, x + 8, top, wide - 16, room, Kit.GLASS, start -> {
            float a = hotspots(c, left, start + 6, side1);
            float b = friends(c, right, start + 6, w);
            return Math.max(a, b) - start + 10;
        });
        toastBar(x, top + room, wide);
    }

    private float option(String id, String name, boolean on, float x, float y, float w, Runnable act) {
        k.label(name, x, y, w - 28, Kit.SOFT, 9, false);
        toggle(id, x + w - 20, y, on, Zone.LIST, act);
        return y + 17;
    }

    private float hotspots(Config c, float x, float y, float w) {
        y = head("Hotspots", x, y);
        y = option("group:share", t("Dividir entre o grupo", "Share between the party"), c.safariHotspot, x, y, w, () -> save(() -> c.safariHotspot = !c.safariHotspot));
        y = option("group:tell", t("Escrever o meu na party", "Write mine in party chat"), c.safariHotspotTell, x, y, w, () -> save(() -> c.safariHotspotTell = !c.safariHotspotTell));
        y += 4 + k.paragraph(t("Quando dois têm o mesmo hotspot, fica com ele quem ganhou menos vezes. O outro vai para o primeiro livre desta ordem:",
                "When two have the same hotspot, whoever has won less keeps it. The other takes the first free one in this order:"), x, y, w, Kit.FAINT, 8, false) + 4;
        int i = 0;
        for (Biome b : HotspotPlan.likes(c.hotspotOrder)) {
            String id = "group:up:" + b.name().toLowerCase(Locale.ROOT);
            k.text((i + 1) + ".", x, y, Kit.FAINT, 9, false);
            k.text(b.label, x + 14, y, tint(b), 9, false);
            if (i++ > 0) {
                boolean over = hit(id, x + w - 40, y - 3, 40, 14, Zone.LIST, () -> save(() -> c.hotspotOrder = HotspotPlan.raise(c.hotspotOrder, b)));
                right(t("subir", "move up"), x + w, y, over ? Kit.TEXT : Kit.ACCENT, 8, false);
                ring(id, x + w - 40, y - 3, 40, 14);
            }
            y += 15;
        }
        Map<String, Integer> had = new HashMap<>();
        for (Run r : book().runs) if (!r.hotspot.isEmpty()) had.merge(r.hotspot, 1, Integer::sum);
        if (had.isEmpty()) return y;
        y = head(t("O que você já recebeu", "What you got so far"), x, y + 8);
        int all = had.values().stream().mapToInt(Integer::intValue).sum();
        for (Biome b : Biome.values()) {
            int n = had.getOrDefault(b.label, 0);
            k.text(b.label, x, y, Kit.TEXT, 8.5F, false);
            right(n + " (" + Math.round(100F * n / all) + "%)", x + w, y, Kit.SOFT, 8.5F, false);
            k.plate(x, y + 12, w, 3, Kit.CONTROL);
            if (n > 0) k.plate(x, y + 12, Math.max(3, w * n / all), 3, tint(b));
            y += 21;
        }
        return y;
    }

    private float friends(Config c, float x, float y, float w) {
        InviteList.Book b = invites();
        y = head(t("Quem convidar", "Who to invite"), x, y);
        y = option("group:invite", t("Mostrar botões quando aparecer uma sparkling", "Show buttons when a sparkling appears"), c.safariInvite, x, y, w, () -> save(() -> c.safariInvite = !c.safariInvite));
        y = option("group:online", t("Pular quem saiu do jogo", "Skip those who went offline"), b.online, x, y, w, () -> invites(z -> z.online = !z.online));
        y += slider("group:until", t("Só no começo da partida", "Only at the start of the run"), InviteList.SHORTEST, InviteList.LONGEST, 1, b.until, n -> Math.round(n) + " s", x, y, w, n -> invites(z -> z.until = (int) Math.round(n))) + 4;
        boolean bad = !typed.isEmpty() && !InviteList.valid(typed);
        field("group:name", typed, t("Nome do amigo", "Friend's name"), x, y, Math.min(130, w - 70), Zone.LIST, bad, 16, text -> typed = text);
        button("group:add", t("Adicionar", "Add"), x + Math.min(130, w - 70) + 6, y, 64, Zone.LIST, Tone.PRIMARY, this::add);
        y += 23;
        if (b.friends.isEmpty()) y += k.paragraph(t("Ninguém ainda. Coloque um amigo e marque as criaturas que ele quer.", "Nobody yet. Add a friend and mark the critters they want."), x, y, w, Kit.FAINT, 8.5F, false) + 6;
        InviteList.Friend open = InviteList.find(b, friend);
        if (open == null && !b.friends.isEmpty()) open = b.friends.getFirst();
        float at = x;
        for (InviteList.Friend f : b.friends) {
            String id = "friend:" + f.name.toLowerCase(Locale.ROOT);
            float wide = k.width(f.name, 8.5F, f == open) + 14;
            if (at + wide > x + w) {
                at = x;
                y += 18;
            }
            boolean over = hit(id, at, y, wide, 15, Zone.LIST, () -> friend = f.name);
            k.plate(at, y, wide, 15, f == open ? Kit.SELECTED : over ? Kit.CONTROL_HOVER : Kit.CONTROL);
            k.text(f.name, at + 7, y + 4, f == open ? Kit.TEXT : Boolean.FALSE.equals(SafariParty.online(f.name)) ? Kit.FAINT : Kit.SOFT, 8.5F, f == open);
            ring(id, at, y, wide, 15);
            at += wide + 4;
        }
        if (!b.friends.isEmpty()) y += 23;
        if (open != null) y = friend(b, open, x, y, w);
        int left = SafariParty.checkingLeft();
        at = x;
        at += button("group:check", left > 0 ? t("Conferindo ", "Checking ") + left : t("Ver o que já acharam", "Check what they found"), at, y, w, Zone.LIST, Tone.QUIET, () -> SafariParty.check(true)) + 6;
        at += button("group:copy", t("Copiar planilha", "Copy sheet"), at, y, w, Zone.LIST, Tone.QUIET, () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(InviteList.write(invites()));
            toast(t("Planilha copiada", "Sheet copied"));
        }) + 6;
        if (at + 70 > x + w) {
            at = x;
            y += 19;
        }
        button("group:paste", t("Colar planilha", "Paste sheet"), at, y, w, Zone.LIST, Tone.QUIET, () -> sheet(Minecraft.getInstance().keyboardHandler.getClipboard()));
        return y + 20;
    }

    private void add() {
        if (!InviteList.valid(typed)) return;
        String name = typed;
        invites(b -> InviteList.add(b, name));
        friend = name;
        typed = "";
        edit = null;
    }

    private float friend(InviteList.Book b, InviteList.Friend f, float x, float y, float w) {
        boolean duo = f.name.equalsIgnoreCase(b.duo);
        y = option("friend:always", t("Convidar mesmo fora do jogo", "Invite even when offline"), f.always, x, y, w, () -> invites(z -> f.always = !f.always));
        y = option("friend:duo", t("É a minha dupla: sempre o primeiro", "My duo: always first"), duo, x, y, w, () -> invites(z -> z.duo = duo ? "" : f.name));
        y += k.paragraph(t("Clique na criatura para pôr na lista. O número é a vez: 1 é o primeiro a ser chamado.", "Click a critter to add it. The number is the turn: 1 is called first."), x, y, w, Kit.FAINT, 8, false) + 5;
        int per = w > 330 ? 4 : w > 230 ? 3 : 2;
        float cell = w / per;
        for (Biome biome : Biome.values()) {
            int i = 0;
            for (Critter one : biome.critters()) {
                float cx = x + i % per * cell, cy = y + i / per * 15;
                int turn = f.wants.getOrDefault(one.name(), 0);
                String id = "wants:" + one.key().toLowerCase(Locale.ROOT);
                boolean over = hit(id, cx, cy - 2, cell - 4, 14, Zone.LIST, () -> invites(z -> InviteList.step(f, one.name())));
                k.text(turn == 0 ? "+" : "" + turn, cx + 2, cy, turn == 0 ? Kit.FAINT : tint(biome), 8.5F, turn > 0);
                k.label(one.name(), cx + 14, cy, cell - 20, turn > 0 || over ? Kit.TEXT : Kit.FAINT, 8.5F, false);
                ring(id, cx, cy - 2, cell - 4, 14);
                i++;
            }
            y += (i + per - 1) / per * 15 + 5;
        }
        button("friend:gone", t("Tirar da lista", "Remove from the list"), x, y, w, Zone.LIST, Tone.LINK, () -> invites(z -> InviteList.remove(z, f.name)));
        return y + 20;
    }

    /** Duas por linha. @return o alto da próxima */
    private float mark(Config c, String key, String name, int normal, float left, float y, float w, int i) {
        float half = w / 2, x = left + i % 2 * half;
        int own = CritterMarks.pick(c, key);
        Integer color = c.critterColors.get(key);
        String id = "mark:" + key, swatch = "color:" + key;
        boolean over = hit(id, x + 18, y - 2, half - 32, 14, Zone.LIST, () -> save(() -> {
            CritterMarks.choose(c, key, key.equals(CritterMarks.REWARD) ? own == CritterMarks.ALWAYS ? CritterMarks.NEVER : CritterMarks.ALWAYS : (own + 1) % 3);
        }));
        boolean dye = hit(swatch, x - 2, y - 2, 16, 14, Zone.LIST, () -> save(() -> {
            Integer next = CritterMarks.next(color);
            if (next == null) c.critterColors.remove(key);
            else c.critterColors.put(key, next);
        }));
        int shown = color == null ? normal : 0xFF000000 | color;
        k.plate(x, y, 10, 10, dye ? Kit.TEXT : Kit.EDGE);
        k.plate(x + 1, y + 1, 8, 8, shown);
        ring(swatch, x, y, 10, 10);
        k.label(name, x + 18, y, half - 90, own == CritterMarks.NEVER ? Kit.FAINT : over ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        String told = own == CritterMarks.ALWAYS ? t("sempre", "always") : own == CritterMarks.NEVER ? t("nunca", "never") : t("filtro", "filter");
        right(told, x + half - 16, y, own == CritterMarks.ALWAYS ? GOOD : Kit.FAINT, 8, false);
        ring(id, x + 16, y - 1, half - 30, 12);
        return i % 2 == 0 ? y : y + 15;
    }

    @Override
    protected Scroller main() { return list; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean enter = event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER;
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (event.key() == GLFW.GLFW_KEY_TAB) tab();
        else if (edit != null && enter && page != Page.GROUP) edit = null;
        else if (edit != null && enter) add();
        else if (edit != null && event.key() != GLFW.GLFW_KEY_UP && event.key() != GLFW.GLFW_KEY_DOWN) return write(edit.input(), event);
        else return control(event);
        return true;
    }
}
