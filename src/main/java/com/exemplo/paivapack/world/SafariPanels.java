package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.Miria;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.exemplo.paivapack.core.SafariStyle;
import com.exemplo.paivapack.core.SafariStyle.Goal;
import com.exemplo.paivapack.core.ScrappyFoods;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.Row.Bit;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Os painéis do Safari: os títulos, as linhas, a ordem e as cores são as do Sparkling Mutuals 6.1.0 (LGPL-2.1-only), lidas do próprio mod;
 * o desenho é o dos nossos painéis.
 */
final class SafariPanels {
    static final int GOLD = 0xFFC95C;
    private static final int AQUA = 0x55FFFF;
    private static final int GRAY = Colors.DIM;
    /** A linha do progresso que soma todos os biomas. */
    static final String ALL = "ALL";
    private static final Row SPACE = Row.text("");
    private static final List<String> FOODS = List.of("Bag of Seeds", "Wriggleworm", "Yogi Berry");

    private SafariPanels() { }

    /** Um painel com título e cor que mudam com a partida. */
    private static final class Live extends Panel {
        private final Supplier<String> title;
        private final IntSupplier color;

        Live(String id, String pt, String en, Stack.Side side, BooleanSupplier on, Supplier<String> title, IntSupplier color, Supplier<List<Row>> rows, Supplier<List<Row>> sample) {
            super(id, pt, en, side, on, rows, sample);
            this.title = title;
            this.color = color;
        }

        @Override
        protected String heading() {
            String now = title.get();
            return now == null ? super.heading() : now;
        }

        @Override
        protected int accent() { return color.getAsInt(); }

        @Override
        protected boolean rimmed() { return style().biomeRims; }
    }

    static void register(Config c) {
        Hud.add(new Live("safari", "Critter Safari", "Critter Safari", Stack.Side.LEFT, () -> c.safari, SafariPanels::clock, () -> -1, SafariPanels::progress, () -> List.of(
                Row.of(t("Lucro", "Profit"), "2.4M", GOLD), SPACE, Row.bar(t("Concluídas", "Completed"), "22/37", Colors.WHITE, 0.59), SPACE, Row.bar("Forest", "9/9", tint(Biome.FOREST), 1),
                Row.bar("Cavern", "7/9", tint(Biome.CAVERN), 0.78), Row.bar("Icy", "6/9", tint(Biome.ICY), 0.67), Row.bar("Haunted", "0/10", tint(Biome.HAUNTED), 0))));
        Hud.add(new Live("safarihotspot", "Hotspots do grupo", "Hotspots", Stack.Side.RIGHT, () -> c.safariHotspot, () -> SafariParty.runs() == 0 ? null : "Hotspots, " + SafariParty.runs() + (SafariParty.runs() == 1 ? t(" partida", " run") : t(" partidas", " runs")), () -> -1, SafariPanels::hotspots, () -> List.of(
                share("Ana", Biome.ICY, Biome.HAUNTED, 1), share("Beto", Biome.CAVERN, Biome.CAVERN, 0), share("Caio", Biome.FOREST, Biome.FOREST, 2), share(t("Você", "You"), Biome.HAUNTED, Biome.ICY, 1))));
        Hud.add(new Live("safariscrappy", "Armadillos", "Armadillo Locator", Stack.Side.RIGHT, () -> c.safariScrappy, SafariPanels::armadilloTitle, () -> tint(Biome.CAVERN), SafariPanels::armadillos, () -> List.of(
                food(new SafariExtra.Spot(new net.minecraft.world.phys.Vec3(-99, 95, 20), ScrappyFoods.Food.WHEAT, true)), food(new SafariExtra.Spot(new net.minecraft.world.phys.Vec3(-140, 90, 68), ScrappyFoods.Food.FISH, false)),
                food(new SafariExtra.Spot(new net.minecraft.world.phys.Vec3(-73, 86, 91), null, false)))));
        Hud.add(new Live("safaripaga", "Criaturas que rendem", "Profitable critters", Stack.Side.RIGHT, () -> c.safariPaid, SafariPanels::paidTitle, SafariPanels::biome, SafariPanels::paid, () -> List.of(
                critter("Foxtrot", t("faltam 3", "3 left"), Colors.WHITE), critter("Bluebird", t("Usar comida de ave", "Use bird food"), Colors.WHITE), critter("Honeybug", t("Todas capturadas", "All caught"), Colors.READY))));
        Hud.add(new Live("miria", "Concurso da Miria", "Miria's Contest", Stack.Side.RIGHT, () -> c.miria, () -> null, () -> SkyBlock.active() && Miria.left(SafariKeeper.clock.get()) > 0 && SafariKeeper.ticket() ? Colors.READY : GOLD, SafariPanels::contest, () -> List.of(
                Row.of(t("Tempo do concurso", "Contest Time"), "12:40", Colors.READY), Row.of(t("Faixa", "Bracket"), "Rare", Rarity.soft("RARE")), Row.of(t("Pontos", "Score"), "1,234", GOLD), ticket(true))));
        Hud.add(new Live("safarifalta", "Criaturas que faltam", "Missing critters", Stack.Side.RIGHT, () -> c.safariMissing, SafariPanels::leftTitle, SafariPanels::biome, SafariPanels::missing, () -> List.of(
                critter("Scrappy", t("2/3 conferidas", "2/3 checked"), GRAY), critter("Gemzie", t("0/3 conferidas", "0/3 checked"), GRAY), critter("Driftling", "", GRAY), critter("Snoozle", "", GRAY))));
        Hud.add(new Live("safariobj", "Objetivos do bioma", "Biome Objectives", Stack.Side.LEFT, () -> c.safariGoals, () -> null, SafariPanels::biome, SafariPanels::goals, () -> List.of(
                text(t("Capturar todas as únicas", "Capture all uniques"), 0xDDDDDD), gems(Set.of("Lime Gem")), number(t("Paredes do Snoozle", "Snoozle walls"), 2, 0xACC9DE), number(t("Montes", "Mounds"), 7, 0xD8BEA6))));
        Hud.add(new Live("safaricapturas", "Capturas do bioma", "Biome captures", Stack.Side.RIGHT, () -> c.safariCaptures, SafariPanels::capturesTitle, SafariPanels::biome, SafariPanels::captures, () -> List.of(
                critter("Strongarm", "4", Colors.READY).marked(Row.DONE), critter("Tepid", "5", Colors.DANGER).marked(Row.LEFT), critter("Polaris", "2", Colors.WHITE).marked(Row.UNSURE), SPACE,
                Row.of(t("Total de capturas", "Total captures"), "11", GRAY))));
        Hud.add(new Live("safaritempos", "Tempos do Safari", "Safari Splits", Stack.Side.LEFT, () -> c.safariSplits, () -> null, () -> -1, SafariPanels::splits, () -> List.of(
                Row.of("Forest", "1:13.204").named(tint(Biome.FOREST)), Row.of("Cavern", "2:41.870").named(tint(Biome.CAVERN)), Row.of("Icy", "—", GRAY).named(tint(Biome.ICY)), Row.of("Haunted", "—", GRAY).named(tint(Biome.HAUNTED)))));
    }

    private static SafariStyle style() { return PaivaPack.config().safariStyle; }

    private static int tint(Biome b) { return Colors.soft(style().tint(b, b.color)); }

    private static SafariRun run() { return Critters.run(); }

    /** Dentro do Safari, na entrada dele ou em todo lugar, como o jogador escolheu. */
    static boolean shown() {
        int where = style().where;
        return SkyBlock.active() && (where == 2 || Forest.safari() || where == 1 && entrance());
    }

    private static boolean entrance() {
        for (String line : SkyBlock.board()) {
            String low = line.toLowerCase(Locale.ROOT);
            if (low.contains("safari entrance") || low.contains("safari entry")) return true;
        }
        return false;
    }

    private static boolean unknown() { return Critters.mode() == Mode.SPARKLING && Critters.wanted() == null; }

    private static int biome() {
        Biome b = Critters.here();
        return b == null ? -1 : tint(b);
    }

    private static Row text(String label, int color) { return Row.text(label).named(color); }

    private static Row done(String label) { return Row.text(label, Colors.READY).named(Colors.READY).marked(Row.DONE); }

    private static Row number(String label, int left, int color) { return Row.of(label, left < 0 ? "?" : "" + left, left < 0 ? GRAY : GOLD).named(color); }

    private static Row critter(String name, String value, int color) {
        Config c = PaivaPack.config();
        return Row.of(Critters.called(c, name), value, color).named(Rarity.soft(SafariList.named(name).tier()));
    }

    // ---- progresso

    private static String clock() {
        SafariRun run = run();
        if (run == null || !shown()) return run == null && shown() ? t("Critter Safari (pronto)", "Critter Safari (ready)") : null;
        return (run.over() ? t("Último Safari", "Last Safari") : "Critter Safari") + "  " + SkyTime.clock(run.time(System.currentTimeMillis()));
    }

    private static List<Row> progress() {
        if (!shown()) return List.of();
        SafariRun run = run();
        Mode m = Critters.mode();
        SafariStyle st = style();
        List<Row> rows = new ArrayList<>();
        Biome spot = Critters.hotspot();
        if (st.showHotspot && run != null && spot != null) rows.add(Row.of("Hotspot", spot.label, tint(spot)).named(tint(spot)));
        if (st.showProfit && run != null) rows.add(Row.of(t("Lucro", "Profit"), Market.prices() == null ? t("Carregando…", "Loading…") : SkyTime.number(SafariKeeper.coins()), GOLD));
        List<Row> bars = new ArrayList<>();
        String all = switch (m) {
            case UNIQUE -> t("Concluídas", "Completed");
            case FULL -> t("Tudo coletado", "Fully Collected");
            case SPARKLING -> unknown() ? t("Carregando descobertas", "Loading discoveries") : t("Tudo conferido", "Fully Checked");
        };
        List<Biome> shown = java.util.Arrays.stream(Biome.values()).filter(b -> st.progress.getOrDefault(b.name(), 0) != 2).toList();
        if (st.progress.getOrDefault(ALL, 0) != 2) {
            bars.add(bar(run, m, all, List.of(Biome.values()), Colors.WHITE, st.progress.getOrDefault(ALL, 0)));
            if (!shown.isEmpty()) bars.add(SPACE);
        }
        for (Biome b : shown) bars.add(bar(run, m, b.label, List.of(b), tint(b), st.progress.getOrDefault(b.name(), 0)));
        if (!rows.isEmpty() && !bars.isEmpty()) rows.add(SPACE);
        rows.addAll(bars);
        return rows;
    }

    private static Row bar(SafariRun run, Mode m, String label, List<Biome> of, int color, int look) {
        if (unknown()) return Row.of(label, "?", color).named(color);
        Set<String> wanted = m == Mode.SPARKLING ? Critters.wanted() : null;
        int most = 0, have = 0;
        for (Biome b : of) {
            most += SafariRun.wanted(b, m, wanted).size();
            if (run != null) have += run.done(b, m, wanted);
        }
        String value = have + "/" + most;
        Row row = look == 1 || !style().tracks ? Row.of(label, value, color).named(color) : Row.bar(label, value, color, most == 0 ? 1 : (double) have / most);
        return of.size() > 1 && run != null && have >= most ? row.marked(Row.DONE) : row;
    }

    // ---- hotspots

    /** O hotspot de cada um e o bioma que ficou com ele. */
    private static List<Row> hotspots() {
        if (!Critters.playing() || !Forest.safari()) return List.of();
        List<SafariParty.Share> all = SafariParty.shared();
        if (all.size() < 2) return List.of();
        List<Row> rows = new ArrayList<>();
        for (SafariParty.Share s : all) if (s.own() || style().allHotspots) rows.add(share(s.own() ? t("Você", "You") : s.name(), s.real(), s.assigned(), s.wins()));
        if (all.stream().anyMatch(s -> s.assigned() == null)) rows.add(Row.text(t("Esperando o grupo…", "Waiting for party…"), GRAY));
        return rows;
    }

    private static Row share(String name, Biome real, Biome assigned, int wins) { return Row.bits(name, List.of(said("H: ", real), said("A: ", assigned), new Bit("", t("Vitórias ", "Wins ") + wins, GRAY))); }

    private static Bit said(String what, Biome b) { return new Bit("", what + (b == null ? "?" : b.label), b == null ? GRAY : tint(b)); }

    // ---- armadillos

    private static final int ARMADILLOS = 3;

    private static String armadilloTitle() { return run() == null || Critters.here() != Biome.CAVERN ? null : "Armadillos " + Math.min(ARMADILLOS, run().count("Scrappy")) + "/" + ARMADILLOS; }

    private static List<Row> armadillos() {
        SafariRun run = run();
        if (run == null || run.over() || !Forest.safari() || Critters.here() != Biome.CAVERN) return List.of();
        if (Critters.mode() != Mode.FULL && !(Critters.mode() == Mode.UNIQUE && style().armadilloUnique)) return List.of();
        List<SafariExtra.Spot> all = SafariExtra.spots();
        return all.isEmpty() ? List.of(Row.text(t("Nenhum lugar visto", "No spots detected"), GRAY)) : all.stream().map(SafariPanels::food).toList();
    }

    private static Row food(SafariExtra.Spot s) {
        Row row = Row.of(ScrappyFoods.place(s.at().x, s.at().y, s.at().z), s.food() == null ? t("comida desconhecida", "Food unknown") : s.food().label(), s.food() == null ? GRAY : s.food().color);
        return s.taken() ? row.named(GRAY).marked(Row.DONE) : row;
    }

    // ---- as que rendem

    private static String paidTitle() {
        Biome b = Critters.here();
        return b == null ? null : t("Rendem em ", "Profitable ") + b.label + t("", " mobs");
    }

    private static List<Row> paid() {
        SafariRun run = run();
        if (!inside() || run.over() || Critters.mode() == Mode.FULL) return List.of();
        Config c = PaivaPack.config();
        List<String> best = CritterMarks.best(SafariKeeper::worth, SafariKeeper.worth("essence"));
        List<Row> rows = new ArrayList<>();
        for (String name : best) {
            Critter one = SafariList.named(name);
            if (one.biome() != Critters.here() || c.safariStyle.notPaid.contains(name)) continue;
            Integer left = run.profitLeft(one);
            String value;
            if (run.sources(one)) value = left == null || left == 0 ? one.name().equals("Snoozle") ? t("Bater nas paredes", "Check walls") : t("Usar comida de ave", "Use bird food") : t("faltam " + left + "+", left + "+ left");
            else value = left == null ? t("faltam ?", "? left") : left == 0 ? t("Todas capturadas", "All caught") : t(left == 1 ? "falta 1" : "faltam " + left, left + " left");
            rows.add(critter(name, value, left != null && left == 0 && !run.sources(one) ? Colors.READY : Colors.WHITE));
        }
        if (rows.isEmpty()) rows.add(Row.text(best.isEmpty() ? t("Carregando preços…", "Prices loading…") : t("Nenhuma das dez mais caras aqui", "No enabled top-ten mobs here"), GRAY));
        return rows;
    }

    // ---- o concurso

    private static List<Row> contest() {
        if (!SkyBlock.active()) return List.of();
        var now = SafariKeeper.clock.get();
        int left = Miria.left(now), until = left > 0 ? left : Miria.next(now);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(left > 0 ? t("Tempo do concurso", "Contest Time") : t("Começa em", "Contest Starting"), SkyTime.clock(until * 1000L), until > 300 ? Colors.READY : until > 60 ? 0xFEE15C : Colors.DANGER));
        if (left <= 0) return rows;
        Miria.Score score = SafariKeeper.score();
        if (style().bracket) rows.add(score == null ? Row.of(t("Faixa", "Bracket"), "—", GRAY) : Row.of(t("Faixa", "Bracket"), score.tier().charAt(0) + score.tier().substring(1).toLowerCase(Locale.ROOT), Rarity.soft(score.tier())));
        if (style().score) rows.add(Row.of(t("Pontos", "Score"), com.exemplo.paivapack.core.Words.whole(score == null ? 0 : score.points()), GOLD));
        rows.add(ticket(score != null && score.ticket(PaivaPack.config().miriaBest) || SafariKeeper.ticket()));
        return rows;
    }

    private static Row ticket(boolean got) { return Row.text(PaivaPack.config().miriaBest ? "First-Class Ticket" : "Basic Ticket").marked(got ? Row.DONE : Row.LEFT); }

    // ---- o que falta

    private static boolean inside() { return shown() && Critters.here() != null; }

    /** No Unique, o bioma já tem uma de cada, mas o grupo ainda quer conferir as outras de alguma. */
    private static boolean afterClear(Biome b) { return Critters.mode() == Mode.UNIQUE && run().ready(b, Mode.UNIQUE, null) && b.critters().stream().anyMatch(c -> run().extra(c, Critters.wanted())); }

    private static String leftTitle() {
        Biome b = Critters.here();
        if (b == null) return null;
        int n = Critters.left(b).size();
        return b.label + (Critters.mode() == Mode.SPARKLING ? t(" por conferir", " Unchecked") : " Biome") + " · " + (unknown() ? "?" : t(n == 1 ? "falta 1" : "faltam " + n, n + " left"));
    }

    private static List<Row> missing() {
        if (!inside()) return List.of();
        Mode m = Critters.mode();
        Biome b = Critters.here();
        if (unknown()) return List.of(Row.text(t("Carregando descobertas", "Loading discoveries"), GRAY));
        if (afterClear(b)) return List.of(done(t("Todas capturadas", "All captured")));
        List<Critter> left = Critters.left(b);
        if (left.isEmpty()) return List.of(done(switch (m) {
            case UNIQUE -> t("Tudo capturado!", "All caught!");
            case FULL -> t("Tudo capturado e conferido!", "All caught and checked!");
            case SPARKLING -> t("Tudo conferido!", "All checked!");
        }));
        List<Row> rows = new ArrayList<>();
        for (Critter c : left) rows.add(critter(c.name(), counter(c, m), GRAY));
        return rows;
    }

    /** Só para as que existem em número certo: quantas já foram capturadas ou conferidas. */
    private static String counter(Critter c, Mode m) {
        if (c.most() < 2) return "";
        if (m == Mode.FULL) return Math.min(c.most(), run().count(c.name())) + "/" + c.most() + t(" capturadas", " captured");
        Set<String> wanted = Critters.wanted();
        if (wanted == null || !wanted.contains(c.name()) || m == Mode.UNIQUE && !style().checks.contains(c.name())) return "";
        return Math.min(c.most(), run().checks(c.name())) + "/" + c.most() + t(" conferidas", " checked");
    }

    // ---- objetivos

    private static boolean wants(Goal g) { return !style().noGoals.contains(g); }

    private static List<Row> goals() {
        if (!inside() || unknown()) return List.of();
        SafariRun run = run();
        Mode m = Critters.mode();
        Biome b = Critters.here();
        SafariStyle st = style();
        Set<String> wanted = Critters.wanted();
        Set<String> left = Critters.left(b).stream().map(Critter::name).collect(Collectors.toSet());
        boolean any = !left.isEmpty();
        List<Critter> extras = m == Mode.UNIQUE ? b.critters().stream().filter(c -> run.extra(c, wanted)).toList() : List.of();
        boolean after = afterClear(b);
        for (Critter c : extras) left.add(c.name());
        if (left.isEmpty()) return wants(Goal.COMPLETE) ? List.of(done(t("Todos os objetivos completos!", "All objectives complete!"))) : List.of();
        List<Row> rows = new ArrayList<>();
        if (any && !after && (m == Mode.SPARKLING ? st.remindSparkling : st.remindCatch)) rows.add(text(switch (m) {
            case UNIQUE -> t("Capturar todas as únicas", "Capture all uniques");
            case FULL -> t("Capturar todas as criaturas", "Capture all critters");
            case SPARKLING -> t("Conferir as que faltam", "Check needed critters");
        }, 0xDDDDDD));
        if (st.remindSparkling) {
            if (after) for (Critter c : extras) rows.add(Row.of(t("Conferir ", "Check ") + Critters.called(PaivaPack.config(), c.name()), counter(c, Mode.SPARKLING), GRAY).named(Rarity.soft(c.tier())));
            else if (!extras.isEmpty()) rows.add(text(t("Terminar de conferir as brilhantes", "Finish shiny checks"), 0xDDDDDD));
        }
        if (wants(Goal.STARTING) && Critters.unused(b, left)) rows.add(text(t("Usar os itens iniciais", "Use starting items"), 0xDDDDDD));
        switch (b) {
            case FOREST -> forest(run, left, rows);
            case CAVERN -> {
                if (wants(Goal.PODIUMS) && left.contains("Gemzie") && !Critters.chamber()) rows.add(gems(Critters.placed()));
                if (wants(Goal.WALLS) && left.contains("Snoozle")) count(rows, t("Paredes do Snoozle", "Snoozle walls"), run.wallsLeft(), 0xACC9DE);
                if (wants(Goal.MOUNDS) && left.contains("Rockmite")) count(rows, t("Montes", "Mounds"), run.moundsLeft(), 0xD8BEA6);
            }
            case ICY -> { if (wants(Goal.WUMPA) && left.contains("Wumpa")) rows.add(text(t("Capturar a Wumpa", "Capture Wumpa"), 0x80DDFF)); }
            case HAUNTED -> {
                if (wants(Goal.COINS) && left.contains("Gimmiegold")) count(rows, t("Moedas para usar", "Coins left to use"), run.coinsLeft(), 0xFFE078);
                if (wants(Goal.GAZERS) && left.contains("Gazer")) count(rows, t("Gazers que faltam", "Gazers left"), Math.max(0, 4 - (m == Mode.FULL ? run.count("Gazer") : run.checks("Gazer"))), 0xCDB0FF);
            }
        }
        if (rows.isEmpty() && wants(Goal.CONFIRM) && st.remindCatch && st.remindSparkling) rows.add(text(t("Confirmar o bioma completo", "Confirm biome clear"), 0xDDDDDD));
        return rows;
    }

    private static void forest(SafariRun run, Set<String> left, List<Row> rows) {
        if (wants(Goal.NESTS) && left.contains("Honeybug")) count(rows, t("Ninhos de abelha", "Bee nests"), run.nestsLeft(), 0xFFD878);
        if (left.stream().noneMatch(SafariList.BIRDS::contains)) return;
        if (wants(Goal.FOOD)) count(rows, t("Comida de ave para usar", "Bird food left to use"), run.foodLeft(), 0xA8E6AD);
        if (wants(Goal.FOODS)) {
            List<Bit> all = new ArrayList<>();
            for (String f : FOODS) if (run.foodLeft(f) > 0) all.add(new Bit(food(f), "" + run.foodLeft(f), paint(f)));
            if (!all.isEmpty()) rows.add(Row.bits("", all));
        }
        if (wants(Goal.FEEDER) && run.feederCount() > 0) rows.add(Row.bits(t("Comedouro", "Feeder"), List.of(new Bit(food(run.feederFood()), "" + run.feederCount(), 0xD5C0F4))));
        if (wants(Goal.BIRDS)) {
            List<Bit> all = new ArrayList<>();
            for (String bird : SafariList.BIRDS) {
                int n = Critters.loose(bird);
                if (n > 0) all.add(new Bit(switch (bird) { case "Bluebird" -> "blue_dye"; case "Parakeet" -> "lime_dye"; default -> "red_dye"; }, "" + n,
                        Colors.soft(switch (bird) { case "Bluebird" -> 0x5555FF; case "Parakeet" -> 0x55FF55; default -> 0xFFAA00; })));
            }
            if (!all.isEmpty()) rows.add(Row.bits(t("Aves soltas", "Spawned"), all));
        }
    }

    private static String food(String name) { return switch (name) { case "Bag of Seeds" -> "wheat_seeds"; case "Wriggleworm" -> "string"; default -> "glow_berries"; }; }

    private static int paint(String food) { return switch (food) { case "Bag of Seeds" -> 0xFFE294; case "Wriggleworm" -> 0xF2C7A5; default -> 0x75DCEB; }; }

    private static Row gems(Set<String> placed) {
        List<Bit> all = new ArrayList<>();
        for (var e : List.of(java.util.Map.entry("Orange Gem", 0xFF7733), java.util.Map.entry("Lime Gem", 0x99FF33), java.util.Map.entry("Purple Gem", 0xBB66FF)))
            all.add(new Bit("", "", placed.contains(e.getKey()) ? e.getValue() : 0x6A6674));
        return Row.bits(t("Gemas no pódio", "Podium gems"), all).named(0xDAC3FF);
    }

    /** Uma conta que chegou a zero some. */
    private static void count(List<Row> rows, String label, int left, int color) { if (left != 0) rows.add(number(label, left, color)); }

    // ---- capturas

    private static String capturesTitle() {
        Biome b = Critters.here();
        return b == null ? null : t("Capturas: ", "") + b.label + t("", " captures");
    }

    private static List<Row> captures() {
        if (!inside()) return List.of();
        SafariRun run = run();
        Mode m = Critters.mode();
        Biome b = Critters.here();
        List<Row> rows = new ArrayList<>();
        int total = 0;
        for (Critter c : b.critters()) {
            int n = run.count(c.name());
            total += n;
            int mark = sign(run, c, m, n);
            boolean sure = run.looked(b) || c.most() > 0 && n > 0;
            int color = m != Mode.FULL || !sure ? Colors.WHITE : mark == Row.DONE ? Colors.READY : Colors.DANGER;
            rows.add(critter(c.name(), run.inferred(c.name()) ? "?1" : "" + n, color).marked(mark));
        }
        rows.add(SPACE);
        rows.add(Row.of(t("Total de capturas", "Total captures"), "" + total, GRAY));
        if (b == Biome.CAVERN && style().moundStats) {
            rows.add(SPACE);
            rows.add(Row.of(t("Montes de Rockmite", "Rockmite Mounds"), "" + run.moundsBroken(), m != Mode.FULL ? Colors.WHITE : run.moundsLeft() == 0 ? Colors.READY : Colors.DANGER).named(GOLD));
            rows.add(Row.of(t("Montes com Rockmite", "Mounds with Rockmite"), "" + run.rockmites()).named(GOLD));
        }
        return rows;
    }

    private static int sign(SafariRun run, Critter c, Mode m, int n) {
        return switch (m) {
            case UNIQUE -> n > 0 ? Row.DONE : Row.LEFT;
            case FULL -> run.done(c, m) ? Row.DONE : run.left(c) > 0 ? Row.LEFT : Row.UNSURE;
            case SPARKLING -> !unknown() && (!Critters.wanted().contains(c.name()) || run.done(c, m)) ? Row.DONE : Row.UNSURE;
        };
    }

    // ---- tempos

    private static List<Row> splits() {
        Mode m = Critters.mode();
        SafariRun run = run();
        if (run == null || run.over() || m == Mode.SPARKLING || !Forest.safari()) return List.of();
        SafariStyle st = style();
        List<Row> rows = new ArrayList<>();
        for (Biome b : Biome.values()) {
            Long time = run.split(b, m);
            rows.add((time == null ? Row.of(b.label, "—", GRAY) : Row.of(b.label, st.clock(time))).named(tint(b)));
        }
        if (!st.session) return rows;
        var today = SafariKeeper.today();
        int runs = today == null ? 0 : today.runs(), found = today == null ? 0 : today.mine();
        rows.add(SPACE);
        rows.add(Row.of(t("Média da sessão", "Session avg"), runs == 0 ? "—" : st.clock(today.average())).named(AQUA));
        rows.add(Row.of(t("Partidas", "Runs"), "" + runs).named(AQUA));
        rows.add(Row.of("Sparklings", found + (found == 0 ? "" : " (" + String.format(Locale.ROOT, "%.1f", (double) runs / found) + " r/s)"), GOLD).named(GOLD));
        return rows;
    }
}
