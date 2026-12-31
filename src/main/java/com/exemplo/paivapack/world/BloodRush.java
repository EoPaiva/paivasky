package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.ClearWay;
import com.exemplo.paivapack.core.Corners;
import com.exemplo.paivapack.core.DoorWay;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.Guide;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RushWay;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * As rotas sem secrets. No Blood rusher, só até a próxima porta no caminho do sangue, e ele descansa quando ela abre; nos modos de limpar, pelos mobs
 * com estrela da sala e depois pela porta da próxima sala por limpar.
 */
public final class BloodRush {
    private static final int EVERY = 5;
    private static final int FLOOR = 69;
    /** Uma sala pode ter mais de 30 mobs: só os próximos ganham número. */
    private static final int NUMBERED = 5;
    /** Quantos cantos entram na rota de uma vez. */
    private static final int CORNERS = 4;
    private static final DungeonTrail trail = new DungeonTrail();
    private static DoorWay way;
    private static DungeonGrid.Cell last;
    private static List<Vec3> mobs = List.of();
    /** Sem mob à vista em uma sala por limpar: os cantos por onde ainda não passou. */
    private static List<Vec3> corners = List.of();
    private static final Corners unseen = new Corners();
    /** Ainda há sala por limpar perto, para quem limpa antes de pegar secrets. */
    private static boolean pending;
    /** O mapa demora um pouco para marcar a sala como limpa depois do último mob. */
    private static final int QUIET = 30;
    private static int quiet;
    /** As salas comuns do mapa: nas de enigma, armadilha ou miniboss não há cantos para olhar. */
    private static final byte NORMAL = 63;

    private BloodRush() { }

    /** Verdadeiro enquanto uma destas rotas vale no lugar da rota dos secrets. */
    public static boolean active() { return rushing() || Guides.is(Guide.CLEAR); }

    /** Verdadeiro se agora só interessa limpar, e os secrets ficam de fora. */
    static boolean clearing() { return PaivaPack.config().clearMode || PaivaPack.config().clearFirst && pending; }

    /** Os cantos em que procurar, para os testes. */
    public static List<Vec3> corners() { return corners; }

    private static boolean rushing() { return Guides.is(Guide.BLOOD); }

    /** A sala do sangue já abriu nesta corrida: o Blood rusher descansa até a próxima, e continua ligado nas opções. */
    static boolean opened() { return Dungeon.run.bloodOpen(); }

    /** Os mobs da sala, na ordem. */
    public static List<Vec3> order() { return mobs; }

    /** A porta para onde a linha vai, ou nulo. */
    public static DungeonGrid.Door door() { return way == null ? null : way.door(); }

    /** A rota de agora inteira, para os testes. */
    public static List<com.exemplo.paivapack.core.Trail.Leg> trail() { return trail.legs().stream().flatMap(List::stream).toList(); }

    static void register() {
        SkyBlock.onLeave(() -> {
            pending = false;
            last = null;
            clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.player.tickCount % EVERY == 0) pending = pending(mc);
            if (mc.player == null || !active()) {
                if (way != null || !mobs.isEmpty() || !corners.isEmpty()) clear();
                return;
            }
            DungeonGrid.Cell at = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
            boolean moved = !at.equals(last); // em outra sala, a conta é outra na mesma hora
            boolean passed = way != null && way.door().locked() && DungeonDoors.open(way.door());
            last = at;
            if (passed) clear();
            if (moved || passed || mc.player.tickCount % EVERY == 0) plan(mc);
        });
        WorldDrawing.add(camera -> { if (active()) draw(); });
        Labels.source(() -> {
            if (!active()) return;
            if (!corners.isEmpty()) Labels.note(corners.getFirst().add(0, 1.6, 0), t("procure mobs aqui", "look for mobs here"), Colors.WHITE);
            for (int i = 0; i < Math.min(NUMBERED, mobs.size()) && mobs.size() > 1; i++) Labels.note(mobs.get(i).add(0, 2.4, 0), String.valueOf(i + 1), i == 0 ? Colors.WHITE : Colors.MOON);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            dispatcher.register(ClientCommands.literal("bloodrush").executes(s -> {
                boolean on = PaivaPack.config().bloodRusher = !PaivaPack.config().bloodRusher;
                PaivaPack.config().save();
                Offer.say(on ? t("Blood rusher ligado.", "Blood rusher on.") : t("Blood rusher desligado.", "Blood rusher off."), Colors.WHITE);
                return 1;
            }));
            for (String name : new String[] {"limpar", "clearmode"}) dispatcher.register(ClientCommands.literal(name).executes(s -> {
                boolean on = PaivaPack.config().clearMode = !PaivaPack.config().clearMode;
                PaivaPack.config().save();
                Offer.say(on ? t("Só limpar salas: ligado. Os secrets ficam de fora.", "Clear mode on. Secrets are left out.")
                        : t("Só limpar salas: desligado. A rota dos secrets voltou.", "Clear mode off. The secret route is back."), Colors.WHITE);
                return 1;
            }).then(ClientCommands.literal("primeiro").executes(s -> {
                boolean on = PaivaPack.config().clearFirst = !PaivaPack.config().clearFirst;
                PaivaPack.config().save();
                Offer.say(on ? t("Limpar primeiro: ligado. Os secrets voltam quando as salas de perto estiverem limpas.", "Clear first on. Secrets come back once the rooms nearby are clear.")
                        : t("Limpar primeiro: desligado.", "Clear first off."), Colors.WHITE);
                return 1;
            })));
        });
    }

    private static boolean pending(Minecraft mc) {
        if (!PaivaPack.config().clearFirst || !SkyBlock.inDungeon() || Dungeon.run.inBoss()) return false;
        DungeonGrid grid = DungeonMap.seen();
        DungeonGrid.Cell me = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        return grid != null && (ClearWay.left(grid, me) || ClearWay.first(grid, me, DungeonMap.team()) != null);
    }

    private static void clear() {
        way = null;
        mobs = List.of();
        corners = List.of();
        quiet = 0;
        trail.stop();
    }

    private static void plan(Minecraft mc) {
        DungeonGrid grid = DungeonMap.seen();
        DungeonGrid.Cell me = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        DungeonGrid.Door before = door();
        boolean rushing = rushing();
        DoorWay mine = grid == null || rushing ? null : ClearWay.planned(grid, DungeonMap.planned(grid, me), PaivaPack.config().clearMode);
        way = grid == null ? null : rushing ? RushWay.of(grid, me, d -> !DungeonDoors.open(d)) : mine != null ? mine
                : !PaivaPack.config().clearMode ? ClearWay.first(grid, me, DungeonMap.team()) : ClearWay.of(grid, me, DungeonMap.team(), d -> !DungeonDoors.open(d));
        // Correndo até o sangue nenhum mob é parada, nem os com estrela: só a próxima porta
        List<Vec3> found = rushing ? List.of() : StarredMobs.targets();
        // Falta um mob que ainda não apareceu: mandar para outra sala seria deixar esta pela metade
        if (way != null && !rushing && found.isEmpty() && ClearWay.left(grid, me)) way = null;
        quiet = found.isEmpty() ? quiet + EVERY : 0;
        corners = way == null && !rushing && quiet >= QUIET && ClearWay.left(grid, me) ? look(mc, grid, me) : List.of();
        List<double[]> next = way == null ? List.of() : way.points();
        double[] exit = next.isEmpty() ? null : new double[] {next.getFirst()[0], FLOOR, next.getFirst()[1]};
        mobs = Arrays.stream(RushWay.order(new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ()}, found.stream().map(p -> new double[] {p.x, p.y, p.z}).toList(), exit))
                .mapToObj(found::get).toList();
        if (before != null && !before.equals(door())) trail.stop(); // a linha da porta anterior some já, sem esperar pela conta da nova
        if (grid == null || way == null && mobs.isEmpty() && corners.isEmpty()) trail.stop();
        else trail.go(mc, grid, way, corners.isEmpty() ? mobs : corners);
    }

    private static List<Vec3> look(Minecraft mc, DungeonGrid grid, DungeonGrid.Cell me) {
        DungeonGrid.Room room = grid.rooms().stream().filter(r -> r.cells().contains(me)).findFirst().orElse(null);
        if (room == null || room.color() != NORMAL) return List.of();
        double x = mc.player.getX();
        double z = mc.player.getZ();
        List<double[]> left = unseen.left(room.cells(), x, z).stream().map(p -> new double[] {p[0], FLOOR + 1, p[1]}).toList();
        return Arrays.stream(RushWay.order(new double[] {x, FLOOR + 1, z}, left, null)).mapToObj(i -> new Vec3(left.get(i)[0], FLOOR + 1, left.get(i)[2])).limit(CORNERS).toList();
    }

    /** Até o próximo, uma linha forte. O que vem depois, uma linha fina, só para saber para que lado sair. Todas pelos blocos de verdade. */
    private static void draw() {
        var left = trail.left(Lead.player());
        int done = trail.legs().size() - left.size();
        boolean first = true;
        for (int i = 0; i < left.size(); i++) {
            if (left.get(i).isEmpty()) continue;
            boolean fight = done + i < Math.max(mobs.size(), corners.size());
            DungeonTrail.draw(left.get(i), fight ? Kind.ROUTE : Kind.DOOR_ROUTE, fight ? Colors.MOON : Colors.READY, first);
            first = false;
        }
    }
}
