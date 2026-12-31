package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonRun;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.ScorePlan;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** A corrida de dungeon: pontuação estimada e tempo de cada parte. */
public final class Dungeon {
    private static final String COMMAND = "paivapontos";
    private static final long SOON = 120_000;
    static final DungeonRun run = new DungeonRun();
    private static int told;
    private static boolean mimicTold;

    private Dungeon() { }

    public static DungeonRun run() { return run; }

    static boolean boss(char floor) { return SkyBlock.inDungeon() && run.inBoss() && run.floor().endsWith("" + floor); }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("pontos", "Pontuação", "Score", Stack.Side.LEFT, () -> c.dungeonScore, Dungeon::scoreRows, () -> List.of(
                Row.big("S+", "301", Colors.READY), Row.of(t("Criptas", "Crypts"), "4/5"))));
        Hud.add(new Panel("tempos", "Tempos", "Splits", Stack.Side.LEFT, () -> c.dungeonTimes, Dungeon::timeRows, () -> List.of(
                Row.of(t("Abrir o sangue", "Blood open"), "1:12", Colors.READY), Row.bar("Watcher", "0:41", Colors.WHITE, 0.6))));
        SkyBlock.onLeave(() -> {
            run.leave();
            told = 0;
            mimicTold = false;
        });
        SkyBlock.onRead(() -> {
            if (!SkyBlock.inDungeon()) return;
            run.ezpz(Mayor.has("EZPZ"));
            String deaths = SkyBlock.tab().value("Team Deaths");
            run.read(SkyBlock.tab(), SkyBlock.board(), deaths != null && deaths.matches("\\d+") ? Digits.whole(deaths) : 0, System.currentTimeMillis());
            if (c.dungeonScore || c.scoreTell) tell(c);
            if (run.mimic() && !mimicTold) {
                mimicTold = true;
                if (c.mimicTell) KeyCommands.send(Brand.party(t("Mimic morto", "Mimic dead")));
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.inDungeon()) return;
            if (c.dungeonAlerts) {
                String note = DungeonText.note(Texts.plain(message));
                if (note != null) Alerts.quiet(note);
            }
            if (run.message(Texts.plain(message), System.currentTimeMillis(), c.dungeonBests)) c.save();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(ClientCommands.literal(COMMAND).executes(x -> {
            if (run.score() >= 270) KeyCommands.send(Brand.party((run.score() >= 300 ? 300 : 270) + " score"));
            return 1;
        })));
    }

    private static void tell(Config c) {
        int goal = run.score() >= 300 ? 300 : run.score() >= 270 ? 270 : 0;
        if (goal <= told) return;
        told = goal;
        if (c.dungeonScore) Alerts.show(goal + t(" pontos: ", " score: ") + DungeonRun.grade(goal), goal == 300 ? Colors.READY : Colors.MOON);
        if (c.scoreTell) {
            KeyCommands.send(Brand.party(goal + " score"));
            return;
        }
        Offer.line(goal + t(" pontos. ", " score. "), t("[Avisar o grupo]", "[Tell the party]"), COMMAND);
    }

    private static List<Row> scoreRows() {
        if (!SkyBlock.inDungeon() || run.score() == 0) return List.of();
        List<Row> rows = new ArrayList<>();
        String grade = DungeonRun.grade(run.score());
        rows.add(Row.big(grade, "" + run.score(), run.score() >= 300 ? Colors.READY : run.score() >= 270 ? Colors.MOON : Colors.WHITE));
        String crypts = SkyBlock.tab().value("Crypts");
        if (crypts != null) rows.add(Row.of(t("Criptas", "Crypts"), crypts + "/5", crypts.matches("[0-4]") ? Colors.WHITE : Colors.READY));
        if (DungeonMap.keysToBlood() >= 0) rows.add(Row.of(t("Chaves até o sangue", "Keys to blood"), "" + DungeonMap.keysToBlood()));
        if (run.mimicFloor()) {
            rows.add(run.mimic() ? Row.of("Mimic", t("morto", "dead"), Colors.READY) : Row.of("Mimic", t("falta", "alive")));
        }
        ScorePlan plan = PaivaPack.config().scorePlan ? run.plan() : null;
        if (plan != null && !plan.done()) {
            rows.add(plan.possible() ? Row.of(t("Para o ", "For ") + DungeonRun.grade(plan.goal()), plan.text(), Colors.MOON) : Row.of(t("Para o S", "For S"), t("não dá mais", "out of reach"), Colors.DANGER));
            String where = PaivaPack.config().secretHunt && !BloodRush.clearing() && plan.possible() && plan.secrets() > 0 ? DungeonMap.hunt(plan.secrets()) : "";
            if (!where.isEmpty()) rows.add(Row.of(t("Onde buscar", "Where to look"), where));
            long spare = run.spare(System.currentTimeMillis());
            if (spare > 0 && spare < SOON) rows.add(Row.of(t("Tempo sem perder ponto", "Time before losing points"), SkyTime.clock(spare)));
        }
        return rows;
    }

    private static List<Row> timeRows() {
        if (!SkyBlock.inDungeon() || !run.started()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        for (DungeonRun.Split s : run.splits(now, PaivaPack.config().dungeonBests)) {
            if (s.took() < 0) continue;
            String time = SkyTime.clock(s.took());
            if (s.now() && s.best() > 0) rows.add(Row.bar(s.name(), time, s.took() > s.best() ? Colors.DANGER : Colors.WHITE, (double) s.took() / s.best()));
            else rows.add(Row.of(s.name(), time, !s.now() && s.took() <= s.best() ? Colors.READY : Colors.WHITE));
        }
        rows.add(Row.of("Total", SkyTime.clock(run.time(now))));
        RunLog.Pace pace = PaivaPack.config().runPace ? RunCoach.pace(now) : null;
        if (pace != null) {
            rows.add(Row.of(t("Contra o recorde", "Against your best"), (pace.late() > 0 ? "+" : "-") + SkyTime.clock(Math.abs(pace.late())), pace.late() > 0 ? Colors.DANGER : Colors.READY));
            rows.add(Row.of(t("Deve acabar em", "On pace for"), SkyTime.clock(pace.finish())));
        }
        return rows;
    }
}
