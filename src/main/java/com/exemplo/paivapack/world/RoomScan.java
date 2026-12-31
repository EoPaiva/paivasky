package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.RoomPrint;
import com.exemplo.paivapack.core.RoomShape;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.slf4j.LoggerFactory;

/** Guarda o formato de cada sala em que o jogador entrou, uma fileira de blocos por vez, para /salas desenhar o chão dela. */
public final class RoomScan {
    private static final int HALF = RoomPrint.SIZE / 2;
    private static Path folder;
    /** De quantos quadrados é o desenho já guardado de cada sala. */
    private static final Map<String, Integer> saved = new HashMap<>();
    private static DungeonRooms.Room room;
    private static List<int[]> cells = List.of();
    private static RoomShape shape;
    private static int row;

    private RoomScan() { }

    public static void register(Path savedIn) {
        folder = savedIn;
        DungeonRooms.need(() -> PaivaPack.config().roomStudy);
        SkyBlock.onLeave(RoomScan::stop);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            DungeonRooms.Room here = PaivaPack.config().roomStudy ? DungeonRooms.here() : null;
            if (here == null || mc.level == null) return;
            if (here != room) start(here);
            if (shape != null) read(mc.level);
        });
    }

    private static void stop() {
        room = null;
        shape = null;
    }

    private static void start(DungeonRooms.Room here) {
        room = here;
        shape = null;
        row = 0;
        cells = DungeonRooms.cells(here);
        if (cells.size() > saved.computeIfAbsent(here.name(), name -> RoomShape.cells(file(name)))) shape = new RoomShape(cells.size());
    }

    private static void read(ClientLevel level) {
        int[] cell = cells.get(row / RoomPrint.SIZE);
        int z = cell[1] - HALF + row % RoomPrint.SIZE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cell[0] - HALF; x < cell[0] + HALF; x++) {
            if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) return; // espera o pedaço chegar
            int[] in = room.inside(pos.set(x, 0, z));
            for (int y = RoomShape.LOW; y <= RoomShape.HIGH; y++) if (level.getBlockState(pos.set(x, y, z)).blocksMotion()) shape.set(in[0], y, in[2]);
        }
        if (++row < cells.size() * RoomPrint.SIZE) return;
        RoomShape done = shape;
        String name = room.name();
        shape = null;
        saved.put(name, done.cells);
        CompletableFuture.runAsync(() -> {
            try {
                done.save(file(name));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a sala {}", name, e);
            }
        });
    }

    private static Path file(String name) { return folder.resolve(name.replaceAll("[^A-Za-z0-9-]", "_") + ".sala"); }

    /** Nulo se o jogador ainda não entrou nela. */
    public static RoomShape load(String name) {
        Path file = file(name);
        if (!Files.exists(file)) return null;
        try {
            return RoomShape.load(file);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler a sala {}", name, e);
            return null; // é lida de novo na próxima visita
        }
    }
}
