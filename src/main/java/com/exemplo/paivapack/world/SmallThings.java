package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.Safari;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Funções pequenas de mods menores: Scatha, Critter Safari, tempos soltos, a dica do Trapper e as moedas da sessão. */
final class SmallThings {
    private static final long WORM_REST = 30_000;
    private static final long CHEESE = 60_000;
    private static final long SOON = 60_000;
    private static final long HINT_LIFE = 120_000;
    private static final int SCATHA = 0xFFC08A;
    private static final Safari safari = new Safari();
    private static final Set<Integer> worms = new HashSet<>();
    private static long wormAt;
    private static boolean wormTold = true;
    private static SmallText.Hint hint;
    private static Vec3 hintAt;
    private static long hintUntil;
    private static double firstPurse = -1;
    private static double purse;
    private static long since;

    private SmallThings() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("scatha", "Scatha", "Scatha", Stack.Side.RIGHT, () -> c.scatha, SmallThings::wormRows, () -> List.of(
                Row.of("Scathas", "37"), Row.of(t("Minhocas", "Worms"), "164"), Row.of(t("Seguidas sem Scatha", "Worms in a row"), "5"))));
        Hud.add(new Panel("safari", "Critter Safari", "Critter Safari", Stack.Side.RIGHT, () -> c.safari, SmallThings::safariRows, () -> List.of(
                Row.bar("Forest", "7/9", Colors.WHITE, 0.78), Row.bar("Icy", "9/9", Colors.READY, 1), Row.of("Shards", "46"))));
        Hud.add(new Panel("cronometros", "Tempos", "Timers", Stack.Side.RIGHT, () -> c.smallTimers, SmallThings::timerRows, () -> List.of(
                Row.of("Ubik's Cube", "1h 12m"), Row.of("Cheese", "0:41"))));
        Hud.add(new Panel("sessao", "Sessão", "Session", Stack.Side.RIGHT, () -> c.sessionPanel, SmallThings::sessionRows, () -> List.of(
                Row.big(t("por hora", "per hour"), "+3.4M", Colors.READY), Row.of(t("Bolsa", "Purse"), "+5.1M"), Row.of(t("Tempo", "Time"), "1h 30m"))));
        SkyBlock.onLeave(() -> {
            worms.clear();
            hint = null;
            safari.leave();
        });
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            if (!wormTold && now - wormAt >= WORM_REST) {
                wormTold = true;
                if (c.scatha) Alerts.show(t("Já pode vir outra minhoca", "Another worm can spawn"), Colors.READY);
            }
            double coins = SmallText.purse(SkyBlock.board());
            if (coins < 0) return;
            if (firstPurse < 0) {
                firstPurse = coins;
                since = now;
            }
            purse = coins;
        });
        Entities.watch(() -> c.scatha && Mining.inHollows(), () -> { }, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName() || worms.contains(e.getId())) return;
            String name = Texts.plain(e.getCustomName());
            boolean rare = name.contains("] Scatha ");
            if (!rare && !name.contains("] Worm ")) return;
            worms.add(e.getId());
            worm(rare);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) heard(c, Texts.plain(message).strip());
        });
        WorldDrawing.add(camera -> {
            if (!c.trapper || hint == null) return;
            if (System.currentTimeMillis() > hintUntil) {
                hint = null;
                return;
            }
            Vec3 center = hintAt.add(0, hint.height(), 0);
            var ring = Gizmos.circle(center, (float) hint.away(), GizmoStyle.stroke(Colors.argb(0.9, Colors.READY), 3));
            if (Edition.FULL) ring.setAlwaysOnTop();
            Vec3 ahead = new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).multiply(1, 0, 1).normalize();
            Labels.add(center.add(ahead.scale(hint.away())), t("na altura ", "at height ") + Math.round(center.y), Colors.READY, false);
        });
    }

    private static void worm(boolean rare) {
        var book = Notes.book();
        wormAt = System.currentTimeMillis();
        wormTold = false;
        book.add(rare ? "worm.scathas" : "worm.worms", 1);
        long row = book.get("worm.row"); // positivo: scathas seguidas; negativo: minhocas seguidas
        book.set("worm.row", rare ? Math.max(row, 0) + 1 : Math.min(row, 0) - 1);
        Alerts.show(rare ? "Scatha" : t("Minhoca", "Worm"), rare ? SCATHA : Colors.WHITE);
    }

    private static void heard(Config c, String text) {
        long now = System.currentTimeMillis();
        long ubik = SmallText.ubik(text);
        if (ubik > 0) Notes.book().set("timer.Ubik's Cube", now + ubik);
        if (SmallText.cheese(text)) Notes.book().set("timer.Cheese", now + CHEESE);
        if (text.startsWith("PET DROP! Scatha")) Notes.book().add("worm.pets", 1);
        SmallText.Hint found = SmallText.hint(text);
        if (found != null) {
            hint = found;
            hintAt = Minecraft.getInstance().player.position();
            hintUntil = now + HINT_LIFE;
        } else if (text.startsWith("Return to the Trapper soon") || text.startsWith("You ran out of time and the animal")) hint = null;
        String critter = safari.chat(text);
        if (critter != null && c.safari) Alerts.show(critter, Rarity.soft("LEGENDARY"));
    }

    private static List<Row> wormRows() {
        var book = Notes.book();
        long worm = book.get("worm.worms");
        long scatha = book.get("worm.scathas");
        if (!Mining.inHollows() || worm + scatha == 0) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.of("Scathas", "" + scatha), Row.of(t("Minhocas", "Worms"), "" + worm)));
        long row = book.get("worm.row");
        if (row < -1) rows.add(Row.of(t("Seguidas sem Scatha", "Worms in a row"), "" + -row));
        if (row > 1) rows.add(Row.of(t("Scathas seguidas", "Scathas in a row"), "" + row, SCATHA));
        if (book.get("worm.pets") > 0) rows.add(Row.of("Pets", "" + book.get("worm.pets")));
        long rest = wormAt + WORM_REST - System.currentTimeMillis();
        if (rest > 0) rows.add(Row.of(t("Próxima em", "Next in"), SkyTime.clock(rest)));
        return rows;
    }

    private static List<Row> safariRows() {
        if (!safari.started()) return List.of();
        List<Row> rows = new ArrayList<>();
        Safari.BIOMES.forEach((biome, all) -> {
            int done = safari.done(biome);
            boolean full = done == all.size();
            rows.add(Row.bar(biome + (biome.equals(safari.hotspot()) ? "  hotspot" : ""), done + "/" + all.size(), full ? Colors.READY : Colors.WHITE, (double) done / all.size()));
            List<String> left = safari.missing(biome);
            if (!full && left.size() <= 3) rows.add(Row.text(String.join(", ", left)));
        });
        rows.add(Row.of("Shards", "" + safari.shards()));
        if (safari.thrown() > 0) rows.add(Row.of(t("Escaparam", "Escaped"), safari.escaped() + "/" + safari.thrown()));
        return rows;
    }

    private static List<Row> timerRows() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, Long> e : Notes.book().under("timer.").entrySet()) {
            long left = e.getValue() - now;
            if (left > 0) rows.add(Row.of(e.getKey(), SkyTime.clock(left), left < SOON ? Colors.READY : Colors.WHITE));
            else {
                Notes.book().remove("timer." + e.getKey());
                if (!e.getKey().equals("Cheese")) Alerts.show(e.getKey() + t(" pronto", " ready"), Colors.READY);
            }
        }
        return rows;
    }

    private static List<Row> sessionRows() {
        if (firstPurse < 0) return List.of();
        long time = System.currentTimeMillis() - since;
        double gain = purse - firstPurse;
        List<Row> rows = new ArrayList<>();
        if (time > 60_000) rows.add(Row.big(t("por hora", "per hour"), signed(gain * 3_600_000 / time), gain < 0 ? Colors.DANGER : Colors.READY));
        rows.add(Row.of(t("Bolsa", "Purse"), signed(gain)));
        rows.add(Row.of(t("Tempo", "Time"), SkyTime.clock(time)));
        return rows;
    }

    private static String signed(double n) { return (n < 0 ? "-" : "+") + SkyTime.number(Math.abs(n)); }
}
