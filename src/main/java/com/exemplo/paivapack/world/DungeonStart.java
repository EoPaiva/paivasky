package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonMeter;
import com.exemplo.paivapack.core.DungeonMeter.Goal;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Lineup;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** As classes do grupo antes de a corrida começar, e o medidor de sorte depois que ela termina. */
public final class DungeonStart {
    private static final String NEED = "cata.meta.";
    private static final String NOW = "cata.agora.";
    /** As pessoas trocam de classe ao entrar: o aviso só sai quando a escolha fica parada por este tempo. */
    private static final long STEADY = 4000;
    private static Map<String, String> team = Map.of();
    private static long since;
    private static String told = "";
    private static final Set<String> ready = new HashSet<>();

    private DungeonStart() { }

    static void register(Config c) {
        Hud.add(new Panel("classes", "Classes do grupo", "Party classes", Stack.Side.RIGHT, () -> c.classCheck, DungeonStart::rows, () -> List.of(
                Row.of("Tank", "Ana", Colors.READY), Row.of("Healer", t("falta", "missing"), Colors.DANGER), Row.of("Mage", "Bia, Caio", Colors.DANGER))));
        SkyBlock.onLeave(() -> {
            team = Map.of();
            told = "";
            ready.clear();
        });
        SkyBlock.onRead(() -> { if (c.classCheck) read(System.currentTimeMillis()); });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.inDungeon()) return;
            String text = Texts.plain(message);
            String who = Lineup.ready(text);
            if (who != null) ready.add(who);
            int score = DungeonText.score(text);
            if (score >= 0) com.exemplo.paivapack.inventory.Croesus.ended(Dungeon.run.floor());
            if (score >= 0 && c.dungeonMeter) finished(Dungeon.run.floor(), score);
        });
    }

    private static boolean waiting() { return SkyBlock.inDungeon() && !Dungeon.run.started(); }

    private static void read(long now) {
        if (!waiting()) return;
        Map<String, String> next = Party.classes(SkyBlock.tab().lines());
        if (!next.equals(team)) {
            team = next;
            since = now;
        }
        String problem = Lineup.problem(team);
        if (problem == null) told = "";
        if (problem == null || problem.equals(told) || now - since < STEADY) return;
        told = problem;
        Alerts.show(problem, Colors.DANGER);
    }

    private static List<Row> rows() {
        if (!waiting() || team.size() < 2) return List.of();
        List<Row> rows = new ArrayList<>();
        Lineup.of(team).forEach((role, who) -> rows.add(who.isEmpty() ? Row.of(role, t("falta", "missing"), Colors.DANGER)
                : Row.of(role, String.join(", ", who), who.size() > 1 ? Colors.DANGER : ready.contains(who.getFirst()) ? Colors.READY : Colors.WHITE)));
        return rows;
    }

    /** O menu do medidor mostra o item escolhido e a pontuação certa. */
    public static void goal(Goal goal) {
        String key = NEED + goal.floor() + "." + goal.item();
        if (Notes.book().get(NOW + goal.floor()) != goal.now()) Notes.book().set(NOW + goal.floor(), goal.now());
        if (Notes.book().get(key) == goal.need()) return;
        for (String old : List.copyOf(Notes.book().under(NEED + goal.floor() + ".").keySet())) Notes.book().remove(NEED + goal.floor() + "." + old);
        Notes.book().set(key, goal.need());
    }

    private static void finished(String floor, int score) {
        long each = DungeonMeter.earned(score);
        for (Map.Entry<String, Long> e : Notes.book().under(NEED + floor + ".").entrySet()) {
            Notes.book().add(NOW + floor, each);
            long now = Notes.book().get(NOW + floor);
            long left = DungeonMeter.left(now, e.getValue(), each);
            String part = Math.min(100, now * 100 / e.getValue()) + "%";
            Offer.say(e.getKey() + ": " + part + (left == 0 ? t(", garantido no próximo baú.", ", guaranteed in the next chest.") : left < 0 ? t(". Esta corrida não somou.", ". This run added nothing.")
                    : t(". Garantido em mais ", ". Guaranteed in ") + left + (left == 1 ? t(" corrida.", " more run.") : t(" corridas.", " more runs."))), left == 0 ? Colors.READY : Colors.DIM);
            return;
        }
    }
}
