package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O que dá para colher por perto: Lushlilac, Sea Lumies, Ruby Veilshroom e colmeias cheias. Olha um pedaço do mapa por tick,
 * e só abre os pedaços que têm uma dessas plantas.
 */
final class Plants {
    private static final int CHUNKS = 2;
    private static final int SIDE = CHUNKS * 2 + 1;
    private static final int LUMIES = 3;
    private static final int MOST = 80;
    private static final double SHOWN = 32;
    private static final Predicate<BlockState> GALATEA = s -> s.is(Blocks.FLOWERING_AZALEA) || s.is(Blocks.SEA_PICKLE) && s.getValue(SeaPickleBlock.PICKLES) >= LUMIES;
    private static final Predicate<BlockState> TORRHUS = s -> s.is(Blocks.CRIMSON_FUNGUS) || s.is(Blocks.BEE_NEST) && s.getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS;
    /** Achados de cada chunk da volta. */
    private static final Map<Integer, Map<BlockPos, Integer>> found = new HashMap<>();
    private static int turn;

    private Plants() { }

    static void register(Config c) {
        SkyBlock.onLeave(found::clear);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!c.forestPlants || mc.level == null || mc.player == null) return;
            Predicate<BlockState> wanted = Forest.galatea() ? GALATEA : Forest.torrhus() ? TORRHUS : null;
            if (wanted == null) {
                if (!found.isEmpty()) found.clear();
                return;
            }
            turn = (turn + 1) % (SIDE * SIDE);
            found.put(turn, scan(mc, turn % SIDE - CHUNKS, turn / SIDE - CHUNKS, wanted));
        });
        WorldDrawing.add(camera -> {
            if (!c.forestPlants) return;
            for (Map<BlockPos, Integer> some : found.values()) {
                for (var e : some.entrySet()) {
                    Vec3 at = Vec3.atCenterOf(e.getKey());
                    if (at.distanceTo(camera) < SHOWN) Draw.visible(new AABB(e.getKey()).deflate(0.05), e.getValue());
                }
            }
        });
    }

    private static Map<BlockPos, Integer> scan(Minecraft mc, int dx, int dz, Predicate<BlockState> wanted) {
        int cx = (mc.player.blockPosition().getX() >> 4) + dx;
        int cz = (mc.player.blockPosition().getZ() >> 4) + dz;
        if (!(mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) return Map.of();
        Map<BlockPos, Integer> all = new HashMap<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(wanted)) continue;
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int n = 0; n < 4096 && all.size() < MOST; n++) {
                BlockState state = sections[i].getBlockState(n & 15, n >> 8, n >> 4 & 15);
                if (!wanted.test(state)) continue;
                BlockPos at = new BlockPos((cx << 4) + (n & 15), bottom + (n >> 8), (cz << 4) + (n >> 4 & 15));
                // As colmeias das árvores protegidas ficam penduradas em uma cerca e não dão nada
                if (state.is(Blocks.BEE_NEST) && mc.level.getBlockState(at.above()).is(Blocks.BIRCH_FENCE)) continue;
                all.put(at, state.is(Blocks.SEA_PICKLE) ? 0x9BE8E0 : state.is(Blocks.BEE_NEST) ? 0xFFD58A : Colors.MYTHIC);
            }
        }
        return all;
    }

    static int count() { return found.values().stream().mapToInt(Map::size).sum(); }
}
