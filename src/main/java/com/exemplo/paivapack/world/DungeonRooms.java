package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.RoomPrint;
import com.exemplo.paivapack.core.Rotation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Descobre em que sala da dungeon o jogador está, pelos blocos do teto. */
public final class DungeonRooms {
    private record Cell(int x, int z) {
        Cell next(Direction d) { return new Cell(x + d.getStepX() * RoomPrint.SIZE, z + d.getStepZ() * RoomPrint.SIZE); }
    }

    /** Uma sala reconhecida neste mapa. As posições de dentro dela valem para qualquer lado em que ela esteja virada. */
    static final class Room {
        final DungeonData.Room data;
        final Rotation rotation;
        final int x;
        final int z;

        Room(DungeonData.Room data, Rotation rotation, int x, int z) {
            this.data = data;
            this.rotation = rotation;
            this.x = x;
            this.z = z;
        }

        String name() { return data.name(); }

        BlockPos world(int[] p) { return world(p[0], p[1], p[2]); }

        BlockPos world(int px, int py, int pz) {
            int[] at = rotation.toWorld(x, z, px, pz);
            return new BlockPos(at[0], py, at[1]);
        }

        int[] inside(BlockPos pos) {
            int[] at = rotation.toRoom(x, z, pos.getX(), pos.getZ());
            return new int[] {at[0], pos.getY(), at[1]};
        }
    }

    private static final int EVERY = 5;
    private static final List<BooleanSupplier> needs = new ArrayList<>();
    private static final Map<Cell, Room> cells = new HashMap<>();
    private static CompletableFuture<DungeonData> loading;
    private static DungeonData data;
    private static Room here;
    private static Cell last;
    private static int ticks;

    private DungeonRooms() { }

    /** Quem usa a sala. Se ninguém está ligado, nada é procurado. */
    static void need(BooleanSupplier on) { needs.add(on); }

    /** A sala atual, ou nulo. */
    static Room here() { return here; }

    /** A sala já visitada em um quadrado da grade do mapa, ou nulo. */
    static Room at(int col, int row) { return cells.get(new Cell(RoomPrint.at(col), RoomPrint.at(row))); }

    /** A sala já visitada que tem este lugar, ou nulo. */
    static Room at(Vec3 pos) { return cells.get(new Cell(RoomPrint.center((int) Math.floor(pos.x)), RoomPrint.center((int) Math.floor(pos.z)))); }

    /** Os quadrados do mapa que esta sala ocupa, pelo centro. */
    static List<int[]> cells(Room room) { return cells.entrySet().stream().filter(e -> e.getValue() == room).map(e -> new int[] {e.getKey().x, e.getKey().z}).toList(); }

    static int count() { return cells.size(); }

    static DungeonData data() { return data; }

    /** Para as telas: nulo enquanto carrega. */
    public static DungeonData ready() { return loaded() ? data : null; }

    /** Troca os dados; o teste usa uma sala montada por ele. */
    public static void use(DungeonData next) {
        data = next;
        forget();
    }

    private static void forget() {
        cells.clear();
        here = null;
    }

    public static void register() {
        SkyBlock.onLeave(DungeonRooms::forget);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!SkyBlock.inDungeon() || needs.stream().noneMatch(BooleanSupplier::getAsBoolean)) {
                here = null;
                return;
            }
            if (mc.player == null || !loaded()) return;
            // A arena do boss dos primeiros andares fica em cima do lugar das salas
            if (Dungeon.run.inBoss()) {
                here = null;
                return;
            }
            Cell cell = new Cell(RoomPrint.center(mc.player.getBlockX()), RoomPrint.center(mc.player.getBlockZ()));
            boolean moved = !cell.equals(last);
            last = cell;
            if (++ticks % EVERY != 0 && !moved) return;
            here = cells.get(cell);
            if (here == null) here = identify(mc.level, cell);
        });
    }

    /** São dados grandes: só carregam na primeira dungeon, fora da linha principal do jogo. */
    private static boolean loaded() {
        if (data != null) return true;
        if (loading == null) loading = CompletableFuture.supplyAsync(DungeonData::load);
        if (!loading.isDone() || loading.isCompletedExceptionally()) return false;
        data = loading.join();
        return true;
    }

    private static Room identify(ClientLevel level, Cell start) {
        DungeonData.Room room = roomAt(level, start);
        // A lista de salas não tem todos os quadrados de algumas salas grandes: esses são achados pelo vizinho
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (room == null && joined(level, start, start.next(d))) room = roomAt(level, start.next(d));
        }
        if (room == null) return null;
        Set<Cell> all = new HashSet<>(Set.of(start));
        Deque<Cell> open = new ArrayDeque<>(all);
        while (!open.isEmpty()) {
            Cell c = open.pop();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Cell next = c.next(d);
                DungeonData.Room there = roomAt(level, next);
                if (!all.contains(next) && (there == room || there == null && joined(level, c, next))) {
                    all.add(next);
                    open.push(next);
                }
            }
        }
        Room fresh = corner(level, room, all);
        // Com pouca distância de visão a sala chega aos pedaços: continua a rota que já estava em andamento
        Room found = fresh == null ? null : cells.values().stream()
                .filter(f -> f.data == fresh.data && f.x == fresh.x && f.z == fresh.z).findFirst().orElse(fresh);
        if (found != null) all.forEach(c -> cells.put(c, found)); // senão, tenta de novo quando mais blocos chegarem
        return found;
    }

    /** Dois quadrados são da mesma sala quando o teto segue na mesma altura entre eles; entre salas há um vão. */
    private static boolean joined(ClientLevel level, Cell a, Cell b) {
        Cell middle = new Cell((a.x + b.x) / 2, (a.z + b.z) / 2);
        for (Cell c : List.of(a, middle, b)) if (!level.getChunkSource().hasChunk(c.x >> 4, c.z >> 4)) return false;
        int roof = roof(level, a);
        return roof > 0 && roof == roof(level, middle) && roof == roof(level, b);
    }

    private static Room corner(ClientLevel level, DungeonData.Room room, Set<Cell> all) {
        if (room.name().startsWith("Fairy")) {
            Cell c = all.iterator().next();
            return new Room(room, Rotation.SOUTH, c.x - 15, c.z - 15);
        }
        for (Cell c : all) {
            int roof = roof(level, c);
            for (Rotation r : Rotation.values()) {
                BlockPos pos = new BlockPos(c.x + r.cornerX, roof, c.z + r.cornerZ);
                if (blue(level.getBlockState(pos)) && (all.size() == 1 || alone(level, pos))) {
                    return new Room(room, r, pos.getX(), pos.getZ());
                }
            }
        }
        return null;
    }

    /** Em salas grandes, o mesmo bloco azul aparece no meio do teto; o do canto fica solto. */
    private static boolean alone(ClientLevel level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState side = level.getBlockState(pos.relative(d));
            if (!side.isAir() && !blue(side)) return false;
        }
        return true;
    }

    private static boolean blue(BlockState state) { return state.is(Blocks.DYED_TERRACOTTA.blue()); }

    private static DungeonData.Room roomAt(ClientLevel level, Cell c) {
        if (!level.getChunkSource().hasChunk(c.x >> 4, c.z >> 4)) return null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<DungeonData.Room> found = data.byCore(RoomPrint.hash(roof(level, c),
                y -> BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.set(c.x, y, c.z)).getBlock()).toString()));
        if (found.size() < 2) return found.isEmpty() ? null : found.getFirst();
        // Só uma coluna é igual em duas salas, e uma delas é a do gelo
        boolean ice = iced(level, c);
        return found.stream().filter(r -> r.name().startsWith("Ice-") == ice).findFirst().orElse(found.getFirst());
    }

    /** O chão de gelo do Ice Fill, em três andares. */
    private static boolean iced(ClientLevel level, Cell c) {
        int ice = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.x - 15, 69, c.z - 15, c.x + 15, 71, c.z + 15)) {
            BlockState state = level.getBlockState(p);
            if ((state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)) && ++ice > 12) return true;
        }
        return false;
    }

    /** O nome da sala que tem o centro aqui; vazio se não está na lista. */
    static String nameAt(ClientLevel level, int x, int z) {
        DungeonData.Room room = roomAt(level, new Cell(x, z));
        return room == null ? "" : room.name();
    }

    private static int roof(ClientLevel level, Cell c) { return roof(level, c.x, c.z); }

    /** A altura do teto, ou 0 se não há nada nesta coluna. */
    static int roof(ClientLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 160; y >= 12; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (!state.isAir()) return state.is(Blocks.GOLD_BLOCK) ? y - 1 : y;
        }
        return 0;
    }
}
