package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.BloodWay;
import com.exemplo.paivapack.core.DoorKey;
import com.exemplo.paivapack.core.DoorWay;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Guide;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RoomPrint;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As portas trancadas que o mapa da dungeon já mostra, marcadas no lugar delas. Verdes quando o time tem a chave. */
public final class DungeonDoors {
    private static final int BLOOD = 0xFF6B6B;
    private static final int FLOOR = 69;
    private static final int TALL = 4;
    private static final int WIDE = 3;
    private static final int EVERY = 5;
    private static final int LOOK = 20;
    private static final DoorKey key = new DoorKey();
    private static DoorWay way;
    private static BloodWay blood;
    private static final DungeonTrail trail = new DungeonTrail();
    /** O nome da sala do lado de lá, por porta; vazio se não se sabe. */
    private static final Map<DungeonGrid.Door, String> rooms = new HashMap<>();
    private static int asked;

    private DungeonDoors() { }

    static void register() {
        DungeonTrail.register();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.inDungeon()) key.read(Texts.plain(message)); });
        SkyBlock.onLeave(() -> {
            key.clear();
            rooms.clear();
            way = null;
            blood = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            DungeonGrid map = PaivaPack.config().bloodWay && mc.player != null ? DungeonMap.seen() : null;
            if (map == null) blood = null;
            else if (mc.player.tickCount % EVERY == 0) blood = BloodWay.of(map, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()), d -> d.locked() && !open(d));
            if (mc.player != null && ++asked % LOOK == 0) rooms(mc);
            DungeonGrid grid = key.held() && PaivaPack.config().doorRoute && mc.player != null && SkyBlock.inDungeon() ? DungeonMap.grid() : null;
            if (grid == null) {
                way = null;
                trail.stop();
            }
            else if (mc.player.tickCount % EVERY == 0) {
                way = DoorWay.of(grid, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()), key);
                if (way != null && open(way.door())) way = null;
                if (way == null || !Guides.is(Guide.KEY)) trail.stop();
                else trail.go(mc, grid, way, List.of());
            }
        });
        WorldDrawing.add(camera -> {
            for (DungeonGrid.Door d : closed()) {
                int[] at = d.corner();
                Draw.wall(kind(d), new AABB(at[0], FLOOR, at[1], at[0] + WIDE, FLOOR + TALL, at[1] + WIDE), color(d));
            }
            if (way != null && Guides.is(Guide.KEY)) route();
        });
        Labels.source(() -> {
            for (DungeonGrid.Door d : closed()) {
                int[] at = d.corner();
                Vec3 top = new Vec3(at[0] + WIDE / 2.0, FLOOR + TALL + 0.6, at[1] + WIDE / 2.0);
                Draw.name(kind(d), top, name(d) + rooms.getOrDefault(d, ""), color(d), false);
                if (Guides.is(Guide.BLOOD) || Guides.is(Guide.KEY) && way != null && way.door().equals(d)) Labels.arrow(top, Colors.READY, 1);
            }
        });
    }

    /** O nome vem dos blocos que o jogo já recebeu, como no mapa inteiro: só para quem ligou. */
    private static void rooms(Minecraft mc) {
        if (!Edition.FULL || !PaivaPack.config().doorRooms || DungeonRooms.ready() == null) {
            rooms.clear();
            return;
        }
        DungeonGrid grid = PaivaPack.config().doorsAhead ? DungeonMap.doors() : DungeonMap.grid();
        for (DungeonGrid.Door d : closed()) {
            if (d.color() == DungeonGrid.BLOOD || !rooms.getOrDefault(d, "").isEmpty() || grid == null) continue;
            DungeonGrid.Cell to = grid.beyond(d, DungeonGrid.cell(mc.player.getX(), mc.player.getZ()));
            String id = to == null ? "" : name(mc, grid, to);
            if (id.isEmpty()) continue;
            int secrets = DungeonRooms.ready().count(id);
            rooms.put(d, ": " + RoomBook.name(id) + (secrets == 0 ? "" : ", " + secrets + (secrets == 1 ? " secret" : " secrets")));
        }
    }

    /** A lista de salas não tem todos os quadrados das grandes: qualquer um deles serve. */
    private static String name(Minecraft mc, DungeonGrid grid, DungeonGrid.Cell at) {
        List<DungeonGrid.Cell> all = grid.rooms().stream().filter(r -> r.cells().contains(at)).findFirst().map(DungeonGrid.Room::cells).orElse(List.of(at));
        for (DungeonGrid.Cell c : all) {
            String id = DungeonRooms.nameAt(mc.level, RoomPrint.at(c.col()), RoomPrint.at(c.row()));
            if (!id.isEmpty()) return id;
        }
        return "";
    }

    /** Para os testes: o que se sabe da sala do outro lado de cada porta trancada. */
    public static List<String> beyond() { return List.copyOf(rooms.values()); }

    static boolean held() { return key.held(); }

    /** Para os testes: quantas portas estão marcadas. */
    public static int marked() { return closed().size(); }

    /** Quem abriu a última porta do Wither, ou vazio. */
    public static String opener() { return key.opener(); }

    /** O caminho até a sala do sangue enquanto ela está trancada, ou nulo. */
    static BloodWay blood() { return blood; }

    /** O caminho de agora até a porta que a chave abre, ou nulo. */
    static DoorWay way() { return way; }

    /** O caminho inteiro pelos blocos de verdade. Sem caminho, só a porta fica marcada: uma reta cruzaria as paredes. */
    private static void route() {
        for (var legs : trail.left(Lead.player())) DungeonTrail.draw(legs, Kind.DOOR_ROUTE, Colors.READY, true);
    }

    /** A rota de agora até a porta, para os testes. */
    public static List<com.exemplo.paivapack.core.Trail.Leg> trail() { return trail.legs().stream().flatMap(List::stream).toList(); }

    private static List<DungeonGrid.Door> closed() {
        Config c = PaivaPack.config();
        if (Guides.is(Guide.BLOOD)) { // no Blood rusher, só a próxima
            DungeonGrid.Door next = BloodRush.door();
            return next == null || !next.locked() || open(next) ? List.of() : List.of(next);
        }
        DungeonGrid grid = Edition.FULL && c.doorsAhead ? DungeonMap.doors() : c.dungeonDoors ? DungeonMap.grid() : null;
        return grid == null ? List.of() : grid.doors().stream().filter(d -> d.locked() && !open(d)).toList();
    }

    /** O mapa demora a contar que ela abriu; de perto, dá para ver que os blocos sumiram. */
    static boolean open(DungeonGrid.Door d) {
        var level = Minecraft.getInstance().level;
        BlockPos middle = new BlockPos(d.corner()[0] + 1, FLOOR + 1, d.corner()[1] + 1);
        return level == null || level.getChunkSource().hasChunk(middle.getX() >> 4, middle.getZ() >> 4) && level.getBlockState(middle).isAir();
    }

    private static Kind kind(DungeonGrid.Door d) { return key.opens(d) ? Kind.OPEN_DOOR : d.color() == DungeonGrid.BLOOD ? Kind.BLOOD_DOOR : Kind.WITHER_DOOR; }

    private static int color(DungeonGrid.Door d) { return key.opens(d) ? Colors.READY : d.color() == DungeonGrid.BLOOD ? BLOOD : Colors.MOON; }

    private static String name(DungeonGrid.Door d) { return d.color() == DungeonGrid.BLOOD ? t("Porta do sangue", "Blood door") : t("Porta do Wither", "Wither door"); }
}
