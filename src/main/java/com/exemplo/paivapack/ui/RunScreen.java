package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CataLevel;
import com.exemplo.paivapack.core.DungeonRun;
import com.exemplo.paivapack.core.FloorMoney;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Replay;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TeamRun;
import com.exemplo.paivapack.core.Form;
import com.exemplo.paivapack.core.Trainer;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.world.RunCoach;
import com.exemplo.paivapack.world.RunReplays;
import java.time.ZoneId;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** /corrida: o raio-x da última dungeon ou Kuudra, o histórico com filtros, os baús, o tempo em cada sala e quanto falta para o próximo nível. */
public final class RunScreen extends InkScreen {
    public enum Page { RUN, COACH, HISTORY, LOOT, ROOMS, LEVEL }

    private enum Order { NEW, FAST, SCORE, PROFIT, SECRETS }

    private static final long DAY = 86_400_000L;
    /** Zero é tudo; um é hoje, desde a meia-noite. */
    private static final int[] SPANS = {0, 1, 7, 30};

    private static final int CHART = 30;
    /** A altura de uma corrida no histórico, e quantos drops cabem nela. */
    private static final int TALL = 62;
    private static final int DROPS = 4;
    private static final int[] GOALS = {1, 5, 0};
    private static Page page = Page.RUN;
    /** A comparação dos andares é por moedas, e não por XP. */
    private static boolean coins;
    private static String floor = "";
    private static int span;
    private static Order order = Order.NEW;
    /** Os baús somados por item, e não um a um. */
    private static boolean byItem;
    private String query = "";
    /** Listas de milhares de linhas, que só são refeitas quando um filtro muda. */
    private String sortedKey = "";
    private final boolean tracker = RunCoach.hasTracker();
    private List<RunLog.Run> sorted = List.of();
    /** Alguma corrida da lista teve um drop bom: todas abrem espaço para o desenho, e as datas ficam alinhadas. */
    private boolean prized;
    private final Map<String, Long> bests = new java.util.HashMap<>();
    private String lootKey = "";
    private List<RunLog.Loot> loots = List.of();
    private String sumsKey = "";
    private List<Map.Entry<String, double[]>> sums = List.of();
    private static int goal;
    private String taughtKey = "";
    private Trainer.Report taught;
    private List<String> form = List.of();
    private final RunLog log = RunCoach.log();
    private final String me;
    private RunLog.Run run;
    /** A corrida da página, se ela tem replay: o arquivo só é procurado quando ela muda. */
    private RunLog.Run filmed;
    private boolean film;
    private List<RoomBook.Room> rooms;
    private PlayerSource.Lookup account;
    private float y;

    public RunScreen(Page first) {
        super("PaivaSky", null);
        me = net.minecraft.client.Minecraft.getInstance().getUser().getName();
        page = first;
        run = log.last();
        if (floor.isEmpty() || log.runs(floor).isEmpty()) floor = run == null ? "" : run.floor;
    }

    /** O replay da última corrida que tem um; sem nenhum, a página da corrida. */
    public static Screen replay() {
        RunScreen parent = new RunScreen(Page.RUN);
        for (RunLog.Run r : parent.log.runs().reversed()) {
            Replay replay = RunReplays.of(r);
            if (replay == null) continue;
            parent.run = r;
            return new ReplayScreen(parent, r, replay);
        }
        return parent;
    }

    private void watch() {
        Replay replay = RunReplays.of(run);
        if (replay != null) minecraft.gui.setScreen(new ReplayScreen(this, run, replay));
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        Type body = Style.BODY.at(s);
        String[] names = {t("Última corrida", "Last run"), t("Treinador", "Coach"), t("Histórico", "History"), t("Baús", "Chests"), t("Salas", "Rooms"), t("Nível", "Level"), t("Treino", "Training")};
        float x = w - margin;
        for (int i = names.length - 1; i >= 0; i--) {
            if (i == Page.COACH.ordinal() && !PaivaPack.config().runTrainer) continue;
            x -= body.width(names[i]);
            int n = i;
            word("page:" + i, names[i], x, top, page.ordinal() == i, () -> {
                if (n == Page.values().length) minecraft.gui.setScreen(new TrainScreen(this));
                else look(Page.values()[n]);
            });
            x -= 26 * s;
        }
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, heading(), margin, base, Colors.WHITE);
        float from = base + (tall ? 46 : 32) * s;
        float bottom = h - (tall ? 56 : 28) * s;
        if (page == Page.COACH || page == Page.HISTORY || page == Page.LEVEL || page == Page.LOOT) from = floors(margin, from);
        else if (page == Page.RUN && run != null) {
            ink.text(body, new SimpleDateFormat(t("d 'de' MMMM, HH:mm", "MMMM d, HH:mm"), t("pt", "en").equals("pt") ? Locale.of("pt", "BR") : Locale.ENGLISH).format(new Date(run.when)), margin, from, Colors.argb(1, Colors.DIM));
            if (filmed != run) {
                filmed = run;
                film = PaivaPack.config().runReplay && RunReplays.has(run);
            }
            String see = t("Ver o replay", "Watch the replay");
            if (film) pill("replay", see, w - margin - pillWidth(see), from - 21 * s, pillWidth(see), 32 * s, false, this::watch);
        }
        from += (tall ? 56 : 36) * s;
        float left = (wide ? 360 : 240) * s;
        float table = margin + left + (wide ? 96 : 40) * s;
        if (page != Page.ROOMS && (page != Page.LOOT || log.loot("", 0).isEmpty()) && log.runs().isEmpty()) {
            empty(margin, from, t("Nenhuma dungeon guardada ainda.", "No dungeons saved yet."), t("Termine uma com o mod ligado e ela aparece aqui, com o tempo de cada parte, os pontos e as salas.",
                    "Finish one with the mod on and it shows up here, with the time of each part, the points and the rooms."));
            return;
        }
        switch (page) {
            case RUN -> report(margin, table, from, left, w - margin, bottom);
            case COACH -> coach(margin, table, from, left, w - margin, bottom);
            case HISTORY -> history(margin, table, from, left, w - margin, bottom);
            case LOOT -> loot(margin, table, from, left, w - margin, bottom);
            case ROOMS -> rooms(margin, table, from, left, w - margin, bottom);
            case LEVEL -> level(margin, table, from, left, w - margin, bottom);
        }
    }

    private String heading() {
        return switch (page) {
            case RUN -> run == null ? "Dungeon" : run.floor + t(" em ", " in ") + SkyTime.clock(run.time);
            case COACH -> t("Treinador", "Coach");
            case HISTORY -> t("Histórico", "History");
            case LOOT -> t("Baús", "Chests");
            case ROOMS -> t("Salas", "Rooms");
            case LEVEL -> "Catacombs";
        };
    }

    private void look(Page next) {
        page = next;
        rooms = null;
        enter();
    }

    private float floors(float x, float at) {
        List<String> all = new ArrayList<>(log.floors());
        boolean one = page == Page.LEVEL || page == Page.COACH; // só de um andar por vez, e sem filtro de tempo
        if (!one) all.addFirst("");
        else if (floor.isEmpty()) floor = log.floors().isEmpty() ? "" : log.floors().getFirst();
        float start = x;
        float right = w - (w / s >= 1500 ? 112 : 44) * s;
        Type body = Style.BODY.at(s);
        for (String f : all) {
            String name = f.isEmpty() ? t("Todos", "All") : f;
            if (x + body.width(name) > right) {
                x = start;
                at += 28 * s;
            }
            x = word("floor:" + f, name, x, at, f.equals(floor), () -> {
                floor = f;
                enter();
            }) + 22 * s;
        }
        if (one) return at;
        String[] names = {t("Sempre", "All time"), t("Hoje", "Today"), t("7 dias", "7 days"), t("30 dias", "30 days")};
        float taken = 0;
        for (String name : names) taken += body.width(name) + 22 * s;
        if (x + taken > right) at += 28 * s; // muitos andares: o tempo desce uma linha
        for (int i = names.length - 1; i >= 0; i--) {
            int n = i;
            right -= body.width(names[i]);
            word("span:" + i, names[i], right, at, span == i, () -> {
                span = n;
                enter();
            });
            right -= 22 * s;
        }
        return at;
    }

    /** Desde quando vale o filtro de tempo. */
    private static long since() {
        if (span == 0) return 0;
        long midnight = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        return midnight - (SPANS[span] - 1) * DAY;
    }

    private void empty(float x, float at, String title, String text) {
        furthest = 0;
        ink.text(Style.ROW.at(s), title, x, at, 0xFFFFFFFF);
        float line = at + 32 * s;
        for (String l : Style.BODY.at(s).wrap(text, Math.min(w - 2 * x, 620 * s))) {
            ink.text(Style.BODY.at(s), l, x, line, Colors.argb(1, Colors.DIM));
            line += 24 * s;
        }
    }

    private void hero(String label, String value, int color, float x) {
        ink.text(Style.LABEL.at(s), label, x, y, Colors.argb(1, Colors.DIM));
        ink.text(Style.HERO.at(s), value, x, y + 42 * s, Colors.argb(1, color));
        y += 80 * s;
    }

    private void row(String label, String value, int color, float x, float width) {
        Type name = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        ink.text(name, name.fit(label, width - number.width(value) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, color));
        y += 27 * s;
    }

    private void points(String label, int value, int most, float x, float width) {
        row(label, value + "/" + most, value >= most ? Colors.READY : Colors.WHITE, x, width);
        bar(x, y - 17 * s, width, (float) value / most, value >= most ? Colors.READY : Colors.WHITE, 0.8);
        y += 9 * s;
    }

    private static int grade(int score) { return score >= 300 ? Colors.READY : score >= 270 ? Colors.MOON : Colors.WHITE; }

    /** O começo de uma tabela que rola; o conteúdo segue em {@link #y}. */
    private void open(float from, float bottom) {
        window(from - 25 * s, bottom);
        y = from - scroll;
    }

    private void close(float from, float bottom, float right) {
        float content = y + scroll - from;
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(right + 22 * s, from - 25 * s, bottom, content);
    }

    // ---- a corrida

    private void report(float x, float table, float from, float width, float right, float bottom) {
        RunLog.Run best = log.best(run.floor, run);
        y = from;
        if (run.floor.startsWith("K")) {
            hero(t("Tempo", "Time"), SkyTime.clock(run.time), best == null || run.time <= best.time ? Colors.READY : Colors.WHITE, x);
            if (best != null) row(t("Seu melhor", "Your best"), SkyTime.clock(Math.min(best.time, run.time)), Colors.WHITE, x, width);
            row(t("Mortes do grupo", "Team deaths"), "" + run.deaths, run.deaths > 0 ? Colors.DANGER : Colors.WHITE, x, width);
        } else score(x, width);
        if (!run.chests.isEmpty()) row(t("Lucro dos baús", "Chest profit"), Prices.format(run.profit()), run.profit() < 0 ? Colors.DANGER : Colors.READY, x, width);
        splits(best, table, right, from, bottom);
    }

    private void score(float x, float width) {
        hero(t("Pontuação", "Score"), DungeonRun.grade(run.score) + "  " + run.score, grade(run.score), x);
        points(t("Habilidade", "Skill"), run.skill, 100, x, width);
        points(t("Exploração", "Explore"), run.explore, 100, x, width);
        points(t("Tempo", "Speed"), run.speed, 100, x, width);
        row(t("Bônus", "Bonus"), "+" + run.bonus, Colors.WHITE, x, width);
        y += 12 * s;
        row("Secrets", Math.round(run.secrets) + "%", run.secrets >= 100 ? Colors.READY : Colors.WHITE, x, width);
        TeamRun.Part mine = run.of(me);
        if (mine != null && mine.secrets >= 0) row(t("Seus secrets", "Your secrets"), (mine.guess ? "~" : "") + mine.secrets, Colors.WHITE, x, width);
        if (mine != null) row(t("Suas salas", "Your rooms"), "" + mine.rooms(), Colors.WHITE, x, width);
        row(t("Criptas", "Crypts"), run.crypts + "/5", run.crypts >= 5 ? Colors.READY : Colors.WHITE, x, width);
        row(t("Mortes do grupo", "Team deaths"), "" + run.deaths, run.deaths > 0 ? Colors.DANGER : Colors.WHITE, x, width);
        if (run.froze >= RunCoach.NOTICED) row(t("Seu PC travou", "Your PC froze"), SkyTime.clock(run.froze), Colors.DANGER, x, width);
        if (run.lag >= RunCoach.NOTICED) row(t("Servidor atrasou", "Server lag"), SkyTime.clock(run.lag), Colors.DANGER, x, width);
        if (run.xp > 0) row("XP", SkyTime.number(run.xp), Colors.WHITE, x, width);
    }

    private void splits(RunLog.Run best, float table, float right, float from, float bottom) {
        open(from, bottom);
        List<RunLog.Lap> laps = RunLog.laps(run, best);
        section(best == null ? t("Partes", "Splits") : t("Partes, contra a sua melhor (" + SkyTime.clock(best.time) + ")", "Splits, against your best (" + SkyTime.clock(best.time) + ")"), table);
        long longest = laps.stream().mapToLong(l -> Math.max(l.took(), l.than())).max().orElse(1);
        for (RunLog.Lap l : laps) {
            String gap = l.than() < 0 ? "" : (l.lost() > 0 ? "+" : "-") + SkyTime.clock(Math.abs(l.lost()));
            line(DungeonRun.partName(run.floor, l.key()), gap, l.lost() > 0 ? Colors.DANGER : Colors.READY, SkyTime.clock(l.took()), (float) l.took() / longest, table, right);
            if (l.than() > 0) ink.rect(table + (right - table) * l.than() / longest, y - 34 * s, 2 * s, 8 * s, 0xFFFFFFFF); // até onde foi a melhor
        }
        if (!run.chests.isEmpty()) {
            y += 22 * s;
            section(t("Baús", "Chests"), table);
            for (RunLog.Loot c : run.chests) chest(c, table, right);
        }
        if (!run.team.isEmpty()) {
            y += 22 * s;
            section(t("O que cada um fez", "What each one did"), table);
            List<TeamRun.Part> team = run.team.stream().sorted(Comparator.comparingInt(TeamRun.Part::rooms).reversed()).toList();
            for (TeamRun.Part p : team) {
                line(p.name, p.found(), Colors.READY, p.rooms() + (p.rooms() == 1 ? t(" sala", " room") : t(" salas", " rooms")), (float) p.rooms() / Math.max(1, team.getFirst().rooms()), table, right);
            }
        }
        if (!run.rooms.isEmpty()) {
            y += 22 * s;
            section(t("Onde você ficou mais tempo", "Where you spent the most time"), table);
            List<RunLog.Visit> slow = run.rooms.stream().sorted(Comparator.comparingLong(RunLog.Visit::time).reversed()).limit(8).toList();
            for (RunLog.Visit v : slow) {
                boolean all = v.total() > 0 && v.found() >= v.total();
                line(RoomBook.name(v.room()), v.total() == 0 ? "" : v.found() + "/" + v.total() + " secrets", all ? Colors.READY : Colors.DIM, SkyTime.clock(v.time()), (float) v.time() / slow.getFirst().time(), table, right);
            }
        }
        if (!run.falls.isEmpty()) {
            y += 22 * s;
            section(t("Mortes", "Deaths"), table);
            for (RunLog.Fall f : run.falls) line(f.who(), f.by().isEmpty() ? "" : f.by(), Colors.DIM, SkyTime.clock(f.at()), -1, table, right);
        }
        close(from, bottom, right);
    }

    private void section(String name, float x) {
        ink.text(Style.LABEL.at(s), name, x, y, Colors.argb(1, Colors.DIM));
        y += 34 * s;
    }

    /** @param part de 0 a 1, ou negativo para não ter barra */
    private void line(String name, String middle, int color, String value, float part, float x, float right) {
        Type body = Style.BODY.at(s);
        Type number = Style.VALUE.at(s);
        float mid = right - 130 * s;
        ink.text(body, body.fit(name, mid - body.width(middle) - x - 20 * s), x, y, Colors.argb(1, Colors.WHITE));
        ink.text(body, middle, mid - body.width(middle), y, Colors.argb(1, color));
        ink.text(number, value, right - number.width(value), y, 0xFFFFFFFF);
        if (part >= 0) bar(x, y + 13 * s, right - x, part, Colors.WHITE, 0.55);
        y += (part < 0 ? 30 : 44) * s;
    }

    // ---- o treinador

    private void coach(float x, float table, float from, float width, float right, float bottom) {
        List<RunLog.Run> all = log.runs(floor);
        String key = floor + "/" + all.size();
        if (!key.equals(taughtKey)) {
            taughtKey = key;
            taught = Trainer.read(all, me);
            form = PaivaPack.config().bestHours ? Form.lines(log.runs(), ZoneId.systemDefault()) : List.of();
        }
        Trainer.Report r = taught;
        if (r == null) {
            int left = Trainer.ENOUGH - all.size();
            empty(x, from, t("Ainda são poucas corridas de " + floor + ".", "Too few runs of " + floor + " yet."), left == 1 ? t("Falta 1 para dar para comparar.", "1 more to be able to compare.")
                    : t("Faltam " + left + " para dar para comparar.", left + " more to be able to compare."));
            return;
        }
        y = from;
        hero(t("O seu tempo de costume", "Your usual time"), SkyTime.clock(r.usual()), Colors.WHITE, x);
        row(t("Seu melhor", "Your best"), SkyTime.clock(r.best()), Colors.WHITE, x, width);
        row(t("Somando as melhores", "Best parts added up"), SkyTime.clock(r.ideal()), Colors.READY, x, width);
        if (r.trend() != 0) row(r.trend() < 0 ? t("Ficando mais rápido", "Getting faster") : t("Ficando mais lento", "Getting slower"), (r.trend() < 0 ? "-" : "+") + SkyTime.clock(Math.abs(r.trend())), r.trend() < 0 ? Colors.READY : Colors.DANGER, x, width);
        if (r.best300() >= 0) row("S+", r.best300() + "%", r.best300() >= 90 ? Colors.READY : Colors.WHITE, x, width);
        row(t("Suas mortes por corrida", "Your deaths per run"), String.format(t("pt", "en").equals("pt") ? Locale.of("pt", "BR") : Locale.ENGLISH, "%.1f", (double) r.deaths() / r.runs()), r.deaths() > 0 ? Colors.DANGER : Colors.READY, x, width);
        if (!r.killer().isEmpty()) row(t("Quem mais mata você", "What kills you most"), r.killer(), Colors.WHITE, x, width);
        if (!form.isEmpty()) {
            y += 22 * s;
            section(t("Quando você joga melhor", "When you play best"), x);
            Type body = Style.BODY.at(s);
            for (String said : form) {
                for (String l : body.wrap(said, width)) {
                    ink.text(body, l, x, y, Colors.argb(0.86, Colors.WHITE));
                    y += 24 * s;
                }
                y += 8 * s;
            }
        }
        open(from, bottom);
        Trainer.Part worst = r.parts().isEmpty() ? null : r.parts().getFirst();
        if (worst != null && worst.lost() > 0) {
            ink.text(Style.LABEL.at(s), t("O que mais atrasa você", "What slows you the most"), table, y, Colors.argb(1, Colors.DIM));
            String name = DungeonRun.partName(floor, worst.key());
            ink.text(Style.HERO.at(s), Style.HERO.at(s).fit(name + "  +" + SkyTime.clock(worst.lost()), right - table), table, y + 42 * s, 0xFFFFFFFF);
            y += 88 * s;
        }
        section(t("Cada parte nas últimas " + r.runs() + ", contra a sua melhor", "Each part in the last " + r.runs() + ", against your best"), table);
        long longest = r.parts().stream().mapToLong(Trainer.Part::usual).max().orElse(1);
        for (Trainer.Part p : r.parts()) {
            line(DungeonRun.partName(floor, p.key()), p.lost() > 0 ? "+" + SkyTime.clock(p.lost()) : "", Colors.DANGER, SkyTime.clock(p.usual()), (float) p.usual() / Math.max(1, longest), table, right);
            ink.rect(table + (right - table) * p.best() / Math.max(1, longest), y - 34 * s, 2 * s, 8 * s, 0xFFFFFFFF); // até onde foi a melhor
        }
        if (r.best300() >= 0 && r.skill() + r.explore() + r.speed() >= 1) {
            y += 22 * s;
            section(t("Pontos que você deixa para trás, em média", "Points you leave behind, on average"), table);
            lost(t("Habilidade", "Skill"), t("mortes, puzzles e salas", "deaths, puzzles and rooms"), r.skill(), table, right);
            lost(t("Exploração", "Explore"), t("secrets e salas", "secrets and rooms"), r.explore(), table, right);
            lost(t("Tempo", "Speed"), t("passou do limite do andar", "over the floor's time limit"), r.speed(), table, right);
        }
        close(from, bottom, right);
    }

    private void lost(String name, String why, double points, float x, float right) {
        if (points < 0.5) return;
        line(name, why, Colors.DIM, "-" + Math.round(points), (float) points / 100, x, right);
    }

    // ---- o histórico

    private void history(float x, float table, float from, float width, float right, float bottom) {
        long since = since();
        List<RunLog.Run> all = log.runs(floor).stream().filter(r -> r.when >= since).toList();
        if (all.isEmpty()) {
            empty(x, from, t("Nenhuma run com esse filtro.", "No runs with this filter."), t("Escolha outro andar ou mais dias.", "Pick another floor or more days."));
            return;
        }
        long best = all.stream().filter(r -> !r.lost).mapToLong(r -> r.time).min().orElse(0); // uma perdida não é recorde
        double profit = all.stream().mapToDouble(RunLog.Run::profit).sum();
        boolean one = !floor.isEmpty();
        y = from;
        if (one && best > 0) hero(t("Melhor tempo", "Best time"), SkyTime.clock(best), Colors.READY, x);
        else hero(t("Lucro", "Profit"), Prices.format(profit), profit < 0 ? Colors.DANGER : Colors.READY, x);
        row(t("Corridas", "Runs"), "" + all.size(), Colors.WHITE, x, width);
        row(t("Tempo médio", "Average time"), SkyTime.clock((long) all.stream().mapToLong(r -> r.time).average().orElse(0)), Colors.WHITE, x, width);
        if (one) row(t("De uma até a próxima", "From one to the next"), SkyTime.clock(log.cycle(floor)), Colors.WHITE, x, width);
        if (one && profit != 0) row(t("Lucro", "Profit"), Prices.format(profit), profit > 0 ? Colors.READY : Colors.DANGER, x, width);
        long looted = all.stream().filter(r -> !r.chests.isEmpty()).count();
        double each = looted > 0 ? profit / looted : one ? FloorMoney.each(Notes.book(), floor) : 0;
        if (each != 0) row(t("Lucro por corrida", "Profit per run"), Prices.format(each), each > 0 ? Colors.READY : Colors.DANGER, x, width);
        double found = RunLog.secrets(all, me);
        if (found >= 0) row(t("Seus secrets por corrida", "Your secrets per run"), String.format(Locale.ROOT, "%.1f", found), Colors.WHITE, x, width);
        List<RunLog.Run> scored = all.stream().filter(r -> r.score > 0).toList();
        if (!scored.isEmpty()) row("S+", Math.round(100F * scored.stream().filter(r -> r.score >= 300).count() / scored.size()) + "%", Colors.WHITE, x, width);
        List<Map.Entry<String, Integer>> killers = log.killers(floor, me);
        if (!killers.isEmpty()) {
            y += 12 * s;
            row(t("O que mais mata você", "What kills you most"), "", Colors.WHITE, x, width);
            for (var k : killers.subList(0, Math.min(3, killers.size()))) row(k.getKey(), k.getValue() + "x", Colors.DANGER, x, width);
        }
        y += 14 * s;
        boolean fits = y < bottom - 40 * s;
        if (fits) tools(x);
        open(from, bottom);
        List<RunLog.Run> recent = all.subList(Math.max(0, all.size() - CHART), all.size());
        if (one && recent.size() > 1) chart(recent, table, right);
        String[] names = {t("Mais novas", "Newest"), t("Mais rápidas", "Fastest"), t("Mais pontos", "Best score"), t("Mais lucro", "Most profit"), t("Mais secrets", "Most secrets")};
        float at = table;
        for (Order o : Order.values()) at = word("order:" + o, names[o.ordinal()], at, y, o == order, () -> order = o) + 22 * s;
        y += 40 * s;
        String key = floor + "/" + since + "/" + order + "/" + log.runs().size();
        if (!key.equals(sortedKey)) {
            sortedKey = key;
            bests.clear();
            sorted = new ArrayList<>(all.reversed());
            if (order == Order.FAST) sorted.sort(Comparator.comparingLong(r -> r.time));
            else if (order == Order.SCORE) sorted.sort(Comparator.comparingInt((RunLog.Run r) -> r.score).reversed());
            else if (order == Order.PROFIT) sorted.sort(Comparator.comparingDouble(RunLog.Run::profit).reversed());
            else if (order == Order.SECRETS) sorted.sort(Comparator.comparingInt((RunLog.Run r) -> r.of(me) == null ? -1 : r.of(me).secrets).reversed());
            prized = sorted.stream().anyMatch(r -> !r.good().isEmpty());
        }
        for (RunLog.Run r : sorted) {
            if (y - 25 * s > bottom || y + (TALL - 20) * s < from - 25 * s) { // milhares de linhas, e só as da tela são desenhadas
                y += TALL * s;
                continue;
            }
            float top = y - 25 * s;
            boolean over = spot("run:" + r.when, table, top, right - table, TALL * s, () -> {
                run = r;
                look(Page.RUN);
            });
            if (over) ink.rect(table, top, right - table, TALL * s, Colors.argb(0.05, Colors.WHITE));
            String gain = r.chests.isEmpty() ? "" : Prices.format(r.profit());
            Type body = Style.BODY.at(s);
            ink.text(body, gain, right - 240 * s - body.width(gain), y, Colors.argb(1, r.profit() < 0 ? Colors.DANGER : Colors.READY));
            float left = table + (prized ? 44 * s : 0);
            Type small = Style.DETAIL.at(s);
            String when = new SimpleDateFormat("dd/MM HH:mm").format(new Date(r.when)) + (one ? "" : "   " + r.floor);
            ink.text(small, small.fit(r.about(me), right - 130 * s - left), left, y + 20 * s, Colors.argb(1, Colors.DIM));
            drops(r.good(), table, left + body.width(when) + 22 * s, right - 250 * s - body.width(gain), over);
            String points = r.score == 0 ? "" : DungeonRun.grade(r.score) + " " + r.score;
            Type number = Style.VALUE.at(s);
            String clock = SkyTime.clock(r.time);
            ink.text(body, when, left, y, 0xFFFFFFFF);
            ink.text(body, points, right - 130 * s - body.width(points), y, Colors.argb(1, grade(r.score)));
            ink.text(number, clock, right - number.width(clock), y, 0xFFFFFFFF);
            long record = one ? best : bests.computeIfAbsent(r.floor, log::record);
            if (record > 0) bar(table, y + 31 * s, right - table, Math.min(1, (float) record / Math.max(1, r.time)), Colors.WHITE, 0.55);
            y += TALL * s;
        }
        if (!fits) {
            y += 10 * s;
            tools(table);
        }
        close(from, bottom, right);
    }

    /** O melhor drop na frente da corrida, com o nome; os outros em seguida, menores. */
    private void drops(List<RunLog.Thing> good, float front, float x, float end, boolean over) {
        if (good.isEmpty()) return;
        item(icon(good.getFirst()), front, y - 15 * s, 34 * s, false);
        Type small = Style.DETAIL.at(s);
        int more = Math.min(DROPS, good.size()) - 1;
        String name = small.fit(good.getFirst().name(), Math.max(0, end - x - more * 26 * s));
        ink.text(small, name, x, y, Colors.argb(1, Colors.READY));
        x += small.width(name) + 10 * s;
        for (int i = 1; i <= more && x + 20 * s < end; i++, x += 26 * s) item(icon(good.get(i)), x, y - 15 * s, 20 * s, false);
        if (over) tip(good.stream().map(i -> i.name() + "  " + Prices.format(i.worth())).toList());
    }

    private static ItemStack icon(RunLog.Thing i) {
        ItemStack here = ChestValue.icon(i.name(), i.key());
        return here.isEmpty() ? new ItemStack(Items.CHEST) : here;
    }

    /** O tempo de cada corrida, da mais antiga à mais nova: quanto mais baixo, mais rápida. */
    private void chart(List<RunLog.Run> runs, float x, float right) {
        float tall = 120 * s;
        long most = runs.stream().mapToLong(r -> r.time).max().orElse(1);
        long least = runs.stream().mapToLong(r -> r.time).min().orElse(0);
        section(t("Tempo das últimas " + runs.size(), "Time of the last " + runs.size()), x);
        float top = y - 10 * s;
        float step = (right - x) / (runs.size() - 1);
        float px = 0;
        float py = 0;
        for (int i = 0; i < runs.size(); i++) {
            float at = x + i * step;
            float high = top + tall * (most == least ? 0.5F : 1 - (float) (runs.get(i).time - least) / (most - least));
            if (i > 0) ink.line(px, py, at, high, Math.max(1.5F, 2 * s), 0xFFFFFFFF);
            px = at;
            py = high;
            if (runs.get(i).time == least) ink.dot(at - 4 * s, high - 4 * s, 8 * s, Colors.argb(1, Colors.READY));
        }
        ink.rect(x, top + tall + 14 * s, right - x, line(), Colors.argb(0.13, Colors.WHITE));
        y = top + tall + 54 * s;
    }

    /** Levar para uma planilha, e trazer o que o Dungeon Run Tracker guardou. */
    private void tools(float x) {
        word("export", t("Salvar em planilha", "Save as a spreadsheet"), x, y, false, () -> {
            java.nio.file.Path file = RunCoach.export();
            Alerts.quiet(file == null ? t("Não deu para salvar", "Could not save") : t("Salvo na pasta paivasky", "Saved in the paivasky folder"));
            if (file != null) net.minecraft.util.Util.getPlatform().openPath(file.getParent());
        });
        y += 28 * s;
        if (!tracker) return;
        word("bring", t("Trazer do Dungeon Run Tracker", "Bring from Dungeon Run Tracker"), x, y, false, () -> {
            int came = RunCoach.bring();
            sortedKey = lootKey = sumsKey = "";
            Alerts.quiet(came < 0 ? t("Não deu para ler o arquivo dele", "Could not read its file") : came + t(" runs novas", " new runs"));
        });
        y += 28 * s;
    }

    // ---- os baús

    private static String chestName(RunLog.Loot c) { return c.chest.replace(" Chest", ""); }

    private void chest(RunLog.Loot c, float x, float right) {
        Type body = Style.BODY.at(s);
        Type small = Style.DETAIL.at(s);
        Type number = Style.VALUE.at(s);
        String coins = Prices.format(c.profit());
        ink.text(body, chestName(c), x, y, 0xFFFFFFFF);
        String about = c.cost > 0 ? t("custou ", "cost ") + Prices.format(c.cost) : t("de graça", "free");
        ink.text(small, about, x + 110 * s, y, Colors.argb(1, Colors.DIM));
        ink.text(number, coins, right - number.width(coins), y, Colors.argb(1, c.profit() < 0 ? Colors.DANGER : Colors.READY));
        String items = String.join(", ", c.items.stream().map(RunLog.Thing::name).toList());
        ink.text(small, small.fit(items, right - x), x, y + 21 * s, Colors.argb(1, 0xB8B8B8));
        y += 54 * s;
    }

    private void loot(float x, float table, float from, float width, float right, float bottom) {
        long since = since();
        String key = floor + "/" + since + "/" + log.runs().size();
        if (!key.equals(lootKey)) {
            lootKey = key;
            loots = log.loot(floor, since);
        }
        List<RunLog.Loot> all = loots;
        double profit = all.stream().mapToDouble(RunLog.Loot::profit).sum();
        y = from;
        hero(t("Lucro", "Profit"), Prices.format(profit), profit < 0 ? Colors.DANGER : Colors.READY, x);
        row(t("Baús abertos", "Chests opened"), "" + all.size(), Colors.WHITE, x, width);
        if (!all.isEmpty()) {
            row(t("Média por baú", "Average per chest"), Prices.format(profit / all.size()), Colors.WHITE, x, width);
            row(t("Gasto para abrir", "Spent to open"), Prices.format(all.stream().mapToDouble(c -> c.cost).sum()), Colors.WHITE, x, width);
            RunLog.Loot top = all.stream().max(Comparator.comparingDouble(RunLog.Loot::profit)).orElseThrow();
            row(t("Melhor baú", "Best chest"), top.floor + "  " + Prices.format(top.profit()), Colors.READY, x, width);
        }
        float at = word("loot:one", t("Baús", "Chests"), table, from, !byItem, () -> byItem = false) + 22 * s;
        at = word("loot:item", t("Itens", "Items"), at, from, byItem, () -> byItem = true) + 34 * s;
        field("loot", query, t("Procurar item", "Search item"), at, from - 23 * s, Math.min(260 * s, right - at), 30, text -> query = text);
        String low = query.strip().toLowerCase(Locale.ROOT);
        float start = from + 46 * s;
        open(start, bottom);
        if (byItem) {
            if (!sumsKey.equals(key + low)) {
                sumsKey = key + low;
                sums = sums(all, low);
            }
            float most = sums.isEmpty() ? 1 : (float) Math.max(1, sums.getFirst().getValue()[1]);
            for (var e : sums) line(e.getKey(), Math.round(e.getValue()[0]) + "x", Colors.DIM, Prices.format(e.getValue()[1]), (float) e.getValue()[1] / most, table, right);
        } else for (RunLog.Loot c : all) {
            if (!low.isEmpty() && c.items.stream().noneMatch(i -> i.name().toLowerCase(Locale.ROOT).contains(low))) continue;
            if (y - 20 * s < bottom && y + 40 * s > start - 25 * s) {
                String when = c.floor + "   " + new SimpleDateFormat("dd/MM HH:mm").format(new Date(c.when));
                Type small = Style.DETAIL.at(s);
                ink.text(small, when, right - 130 * s - small.width(when), y, Colors.argb(1, Colors.DIM));
                chest(c, table, right);
            } else y += 54 * s;
        }
        if (all.isEmpty() || y == start - scroll) {
            ink.text(Style.BODY.at(s), all.isEmpty() ? t("Os baús que você abrir aparecem aqui.", "The chests you open show up here.") : t("Nada com esse nome.", "Nothing with that name."), table, y, Colors.argb(1, Colors.DIM));
        }
        close(start, bottom, right);
    }

    /** Quantas vezes cada item veio e quanto somou, do que mais rendeu ao que menos. */
    private static List<Map.Entry<String, double[]>> sums(List<RunLog.Loot> all, String low) {
        Map<String, double[]> found = new java.util.HashMap<>();
        for (RunLog.Loot c : all) for (RunLog.Thing i : c.items) {
            if (!i.name().toLowerCase(Locale.ROOT).contains(low)) continue;
            double[] sum = found.computeIfAbsent(i.name().replaceFirst(" x[\\d,]+$", ""), k -> new double[2]);
            sum[0]++;
            sum[1] += i.worth();
        }
        return found.entrySet().stream().sorted(Comparator.comparingDouble((Map.Entry<String, double[]> e) -> e.getValue()[1]).reversed()).toList();
    }

    @Override
    protected void typed(String text) { if ("loot".equals(typing)) query = text; }

    // ---- as salas

    private void rooms(float x, float table, float from, float width, float right, float bottom) {
        if (rooms == null) rooms = RunCoach.rooms();
        if (rooms.isEmpty()) {
            empty(x, from, t("Nenhuma sala guardada ainda.", "No rooms saved yet."), t("O mod anota o seu tempo em cada sala no fim de cada dungeon.", "The mod notes your time in each room at the end of each dungeon."));
            return;
        }
        y = from;
        hero(t("Salas conhecidas", "Known rooms"), "" + rooms.size(), Colors.WHITE, x);
        for (String l : Style.BODY.at(s).wrap(t("As mais demoradas primeiro. O recorde só conta quando a sala acabou com todos os secrets.",
                "The slowest first. A record only counts when the room ended with all its secrets."), width)) {
            ink.text(Style.BODY.at(s), l, x, y, Colors.argb(1, Colors.DIM));
            y += 24 * s;
        }
        open(from, bottom);
        long longest = rooms.getFirst().average();
        for (RoomBook.Room r : rooms) {
            String middle = (r.missed() > 0 ? r.missed() + t(" secrets esquecidos   ", " secrets missed   ") : "") + (r.best() > 0 ? t("recorde ", "best ") + SkyTime.clock(r.best()) : "");
            if (PaivaPack.config().roomStudy) spot("study:" + r.name(), table, y - 18 * s, right - table, 40 * s, () -> minecraft.gui.setScreen(new RoomScreen(this, r.name())));
            line(RoomBook.name(r.name()) + "  " + r.times() + "x", middle, r.missed() > 0 ? Colors.MYTHIC : Colors.DIM, SkyTime.clock(r.average()), (float) r.average() / longest, table, right);
        }
        close(from, bottom, right);
    }

    // ---- o nível

    private void level(float x, float table, float from, float width, float right, float bottom) {
        if (account == null) account = PlayerSource.find(me);
        double read = account.member().number("stats.dungeons.catacombsExperience");
        if (read > Notes.book().get(RunCoach.XP)) Notes.book().set(RunCoach.XP, (long) read);
        double xp = Notes.book().get(RunCoach.XP);
        y = from;
        if (xp == 0) {
            hero(t("Seu nível", "Your level"), "-", Colors.DIM, x);
            for (String l : Style.BODY.at(s).wrap(t("Esperando o seu perfil. Sem ele, dá para ver ao lado quanto XP cada andar rende.", "Waiting for your profile. Without it, you can still see how much XP each floor gives."), width)) {
                ink.text(Style.BODY.at(s), l, x, y, Colors.argb(1, Colors.DIM));
                y += 24 * s;
            }
        }
        double now = CataLevel.of(xp);
        int to = GOALS[goal] == 0 ? Math.max(50, (int) now + 1) : (int) now + GOALS[goal];
        double need = CataLevel.total(to) - xp;
        double each = log.xp(floor);
        if (xp > 0) {
            hero(t("Seu nível", "Your level"), String.format(Locale.ROOT, "%.2f", now).replace('.', t(",", ".").charAt(0)), Colors.WHITE, x);
            float at = x;
            for (int i = 0; i < GOALS.length; i++) {
                int n = i;
                at = word("goal:" + i, GOALS[i] == 0 ? t("até o 50", "to 50") : "+" + GOALS[i], at, y, goal == i, () -> goal = n) + 24 * s;
            }
            y += 40 * s;
            row(t("Falta para o ", "Left for ") + to, SkyTime.number(need) + " XP", Colors.WHITE, x, width);
            if (each > 0) {
                long runs = (long) Math.ceil(need / each);
                row(t("Corridas de ", "Runs of ") + floor, SkyTime.number(runs), Colors.WHITE, x, width);
                row(t("No seu ritmo", "At your pace"), hours(runs * log.cycle(floor)), Colors.READY, x, width);
            }
        }
        open(from, bottom);
        ink.text(Style.LABEL.at(s), t("Quanto cada andar rende para você", "What each floor gives you"), table, y, Colors.argb(1, Colors.DIM));
        String[] kinds = {"XP", t("Moedas", "Coins")};
        float at = right - Style.BODY.at(s).width(kinds[0]) - Style.BODY.at(s).width(kinds[1]) - 24 * s;
        for (int i = 0; i < 2; i++) {
            boolean money = i == 1;
            at = word("gain:" + i, kinds[i], at, y, coins == money, () -> coins = money) + 24 * s;
        }
        y += 40 * s;
        List<String> floors = new ArrayList<>(log.floors());
        if (!coins) floors.removeIf(f -> f.startsWith("K")); // o Kuudra não dá XP de Catacombs
        floors.sort(Comparator.comparingDouble(this::hourly).reversed());
        double most = floors.isEmpty() ? 1 : Math.max(1, hourly(floors.getFirst()));
        for (String f : floors) {
            if (coins) {
                money(f, most, table, right);
                continue;
            }
            double xpEach = log.xp(f);
            line(f, xpEach == 0 ? t("o jogo ainda não disse o XP", "the game has not told the XP yet") : SkyTime.number(xpEach) + t(" XP por corrida", " XP per run"), Colors.DIM,
                    xpEach == 0 ? "-" : SkyTime.number(hourly(f)) + t(" por hora", " per hour"), (float) (hourly(f) / most), table, right);
        }
        close(from, bottom, right);
    }

    /** Quanto o andar rende por hora no ritmo do jogador, em XP ou em moedas. */
    private double hourly(String f) { return (coins ? FloorMoney.each(Notes.book(), f) : log.xp(f)) * 3_600_000.0 / Math.max(1, log.cycle(f)); }

    private void money(String f, double most, float x, float right) {
        long runs = FloorMoney.runs(Notes.book(), f);
        double each = FloorMoney.each(Notes.book(), f);
        line(f, runs == 0 ? t("nenhum baú aberto ainda", "no chest opened yet") : Prices.format(each) + t(" por corrida (" + runs + (runs == 1 ? " contada)" : " contadas)"), " per run (" + runs + " counted)"), runs == 0 ? Colors.DIM : each < 0 ? Colors.DANGER : Colors.DIM,
                runs == 0 ? "-" : Prices.format(hourly(f)) + t(" por hora", " per hour"), (float) Math.max(0, hourly(f) / most), x, right);
    }

    private static String hours(long ms) {
        long minutes = ms / 60_000;
        return minutes < 60 ? minutes + "min" : minutes / 60 + "h " + minutes % 60 + "min";
    }
}
