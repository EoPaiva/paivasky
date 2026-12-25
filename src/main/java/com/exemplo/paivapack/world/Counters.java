package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Bestiary;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Contas da sessão: bestiário, dungeons feitas e a cartela de bingo. */
public final class Counters {
    private static final Bestiary bestiary = new Bestiary();
    private static int runs;
    private static int best;
    private static long time;
    private static int timed;
    private static double profit;

    private Counters() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("bestiario", "Bestiário", "Bestiary", Stack.Side.RIGHT, () -> c.bestiaryPanel, Counters::bestiaryRows, () -> List.of(
                Row.bar("Ghost 21", "10.4k", Colors.WHITE, 0.74), Row.of(t("Nesta sessão", "This session"), "+312"))));
        Hud.add(new Panel("dungeons", "Dungeons feitas", "Dungeon runs", Stack.Side.RIGHT, () -> c.dungeonRuns, Counters::runRows, () -> List.of(
                Row.of(t("Feitas", "Done"), "7"), Row.of(t("Tempo médio", "Average time"), "5:42"), Row.of(t("Lucro", "Profit"), "12.4M"))));
        Hud.add(new Panel("bausdarun", "Baús desta corrida", "This run's chests", Stack.Side.RIGHT, () -> c.runChests, ChestValue::run, () -> List.of(
                Row.of("Bedrock", "3.2M", Colors.READY), Row.of("Obsidian", "410k"), Row.of("Emerald", "-120k", Colors.DANGER))));
        Hud.add(new Panel("bingo", "Bingo", "Bingo", Stack.Side.RIGHT, () -> c.bingo, MenuNotes::bingoRows, () -> List.of(
                Row.text("Reach Combat 12"), Row.text("Collect 5,000 Wheat"))));
        SkyBlock.onRead(() -> { if (c.bestiaryPanel) bestiary.read(SkyBlock.tab().section("Bestiary")); });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.inDungeon()) return;
            int score = DungeonText.score(Texts.plain(message));
            if (score >= 0) {
                runs++;
                best = Math.max(best, score);
            }
            long took = DungeonText.took(Texts.plain(message));
            if (took > 0) {
                time += took;
                timed++;
            }
        });
    }

    /** O jogador abriu um baú de fim de dungeon. */
    public static void chest(double coins) { profit += coins; }

    private static List<Row> bestiaryRows() {
        List<Row> rows = new ArrayList<>();
        for (Bestiary.Family f : bestiary.families()) {
            rows.add(f.goal() == 0 ? Row.of(f.name(), t("completo", "maxed"), Colors.READY)
                    : Row.bar(f.name(), SkyTime.number(f.goal() - f.kills()) + t(" faltam", " left"), Colors.WHITE, (double) f.kills() / f.goal()));
            long gained = bestiary.gained(f.name());
            if (gained > 0) rows.add(Row.of(t("Nesta sessão", "This session"), "+" + SkyTime.number(gained)));
        }
        return rows;
    }

    private static List<Row> runRows() {
        if (runs == 0 && profit == 0) return List.of();
        List<Row> rows = new ArrayList<>();
        if (runs > 0) {
            rows.add(Row.of(t("Feitas", "Done"), "" + runs));
            rows.add(Row.of(t("Melhor pontuação", "Best score"), "" + best));
        }
        if (timed > 0) rows.add(Row.of(t("Tempo médio", "Average time"), SkyTime.clock(time / timed)));
        if (profit != 0) rows.add(Row.of(t("Lucro", "Profit"), (profit < 0 ? "-" : "") + SkyTime.number(Math.abs(profit)), profit < 0 ? Colors.DANGER : Colors.READY));
        return rows;
    }
}
