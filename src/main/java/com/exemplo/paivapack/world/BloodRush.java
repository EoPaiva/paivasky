package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.DoorWay;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RushWay;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Só o que serve para chegar ao sangue: a próxima porta e os mobs com estrela da sala, na melhor ordem. Os secrets esperam o sangue abrir. */
public final class BloodRush {
    private static final int EVERY = 5;
    private static final int FLOOR = 69;
    private static final DungeonTrail trail = new DungeonTrail();
    private static boolean opened;
    private static DoorWay way;
    private static List<Vec3> mobs = List.of();

    private BloodRush() { }

    /** Verdadeiro enquanto o jogador corre para o sangue. */
    public static boolean active() { return PaivaPack.config().bloodRusher && !opened && SkyBlock.inDungeon() && !Dungeon.run.inBoss(); }

    /** Os mobs da sala, na ordem. */
    public static List<Vec3> order() { return mobs; }

    /** A porta para onde a linha vai, ou nulo. */
    public static DungeonGrid.Door door() { return way == null ? null : way.door(); }

    /** A rota de agora inteira, para os testes. */
    public static List<com.exemplo.paivapack.core.Trail.Leg> trail() { return trail.legs().stream().flatMap(List::stream).toList(); }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && Texts.plain(message).strip().equals("The BLOOD DOOR has been opened!")) opened = true; });
        SkyBlock.onLeave(() -> {
            opened = false;
            clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !active()) {
                if (way != null || !mobs.isEmpty()) clear();
                return;
            }
            if (mc.player.tickCount % EVERY == 0) plan(mc);
        });
        WorldDrawing.add(camera -> { if (active()) draw(); });
        Labels.source(() -> {
            if (!active()) return;
            for (int i = 0; i < mobs.size() && mobs.size() > 1; i++) Labels.note(mobs.get(i).add(0, 2.4, 0), String.valueOf(i + 1), i == 0 ? Colors.WHITE : Colors.MOON);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(ClientCommands.literal("bloodrush").executes(s -> {
            boolean on = PaivaPack.config().bloodRusher = !PaivaPack.config().bloodRusher;
            PaivaPack.config().save();
            Offer.say(on ? t("Blood rusher ligado.", "Blood rusher on.") : t("Blood rusher desligado.", "Blood rusher off."), Colors.WHITE);
            return 1;
        })));
    }

    private static void clear() {
        way = null;
        mobs = List.of();
        trail.stop();
    }

    private static void plan(Minecraft mc) {
        DungeonGrid grid = DungeonMap.seen();
        DungeonGrid.Cell me = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        way = grid == null ? null : RushWay.of(grid, me, d -> !DungeonDoors.open(d));
        List<Vec3> found = StarredMobs.known().stream().filter(p -> together(grid, me, DungeonGrid.cell(p.x, p.z))).toList();
        List<double[]> next = way == null ? List.of() : way.points();
        double[] exit = next.isEmpty() ? null : new double[] {next.getFirst()[0], FLOOR, next.getFirst()[1]};
        mobs = Arrays.stream(RushWay.order(new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ()}, found.stream().map(p -> new double[] {p.x, p.y, p.z}).toList(), exit))
                .mapToObj(found::get).toList();
        if (grid == null || way == null && mobs.isEmpty()) trail.stop();
        else trail.go(mc, grid, way, mobs);
    }

    private static boolean together(DungeonGrid grid, DungeonGrid.Cell a, DungeonGrid.Cell b) {
        if (a.equals(b)) return true;
        return grid != null && grid.rooms().stream().anyMatch(r -> r.cells().contains(a) && r.cells().contains(b));
    }

    /** Até o próximo, uma linha forte. O que vem depois, uma linha fina, só para saber para que lado sair. Todas pelos blocos de verdade. */
    private static void draw() {
        var left = trail.left(Lead.player());
        int done = trail.legs().size() - left.size();
        boolean first = true;
        for (int i = 0; i < left.size(); i++) {
            if (left.get(i).isEmpty()) continue;
            boolean fight = done + i < mobs.size();
            DungeonTrail.draw(left.get(i), fight ? Kind.ROUTE : Kind.DOOR_ROUTE, fight ? Colors.MOON : Colors.READY, first);
            first = false;
        }
    }
}
