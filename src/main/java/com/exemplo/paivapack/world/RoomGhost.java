package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Figure;
import com.exemplo.paivapack.core.Ghost;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** A melhor passagem do jogador por esta sala, andando na frente dele. Só mostra o que ele mesmo já fez. */
public final class RoomGhost {
    /** O número da sala anterior ainda pode chegar logo depois da porta. */
    private static final int SETTLED = 20;
    /** Sair pela porta e voltar não acaba a passagem. */
    private static final int AWAY = 100;
    private static final int TRAIL = 24;
    /** De longe basta metade dos pontos. */
    private static final double FAR = 20;
    private static final double STRIDE = 0.55;
    /** Tão perto assim, ele taparia a vista. */
    private static final double CLOSE = 2.5;
    private static final Set<Room> tried = Collections.newSetFromMap(new IdentityHashMap<>());
    private static Path folder;
    private static Room room;
    private static Ghost.Tape tape;
    private static Ghost best;
    private static int away;
    /** O jogo já mostrou esta sala sem nenhum secret pego. */
    private static boolean started;
    /** Quanto o jogador estava atrás no último secret; nulo antes do primeiro. */
    private static Integer behind;
    private static double turn;

    private RoomGhost() { }

    public static void register(Path savedIn) {
        folder = savedIn;
        Config c = PaivaPack.config();
        DungeonRooms.need(() -> c.roomGhost);
        SkyBlock.onLeave(() -> {
            drop();
            tried.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (c.roomGhost && mc.player != null && SkyBlock.inDungeon()) tick(mc); });
        WorldDrawing.add(camera -> { if (best != null && tape != null && away == 0 && !RouteRecorder.recording()) draw(camera); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"fantasma", "ghost"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.roomGhost).executes(s -> tell())
                        .then(ClientCommands.literal("apagar").executes(s -> forget())).then(ClientCommands.literal("delete").executes(s -> forget())));
            }
        });
    }

    private static Path file(String name) { return folder.resolve(name.replaceAll("[^A-Za-z0-9-]", "_") + ".passagem"); }

    /** A melhor passagem guardada desta sala, ou nulo. */
    public static Ghost of(String name) { return PaivaPack.config().roomGhost ? Ghost.load(file(name)) : null; }

    private static void drop() {
        room = null;
        tape = null;
        best = null;
        behind = null;
        started = false;
        away = 0;
    }

    private static void tick(Minecraft mc) {
        Room now = Dungeon.run.inBoss() ? null : DungeonRooms.here();
        if (tape != null) {
            away = now == room ? 0 : away + 1;
            if (away > AWAY) drop();
        }
        if (tape == null && now != null && now.data.secrets() > 0 && tried.add(now)) {
            room = now;
            tape = new Ghost.Tape(now.data.secrets());
            best = Ghost.load(file(now.name()));
            if (best != null && best.secrets() != now.data.secrets()) best = null;
        }
        if (tape == null) return;
        // As posições de dentro da sala são contadas do meio dos blocos, para girar junto com ela
        double[] p = inside(room, mc.player.position());
        if (!tape.step(p[0], p[1], p[2])) drop();
    }

    private static double[] inside(Room room, Vec3 at) {
        double dx = at.x - 0.5 - room.x;
        double dz = at.z - 0.5 - room.z;
        double[] p = room.rotation.toRoom(dx, dz);
        return new double[] {p[0], at.y, p[1]};
    }

    private static Vec3 world(double[] p) {
        double[] at = room.rotation.toWorld((double) room.x, room.z, p[0], p[2]);
        return new Vec3(at[0] + 0.5, p[1], at[1] + 0.5);
    }

    /** O jogo mostrou os secrets da sala, como "2/6". */
    static void counted(String secrets) {
        if (tape == null || DungeonRooms.here() != room) return;
        String[] n = secrets.split("/");
        int found = Digits.whole(n[0]);
        if (Digits.whole(n[1]) != room.data.secrets()) return;
        if (found > 0 && !started) {
            if (tape.ticks() > SETTLED) drop(); // alguém começou antes: não é uma passagem inteira
            return;
        }
        started = true;
        if (!tape.found(found)) return;
        if (best != null) behind = best.behind(found, tape.ticks());
        Ghost done = tape.finish();
        if (done != null) finish(done);
    }

    private static void finish(Ghost done) {
        String time = seconds(done.ticks());
        if (best == null) Alerts.quiet(t("Sala em ", "Room in ") + time);
        else Alerts.show(t("Sala em ", "Room in ") + time + ", " + gap(done.ticks() - best.ticks()), done.beats(best) ? Colors.READY : Colors.WHITE);
        if (done.beats(best)) {
            Path path = file(room.name());
            try {
                done.save(path);
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a passagem", e);
            }
        }
        drop();
    }

    public static String seconds(int ticks) { return String.format(Locale.ROOT, "%.1fs", ticks / 20.0); }

    private static String gap(int ticks) { return ticks == 0 ? t("igual ao fantasma", "same as the ghost") : seconds(Math.abs(ticks)) + (ticks < 0 ? t(" na frente", " ahead") : t(" atrás", " behind")); }

    /** A linha do painel da dungeon, ou nulo. */
    static Row row() { return behind == null || best == null ? null : Row.of(t("Fantasma", "Ghost"), gap(behind), behind <= 0 ? Colors.READY : Colors.DANGER); }

    private static void draw(Vec3 camera) {
        double tick = tape.ticks() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double[] now = best.at(tick);
        if (now == null) return;
        Vec3 feet = world(now).add(0, 0.05, 0);
        float alpha = (float) Math.clamp((feet.distanceTo(camera) - 1) / CLOSE, 0, 1);
        if (alpha <= 0) return;
        double[] then = best.at(Math.max(0, tick - 2));
        figure(feet, then == null ? null : world(then).add(0, 0.05, 0), tick, camera, alpha);
        Vec3 from = feet;
        for (int i = 4; i <= TRAIL; i += 4) {
            double[] p = best.at(tick - i);
            if (p == null) return;
            Vec3 to = world(p).add(0, 0.05, 0);
            if (to.distanceTo(from) > 6) return; // veio de um teletransporte
            Draw.sight(Kind.GHOST, from, to, Colors.MOON, alpha * (1 - (float) i / (TRAIL + 4)));
            from = to;
        }
    }

    /** Uma pessoa de pontos, virada para onde ele ia. @param before onde ele estava dois tiques atrás, ou nulo */
    static void figure(Vec3 feet, Vec3 before, double tick, Vec3 camera, float alpha) {
        Vec3 step = before == null ? Vec3.ZERO : feet.subtract(before);
        double fast = Math.min(1, step.horizontalDistance() / 0.5);
        if (step.horizontalDistance() > 0.05 && step.length() < 6) turn = Math.atan2(step.x, step.z);
        double swing = Math.sin(tick * STRIDE) * 0.7 * fast;
        double away = feet.distanceTo(camera);
        float size = (float) Math.clamp(34 / away, 2.5, 6);
        for (int i = 0; i < Figure.size(); i += away > FAR ? 2 : 1) {
            double[] p = Figure.dot(i, turn, swing);
            Draw.dot(Kind.GHOST, feet.add(p[0], p[1], p[2]), Colors.WHITE, 0.9F * alpha, size);
        }
    }

    // ---- /fantasma

    private static int tell() {
        Room now = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
        if (now == null) {
            Offer.say(t("Entre em uma sala da dungeon para ver a sua melhor passagem.", "Enter a dungeon room to see your best pass."), Colors.WHITE);
            return 1;
        }
        Ghost g = Ghost.load(file(now.name()));
        String title = RoomBook.name(now.name());
        if (g == null) Offer.say(title + t(": pegue todos os secrets de uma vez e o seu fantasma aparece na próxima.", ": get every secret in one go and your ghost shows up next time."), Colors.WHITE);
        else Offer.line(title + ": " + seconds(g.ticks()) + t(" na sua melhor passagem. ", " on your best pass. "), t("[Apagar]", "[Delete]"), "fantasma apagar");
        return 1;
    }

    private static int forget() {
        Room now = SkyBlock.inDungeon() ? DungeonRooms.here() : null;
        boolean gone = false;
        try {
            gone = now != null && Files.deleteIfExists(file(now.name()));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui apagar a passagem", e);
        }
        if (gone) best = null;
        Offer.say(gone ? t("Fantasma apagado.", "Ghost deleted.") : t("Esta sala não tem fantasma.", "This room has no ghost."), Colors.WHITE);
        return 1;
    }
}
