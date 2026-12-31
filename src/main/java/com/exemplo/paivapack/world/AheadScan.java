package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.AheadMap;
import com.exemplo.paivapack.core.AheadMap.Between;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.RoomPrint;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Procura as salas e as portas nos blocos que o jogo já recebeu, um pouco por vez. Só para quem ligou uma das opções. */
final class AheadScan {
    private static final int SIDE = 2 * AheadMap.COUNT - 1;
    private static final int FLOOR = 69;
    private static final int EVERY = 3;
    private static final int MOST = 8;

    private static final AheadMap map = new AheadMap();
    private static int next;
    private static int ticks;
    private static int version;

    private AheadScan() { }

    static AheadMap map() { return map; }

    /** Muda a cada coisa nova encontrada. */
    static int version() { return version; }

    static boolean on() {
        Config c = PaivaPack.config();
        return Edition.FULL && (c.dungeonAhead || c.doorsAhead);
    }

    static void register() {
        SkyBlock.onLeave(() -> {
            map.clear();
            next = 0;
            version++;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on() || ++ticks % EVERY != 0 || mc.level == null || !SkyBlock.inDungeon() || Dungeon.run.inBoss() || DungeonRooms.ready() == null) return;
            int looked = 0;
            for (int i = 0; i < SIDE * SIDE && looked < MOST; i++) {
                int at = next;
                next = (next + 1) % (SIDE * SIDE);
                if (look(mc.level, at % SIDE, at / SIDE)) looked++;
            }
        });
    }

    /** @return se precisou ler os blocos: o que já se conhece não custa nada */
    private static boolean look(ClientLevel level, int col, int row) {
        boolean right = col % 2 == 1;
        boolean down = row % 2 == 1;
        if (right && down) return false;
        Cell from = new Cell(col / 2, row / 2);
        int half = RoomPrint.SIZE / 2;
        int x = RoomPrint.at(0) + col * half;
        int z = RoomPrint.at(0) + row * half;
        if ((right || down ? map.known(from, down) : map.known(from)) || !level.getChunkSource().hasChunk(x >> 4, z >> 4)) return false;
        int roof = DungeonRooms.roof(level, x, z);
        if (roof <= 0) return true;
        if (!right && !down) {
            map.room(from, DungeonRooms.nameAt(level, x, z));
            version++;
            return true;
        }
        Cell to = right ? new Cell(from.col() + 1, from.row()) : new Cell(from.col(), from.row() + 1);
        if (!map.known(from) || !map.known(to)) return true; // primeiro as salas dos dois lados
        map.between(from, down, between(level, new BlockPos(x, FLOOR, z), roof, map.name(from), map.name(to)));
        version++;
        return true;
    }

    private static Between between(ClientLevel level, BlockPos pos, int roof, String one, String two) {
        if (AheadMap.door(roof)) {
            BlockState block = level.getBlockState(pos);
            if (block.is(Blocks.COAL_BLOCK)) return Between.WITHER;
            if (block.is(Blocks.DYED_TERRACOTTA.red())) return Between.BLOOD;
            return one.startsWith("Entrance") || two.startsWith("Entrance") ? Between.ENTRANCE : Between.OPEN;
        }
        return one.isEmpty() || two.isEmpty() || one.equals(two) ? Between.JOINED : Between.EMPTY;
    }
}
