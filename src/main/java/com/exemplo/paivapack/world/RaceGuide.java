package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ghost;
import com.exemplo.paivapack.core.Hoops;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Races;
import com.exemplo.paivapack.core.Races.Way;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** O caminho das corridas a pé: o melhor que o jogador já fez ou, antes disso, uma rota pronta. Só mostra; quem corre é ele. */
public final class RaceGuide {
    private static final String TIME = "corrida.tempo.";
    private static final String KIND = "corrida.tipo.";
    private static final double AHEAD = 45;
    private static final double THERE = 12;
    private static final double CLOSE = 2.5;
    private static final int TICK = 50;
    private static Path folder;
    /** Nulo fora de uma corrida. */
    private static String race;
    private static Races.Track track;
    private static int ticks;
    private static Way way;
    private static int at;
    private static Ghost ghost;
    private static long record;
    private static List<double[]> marks = List.of();
    private static int mark;
    private static final Hoops hoops = new Hoops();
    /** Quantas argolas depois da próxima entram no caminho. */
    private static final int HOOPS = 3;
    /** O contador vem a cada segundo; sem ele por este tempo, a corrida da galinha acabou. */
    private static final int SILENT = 60;
    private static int flying;

    private RaceGuide() { }

    public static void register(Path savedIn) {
        folder = savedIn;
        Config c = PaivaPack.config();
        SkyBlock.onLeave(RaceGuide::drop);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!c.raceGuide || !SkyBlock.active()) return;
            if (overlay) {
                Vec3 me = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.position();
                if (me != null && hoops.hear(Texts.plain(message), me.x, me.y, me.z, c.hoops)) flying = SILENT;
                return;
            }
            Races.Word word = Races.hear(Texts.plain(message));
            if (word == null) return;
            switch (word.event()) {
                case STARTED -> start(word.race());
                case FINISHED -> finish(word);
                default -> drop();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (race != null && mc.player != null) tick(mc.player.position());
            if (flying > 0 && --flying == 0) c.save();
        });
        WorldDrawing.add(camera -> {
            if (race != null && c.raceGuide) draw(camera, c.raceGhost);
            if (flying > 0 && c.raceGuide) hoops(c);
        });
        Hud.add(new Panel("corrida", "Corrida a pé", "Foot race", Stack.Side.LEFT, () -> c.raceGuide, RaceGuide::rows, () -> List.of(
                Row.big(t("tempo", "time"), "0:31.5", Colors.WHITE), Row.of(t("Contra o seu melhor", "Against your best"), t("0.8s na frente", "0.8s ahead"), Colors.READY), Row.of(t("Seu melhor", "Your best"), "0:32.3"))));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"corridas", "races"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.raceGuide).executes(s -> tell())
                        .then(ClientCommands.literal("apagar").executes(s -> forget())).then(ClientCommands.literal("delete").executes(s -> forget())));
            }
        });
    }

    private static Path file(String race, int kind) { return folder.resolve(Races.file(race, kind) + ".passagem"); }

    private static void start(String name) {
        drop();
        race = name;
        track = new Races.Track();
        int kind = (int) Notes.book().get(KIND + name);
        ghost = Ghost.load(file(name, kind));
        record = ghost == null ? 0 : Notes.book().get(TIME + Races.file(name, kind));
        way = ghost != null ? Way.of(ghost) : Races.ready(name);
        marks = ghost == null ? Races.marks(name) : List.of();
        if (way == null) Offer.say(t("Primeira vez nesta corrida: termine e o mod mostra o seu melhor caminho na próxima.", "First time in this race: finish it and the mod shows your best path next time."), Colors.WHITE);
    }

    private static void drop() {
        race = null;
        track = null;
        way = null;
        ghost = null;
        marks = List.of();
        at = mark = ticks = 0;
        record = 0;
    }

    private static void tick(Vec3 me) {
        track.step(me.x, me.y, me.z);
        ticks++;
        if (way != null) at = way.near(at, me.x, me.y, me.z);
        if (mark < marks.size() && me.distanceTo(vec(marks.get(mark))) < THERE) mark++;
    }

    private static void finish(Races.Word word) {
        if (race == null || !race.equals(word.race())) return;
        Races.Result done = track.finish();
        if (done != null) {
            String key = TIME + Races.file(race, done.kind());
            long before = Notes.book().get(key);
            boolean best = before == 0 || word.millis() < before;
            String detail = before == 0 ? t("O caminho ficou guardado para a próxima", "Your path is saved for next time")
                    : best ? seconds(before - word.millis()) + t(" mais rápido que o seu melhor", " faster than your best") : seconds(word.millis() - before) + t(" atrás do seu melhor", " behind your best");
            Alerts.show(t("Corrida em ", "Race in ") + Races.time(word.millis()), detail, best ? Colors.READY : Colors.WHITE, best ? 1.4F : 1);
            Highlights.race(race, done.kind(), word.millis(), before);
            Notes.book().set(KIND + race, done.kind());
            if (best) try {
                done.ghost().save(file(race, done.kind()));
                Notes.book().set(key, word.millis());
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a corrida", e);
            }
        }
        drop();
    }

    private static String seconds(long millis) { return String.format(java.util.Locale.ROOT, "%.1fs", millis / 1000.0); }

    private static List<Row> rows() {
        if (race == null) return List.of();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.big(Races.name(race), Races.time((long) ticks * TICK), Colors.WHITE));
        if (way != null && way.timed()) {
            long gap = (long) (ticks - way.tick(at)) * TICK;
            rows.add(Row.of(t("Contra o seu melhor", "Against your best"), seconds(Math.abs(gap)) + (gap <= 0 ? t(" na frente", " ahead") : t(" atrás", " behind")), gap <= 0 ? Colors.READY : Colors.DANGER));
        }
        if (record > 0) rows.add(Row.of(t("Seu melhor", "Your best"), Races.time(record)));
        return rows;
    }

    // ---- no mundo

    private static Vec3 vec(double[] p) { return new Vec3(p[0], p[1], p[2]); }

    private static void hoops(Config c) {
        List<Vec3> path = new ArrayList<>();
        for (int i = 0; i <= HOOPS; i++) {
            double[] at = hoops.ahead(c.hoops, i);
            if (at == null) break;
            path.add(vec(at).add(0, 0.5, 0));
        }
        if (path.isEmpty()) return;
        Draw.place(Kind.NOW, BlockPos.containing(path.getFirst()), Colors.READY, t("Argola ", "Hoop ") + hoops.next());
        if (path.size() > 1) Draw.way(Kind.ROUTE, path, Colors.MOON, 4);
    }

    private static void draw(Vec3 camera, boolean figure) {
        if (way != null) Draw.way(Kind.ROUTE, way.ahead(at, AHEAD).stream().map(p -> vec(p).add(0, 0.1, 0)).toList(), Colors.MOON, 4);
        if (mark < marks.size()) {
            Draw.place(Kind.NOW, BlockPos.containing(vec(marks.get(mark))).below(), Colors.READY, mark == marks.size() - 1 ? t("Chegada", "Finish") : t("Volta aqui", "Turn back here"));
        }
        if (ghost == null || !figure) return;
        double tick = ticks + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double[] now = ghost.at(tick);
        if (now == null) return;
        double[] then = ghost.at(Math.max(0, tick - 2));
        Vec3 feet = vec(now).add(0, 0.05, 0);
        float alpha = (float) Math.clamp((feet.distanceTo(camera) - 1) / CLOSE, 0, 1);
        if (alpha > 0) RoomGhost.figure(feet, then == null ? null : vec(then).add(0, 0.05, 0), tick, camera, alpha);
    }

    // ---- /corridas

    private static int tell() {
        var times = Notes.book().under(TIME);
        if (times.isEmpty()) {
            Offer.say(t("Nenhuma corrida guardada. Faça uma no Dungeon Hub, Park, End ou Jerry e o mod guarda o seu melhor caminho.",
                    "No race saved yet. Do one in the Dungeon Hub, Park, End or Jerry and the mod keeps your best path."), Colors.WHITE);
            return 1;
        }
        for (String key : new TreeSet<>(times.keySet())) {
            int cut = key.lastIndexOf('-');
            int kind = key.charAt(cut + 1) - '0';
            String how = ((kind & 1) == 0 ? "" : t(", ida e volta", ", round trip")) + ((kind & 2) == 0 ? "" : t(", com teleporte", ", with teleports"));
            Offer.say(Races.name(key.substring(0, cut).replace('-', ' ').toUpperCase(java.util.Locale.ROOT)) + how + ": " + Races.time(times.get(key)), Colors.WHITE);
        }
        Offer.line("", t("[Apagar tudo]", "[Delete all]"), "corridas apagar");
        return 1;
    }

    private static int forget() {
        for (String key : List.copyOf(Notes.book().under(TIME).keySet())) {
            try {
                Files.deleteIfExists(folder.resolve(key + ".passagem"));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui apagar a corrida", e);
            }
            Notes.book().remove(TIME + key);
        }
        for (String key : List.copyOf(Notes.book().under(KIND).keySet())) Notes.book().remove(KIND + key);
        Offer.say(t("Os caminhos das corridas foram apagados.", "The race paths were deleted."), Colors.WHITE);
        return 1;
    }
}
