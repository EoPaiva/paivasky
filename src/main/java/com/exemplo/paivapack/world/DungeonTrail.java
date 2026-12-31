package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DoorWay;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Trail;
import com.exemplo.paivapack.core.Trail.Gear;
import com.exemplo.paivapack.core.Trail.Leg;
import com.exemplo.paivapack.core.Trail.Square;
import com.exemplo.paivapack.core.Trail.Stop;
import com.exemplo.paivapack.core.Walk;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/** A rota pelas salas da dungeon, pelos blocos de verdade. A leitura é feita aos poucos e a conta, fora do jogo: nenhum quadro espera por ela. */
final class DungeonTrail {
    private record Read(Square square, int at) { }

    /** O que foi pedido: enquanto não muda, a rota vale. */
    private record Ask(List<Cell> cells, List<Stop> stops, Gear gear) { }

    private record Answer(Ask ask, int version, List<List<Leg>> legs) { }

    private static final int FLOOR = 70;
    private static final double EYE = 1.5;
    /** Uma sala é lida de novo depois disto: uma porta abriu, alguém quebrou uma parede. */
    private static final int OLD = 40;
    private static final int AGAIN = 10;
    /** Sem caminho, procurar de novo custa mais. */
    private static final int LOST = 60;
    private static final double OFF = 1.6;
    private static final double LANDED = 4;
    private static final int TELEPORT = 0x5FD0E6;
    /** Onde o Hypixel não deixa teleportar. */
    private static final List<String> STUCK = List.of("Trap", "Teleport-Pad", "Boxes-Room");
    private static final byte SOLID = 1;
    private static final byte BAD = 2;
    private static final byte CLIMB = 3;
    private static final byte TALL = 4;
    private static final ExecutorService line = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaSky rota");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static final Map<Cell, Read> known = new HashMap<>();
    private static final Map<BlockState, Byte> kinds = new IdentityHashMap<>();
    private static int version;
    private static int lastRead;

    private Ask ask;
    private boolean busy;
    private int asked;
    private volatile Answer ready;
    private Answer now;

    static void register() {
        SkyBlock.onLeave(() -> {
            known.clear();
            version++;
        });
    }

    /**
     * Uma vez a cada poucos ticks.
     *
     * @param way  o caminho pelo mapa: as salas por onde se pode passar, e a porta no fim; nulo se só importam os lugares
     * @param mobs onde passar antes, na ordem
     */
    void go(Minecraft mc, DungeonGrid grid, DoorWay way, List<Vec3> mobs) {
        Answer fresh = ready;
        if (fresh != null) {
            ready = null;
            busy = false;
            now = fresh;
        }
        List<Cell> path = way == null ? List.of(DungeonGrid.cell(mc.player.getX(), mc.player.getZ())) : way.cells();
        List<Cell> cells = new ArrayList<>();
        int reached = 0;
        for (Cell c : path) {
            List<Cell> room = grid.rooms().stream().filter(r -> r.cells().contains(c)).findFirst().map(Room::cells).orElse(List.of(c));
            if (!loaded(mc, c)) break;
            reached++;
            for (Cell one : room) if (!cells.contains(one) && loaded(mc, one)) cells.add(one);
        }
        if (cells.isEmpty()) {
            stop();
            return;
        }
        if (!read(mc, cells)) return;
        List<Stop> stops = new ArrayList<>();
        // Um mob anda: a rota só muda quando ele sai de perto de onde estava
        for (Vec3 m : mobs) stops.add(new Stop((int) Math.floor(m.x / 3) * 3 + 1, (int) Math.floor(m.y), (int) Math.floor(m.z / 3) * 3 + 1, 3));
        if (way != null) {
            // Longe, o jogo ainda não recebeu os blocos: a rota vai até onde dá para ter certeza
            double[] end = way.points().get(reached - 1);
            stops.add(new Stop((int) Math.floor(end[0]), FLOOR, (int) Math.floor(end[1]), 3));
        }
        Ask next = new Ask(cells, stops, gear(mc));
        int tick = mc.player.tickCount;
        boolean same = next.equals(ask) && now != null && now.version == version;
        boolean lost = now != null && now.legs.stream().allMatch(List::isEmpty);
        if (busy || Math.abs(tick - asked) < (same && lost ? LOST : AGAIN) || same && !lost && off(mc.player.position()) < OFF) return;
        ask = next;
        asked = tick;
        busy = true;
        int with = version;
        Vec3 me = mc.player.position();
        List<Square> squares = cells.stream().map(c -> known.get(c).square).toList();
        line.execute(() -> {
            List<List<Leg>> legs = List.of();
            try {
                legs = new Trail(cells, squares).through(me.x, me.y, me.z, stops, next.gear);
            } finally {
                ready = new Answer(next, with, legs);
            }
        });
    }

    void stop() {
        ask = null;
        now = null;
    }

    /** O caminho até cada parada, do começo. Vazio enquanto não há. */
    List<List<Leg>> legs() { return now == null || ask == null ? List.of() : now.legs; }

    private double off(Vec3 me) {
        double least = Double.MAX_VALUE;
        for (List<Leg> stop : legs()) for (Leg leg : stop) if (!leg.warp()) least = Math.min(least, Walk.closest(leg.points(), me.x, me.y, me.z)[4]);
        return least;
    }

    /** O que falta, a partir do jogador. */
    List<List<Leg>> left(Vec3 me) {
        List<List<Leg>> all = legs();
        int stop = 0;
        int part = 0;
        double[] best = null;
        for (int i = 0; i < all.size(); i++) for (int j = 0; j < all.get(i).size(); j++) {
            Leg leg = all.get(i).get(j);
            if (leg.warp()) continue;
            double[] at = Walk.closest(leg.points(), me.x, me.y, me.z);
            if (best != null && at[4] >= best[4] - 0.01) continue;
            best = at;
            stop = i;
            part = j;
        }
        if (best == null) return List.of();
        List<List<Leg>> out = new ArrayList<>();
        for (int i = stop; i < all.size(); i++) {
            List<Leg> legs = new ArrayList<>(all.get(i));
            if (i == stop) {
                legs = new ArrayList<>(legs.subList(part, legs.size()));
                List<double[]> points = new ArrayList<>(List.of(new double[] {me.x, me.y, me.z}, new double[] {best[1], best[2], best[3]}));
                List<double[]> old = legs.getFirst().points();
                points.addAll(old.subList(Math.min((int) best[0] + 1, old.size()), old.size()));
                boolean hop = legs.getFirst().hop();
                if (hop) points.remove(1); // cada ponto de um teleporte é onde ele deixa o jogador
                // O que falta é menos que um teleporte: ele já chegou
                if (hop && points.size() > 1 && Math.hypot(points.get(1)[0] - me.x, points.get(1)[2] - me.z) < LANDED) points.remove(1);
                legs.set(0, new Leg(false, hop && points.size() > 1, points));
            }
            out.add(legs);
        }
        return out;
    }

    /** @param strong a linha de agora; as outras são finas */
    static void draw(List<Leg> legs, Kind kind, int color, boolean strong) {
        boolean next = strong;
        for (Leg leg : legs) {
            List<Vec3> points = leg.points().stream().map(p -> new Vec3(p[0], p[1], p[2])).toList();
            if (leg.hop()) {
                hops(points, kind, color, strong, next);
                next = false; // só o próximo tem nome: os outros vêm depois dele
                continue;
            }
            if (!leg.warp()) {
                if (strong) Draw.way(kind, points, color, 5);
                else for (int i = 1; i < points.size(); i++) Draw.line(kind, points.get(i - 1), points.get(i), color, 2);
                continue;
            }
            Vec3 eye = points.getFirst();
            Draw.floor(Kind.ETHERWARP, new Vec3(eye.x, Math.floor(eye.y), eye.z), DungeonRoute.ETHERWARP, 1);
            Draw.line(kind, eye.add(0, -0.4, 0), points.getLast(), DungeonRoute.ETHERWARP, 2);
            Draw.place(Kind.ETHERWARP, BlockPos.containing(points.getLast()), DungeonRoute.ETHERWARP, "etherwarp");
        }
    }

    /** Onde cada teleporte deixa o jogador, e para onde olhar: reto, na altura do olho. */
    private static void hops(List<Vec3> points, Kind kind, int color, boolean strong, boolean named) {
        for (int i = 1; i < points.size(); i++) {
            Draw.line(kind, points.get(i - 1), points.get(i), strong ? TELEPORT : color, strong ? 4 : 2);
            if (strong) Draw.floor(Kind.TELEPORT, points.get(i), TELEPORT, i == 1 ? 1 : 0.6F);
        }
        if (!named || points.size() < 2) return;
        int count = points.size() - 1;
        Draw.name(Kind.TELEPORT, points.get(1).add(0, EYE, 0), t("teleporte", "teleport") + (count > 1 ? " ×" + count : ""), TELEPORT, false);
    }

    /** O que há na barra para ir mais rápido. */
    private static Gear gear(Minecraft mc) {
        DungeonRooms.Room here = DungeonRooms.here();
        boolean stuck = here != null && STUCK.stream().anyMatch(here.name()::startsWith);
        boolean quick = PaivaPack.config().quickRoute && !stuck;
        int hop = 0;
        for (int i = 0; quick && i < 9; i++) {
            ItemStack item = mc.player.getInventory().getItem(i);
            if (!item.isEmpty()) hop = Math.max(hop, Etherwarp.hop(item));
        }
        return new Gear(stuck ? 0 : range(mc), hop, quick);
    }

    /** O maior alcance entre os itens da barra, ou zero. */
    private static int range(Minecraft mc) {
        int best = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack item = mc.player.getInventory().getItem(i);
            if (!item.isEmpty()) best = Math.max(best, Etherwarp.range(item));
        }
        return best;
    }

    // ---- os blocos

    private static boolean loaded(Minecraft mc, Cell c) {
        int x = Trail.WORLD + c.col() * Trail.SIDE;
        int z = Trail.WORLD + c.row() * Trail.SIDE;
        for (int cx = x >> 4; cx <= x + 31 >> 4; cx++) for (int cz = z >> 4; cz <= z + 31 >> 4; cz++) if (!mc.level.getChunkSource().hasChunk(cx, cz)) return false;
        return true;
    }

    /** Lê no máximo um quadrado por vez. @return se já se sabe de todos */
    private static boolean read(Minecraft mc, List<Cell> cells) {
        int tick = mc.player.tickCount;
        Cell oldest = null;
        boolean all = true;
        for (Cell c : cells) {
            Read r = known.get(c);
            if (r == null) {
                if (all) oldest = c;
                all = false;
            } else if (all && Math.abs(tick - r.at) > OLD && (oldest == null || r.at < known.get(oldest).at)) oldest = c;
        }
        if (oldest == null || tick == lastRead) return all;
        lastRead = tick;
        Square square = square(mc, oldest);
        Read old = known.put(oldest, new Read(square, tick));
        if (old == null || !square.same(old.square)) version++;
        return cells.stream().allMatch(known::containsKey);
    }

    private static Square square(Minecraft mc, Cell c) {
        Square out = new Square();
        int x0 = Trail.WORLD + c.col() * Trail.SIDE;
        int z0 = Trail.WORLD + c.row() * Trail.SIDE;
        for (int cx = x0 >> 4; cx <= x0 + 31 >> 4; cx++) for (int cz = z0 >> 4; cz <= z0 + 31 >> 4; cz++) {
            LevelChunk chunk = mc.level.getChunk(cx, cz);
            LevelChunkSection[] sections = chunk.getSections();
            int fromX = Math.max(x0, cx << 4), toX = Math.min(x0 + 31, (cx << 4) + 15);
            int fromZ = Math.max(z0, cz << 4), toZ = Math.min(z0 + 31, (cz << 4) + 15);
            for (int i = 0; i < sections.length; i++) {
                int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
                if (sections[i].hasOnlyAir() || bottom + 15 < Trail.LOW || bottom >= Trail.LOW + Trail.TALL) continue;
                for (int y = 0; y < 16; y++) for (int z = fromZ; z <= toZ; z++) for (int x = fromX; x <= toX; x++) {
                    BlockState state = sections[i].getBlockState(x & 15, y, z & 15);
                    if (state.isAir()) continue;
                    switch (kinds.computeIfAbsent(state, DungeonTrail::kind)) {
                        case SOLID -> out.solid(x - x0, bottom + y, z - z0);
                        case BAD -> out.bad(x - x0, bottom + y, z - z0);
                        case CLIMB -> out.climb(x - x0, bottom + y, z - z0);
                        case TALL -> {
                            out.solid(x - x0, bottom + y, z - z0);
                            out.solid(x - x0, bottom + y + 1, z - z0); // uma cerca: não se pula
                        }
                        default -> { }
                    }
                }
            }
        }
        return out;
    }

    private static byte kind(BlockState state) {
        if (state.is(BlockTags.CLIMBABLE)) return CLIMB;
        if (state.getFluidState().is(FluidTags.LAVA)) return BAD;
        var shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        double top = shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
        return top > 1.01 ? TALL : top > 0.3 ? SOLID : 0; // um tapete não segura ninguém
    }
}
