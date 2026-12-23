package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.RouteRun;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/** Mostra o caminho até cada secret, um por vez. Não anda nem clica por ele. */
public final class DungeonRoute {
    /** O andamento em uma sala. */
    private static final class Trip {
        final Room room;
        /** Sem rota pronta, mostra todos os secrets que faltam. */
        final List<DungeonData.Secret> secrets;
        RouteRun run;
        boolean cleared;

        Trip(Room room) {
            this.room = room;
            this.secrets = new ArrayList<>(DungeonRooms.data().secrets(room.name()));
        }

        BlockPos world(int[] p) { return room.world(p); }

        int[] inside(BlockPos p) { return room.inside(p); }
    }

    private static final int EVERY = 5;
    private static final int SECRET = Colors.READY;
    private static final int ETHERWARP = 0x8FB8FF;
    private static final int BREAK = 0xFFD58A;
    private static final int CLICK = Colors.WHITE;
    private static final int BOOM = Colors.DANGER;
    private static final int PEARL = 0x5FD0E6;
    private static final Map<Room, Trip> trips = new IdentityHashMap<>();
    private static Trip here;
    private static int ticks;

    private DungeonRoute() { }

    /** Nome da sala atual, ou nulo. */
    public static String room() { return DungeonRooms.here() == null ? null : DungeonRooms.here().name(); }

    /** Andamento da rota, como "2/6", ou nulo se a sala não tem rota. */
    public static String progress() {
        return here == null || here.run == null ? null : Math.min(here.run.index() + 1, here.run.size()) + "/" + here.run.size();
    }

    public static boolean finished() { return here != null && (here.cleared || here.run != null && here.run.current() == null); }

    public static void register(KeyMapping.Category category) {
        KeyMapping next = Keys.add("proximo", InputConstants.KEY_RIGHT, category);
        KeyMapping back = Keys.add("anterior", InputConstants.KEY_LEFT, category);
        SkyBlock.onLeave(() -> {
            trips.clear();
            here = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on()) {
                here = null;
                return;
            }
            while (next.consumeClick()) move(1);
            while (back.consumeClick()) move(-1);
            if (++ticks % EVERY != 0 || mc.player == null) return;
            enter(mc);
            if (here == null) return;
            double[] at = {mc.player.getX(), mc.player.getY(), mc.player.getZ()};
            int[] in = here.inside(BlockPos.containing(at[0], at[1], at[2]));
            if (here.run != null) here.run.near(in[0] + 0.5, at[1], in[2] + 0.5);
            else here.secrets.removeIf(s -> !clickable(s) && s.kind().matches("item|bat")
                    && Math.abs(s.x() - in[0]) <= 2 && Math.abs(s.y() - in[1]) <= 2 && Math.abs(s.z() - in[2]) <= 2);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() && here != null && on()) {
                int[] p = here.inside(hit.getBlockPos());
                if (here.run != null) here.run.clicked(p[0], p[1], p[2]);
                else here.secrets.removeIf(s -> clickable(s) && s.x() == p[0] && s.y() == p[1] && s.z() == p[2]);
            }
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay || here == null) return;
            String secrets = DungeonText.secrets(message.getString());
            if (secrets == null) return;
            String[] n = secrets.split("/");
            here.cleared = Digits.whole(n[0]) >= Digits.whole(n[1]);
        });
        DungeonRooms.need(() -> PaivaPack.config().secretRoute);
        WorldDrawing.add(DungeonRoute::draw);
    }

    private static boolean on() { return PaivaPack.config().secretRoute && SkyBlock.inDungeon(); }

    private static boolean clickable(DungeonData.Secret s) { return s.kind().matches("chest|wither|lever"); }

    private static void move(int by) { if (here != null && here.run != null) here.run.move(by); }

    private static void enter(Minecraft mc) {
        Room room = DungeonRooms.here();
        here = room == null ? null : trips.computeIfAbsent(room, Trip::new);
        if (here == null || here.run != null) return;
        List<List<DungeonData.Step>> routes = DungeonRooms.data().routes(room.name());
        if (routes.isEmpty()) return;
        int[] p = here.inside(mc.player.blockPosition());
        here.run = new RouteRun(DungeonData.nearest(routes, p[0], p[1], p[2]));
    }

    // ---- desenho

    private static void draw(Vec3 camera) {
        Trip f = here;
        if (f == null || f.cleared || !PaivaPack.config().secretRoute) return;
        if (f.run == null) {
            for (DungeonData.Secret s : f.secrets) {
                Draw.place(f.world(new int[] {s.x(), s.y(), s.z()}), SECRET, name(s.kind()));
            }
            return;
        }
        DungeonData.Step step = f.run.current();
        if (step == null) return;
        path(f, step);
        boxes(f, step.ether(), ETHERWARP, "etherwarp");
        boxes(f, step.use(), CLICK, t("clicar", "click"));
        boxes(f, step.tnt(), BOOM, "superboom");
        if (step.mine() != null) for (int[] p : step.mine()) {
            BlockPos pos = f.world(p);
            if (!Minecraft.getInstance().level.getBlockState(pos).isAir()) Draw.place(pos, BREAK, null);
        }
        if (step.pearl() != null) for (double[] p : step.pearl()) pearl(f, p);
        Draw.place(f.world(step.at()), SECRET, name(step.type()));
    }

    private static String name(String kind) {
        return switch (kind) {
            case "interact" -> t("abrir", "open");
            case "bat" -> t("morcego", "bat");
            case "exit" -> t("saída", "exit");
            case "prince" -> "Prince";
            case "chest" -> t("baú", "chest");
            case "wither" -> t("essência", "essence");
            case "lever" -> t("alavanca", "lever");
            default -> kind;
        };
    }

    private static void boxes(Trip f, int[][] all, int color, String name) {
        if (all != null) for (int[] p : all) Draw.place(f.world(p), color, name);
    }

    /** Liga o jogador ao ponto mais perto do caminho e segue dali em diante. */
    private static void path(Trip f, DungeonData.Step step) {
        if (step.path() == null || step.path().length == 0) return;
        Vec3 player = Minecraft.getInstance().player.getPosition(
                Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, 0.15, 0);
        List<Vec3> points = new ArrayList<>();
        int nearest = 0;
        for (int[] p : step.path()) {
            points.add(Vec3.atBottomCenterOf(f.world(p)).add(0, 0.15, 0));
            if (points.getLast().distanceToSqr(player) < points.get(nearest).distanceToSqr(player)) nearest = points.size() - 1;
        }
        Vec3 from = player;
        for (Vec3 to : points.subList(nearest, points.size())) {
            Draw.line(from, to, Colors.MOON, 6);
            from = to;
        }
        Draw.line(from, Vec3.atCenterOf(f.world(step.at())), Colors.MOON, 6);
    }

    /** Onde ficar e para onde mirar a pérola. */
    private static void pearl(Trip f, double[] p) {
        double[] at = f.room.rotation.toWorld((double) f.room.x, f.room.z, p[0], p[2]);
        Draw.place(BlockPos.containing(at[0], p[1] - 0.5, at[1]), PEARL, t("pérola", "pearl"));
        Vec3 eye = new Vec3(at[0], p[1] + 1.62, at[1]);
        Draw.line(eye, eye.add(Vec3.directionFromRotation((float) p[3], (float) p[4] + f.room.rotation.yaw() + 90).scale(10)), PEARL, 3);
    }
}
