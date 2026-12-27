package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Os Ender Nodes do The End. Desde a 0.21 do SkyBlock o node é um bloco de terracota roxa no lugar da End Stone ou da
 * Obsidian: aqui se lê o bloco, e não as partículas, que o Hypixel reduziu e só chegam de perto.
 */
public final class EnderNodes {
    private static final Block NODE = Blocks.DYED_TERRACOTTA.purple();
    private static final Predicate<BlockState> WANTED = s -> s.is(NODE);
    private static final int END_STONE = 0x5FD0E6;
    private static final int OBSIDIAN = 0xD0A6FF;
    /** Até onde se olha, em pedaços do mapa, e quantos por tick: a volta inteira leva uns 5 segundos. */
    private static final int REACH = 10;
    private static final int PER_TICK = 4;
    /** Nodes nascem soltos. Com tantos iguais encostados é enfeite do mapa. */
    private static final int WALL = 3;
    private static final int NEAREST_EVERY = 5;
    /** Quantos dos mais perto passam pelo teste de estar à vista, e onde se olha em cada face. */
    private static final int TESTED = 12;
    private static final double[][] SPOTS = {{0, 0}, {0.4, 0.4}, {-0.4, 0.4}, {0.4, -0.4}, {-0.4, -0.4}};

    private static final List<int[]> order = new ArrayList<>();
    /** Cada node e se dá o que a Obsidian dá. */
    private static final Map<BlockPos, Boolean> nodes = new HashMap<>();
    private static BlockPos nearest;
    private static int turn;

    private EnderNodes() { }

    static void register(Config c) {
        for (int x = -REACH; x <= REACH; x++) for (int z = -REACH; z <= REACH; z++) order.add(new int[] {x, z});
        order.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        SkyBlock.onLeave(EnderNodes::clear);
        BlockChanges.listen(() -> c.enderNodes && EndIsland.here(), (pos, state) -> {
            if (state.is(NODE)) put(Minecraft.getInstance().level, pos);
            else if (nodes.remove(pos) != null && pos.equals(nearest)) nearest = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!c.enderNodes || mc.level == null || mc.player == null || !EndIsland.here()) {
                if (!nodes.isEmpty()) clear();
                return;
            }
            for (int i = 0; i < PER_TICK; i++) {
                int[] o = order.get(turn);
                turn = (turn + 1) % order.size();
                scan(mc.level, mc.player.chunkPosition().x() + o[0], mc.player.chunkPosition().z() + o[1]);
            }
            // O próprio jogador quebrou: some antes de o servidor responder
            nodes.keySet().removeIf(p -> !mc.level.getBlockState(p).is(NODE));
            if (mc.player.tickCount % NEAREST_EVERY == 0 || nearest != null && !nodes.containsKey(nearest)) nearest = choose(mc);
        });
        WorldDrawing.add(camera -> { if (c.enderNodes && !nodes.isEmpty() && EndIsland.here()) draw(c, camera); });
    }

    static boolean esp() { return Edition.FULL && PaivaPack.config().enderNodeEsp; }

    /** Quantos são conhecidos agora, para o teste. */
    public static int count() { return nodes.size(); }

    /** O que leva o nome, para o teste. */
    public static BlockPos nearest() { return nearest; }

    private static void clear() {
        nodes.clear();
        nearest = null;
        turn = 0;
    }

    // ---- leitura

    private static void scan(ClientLevel level, int cx, int cz) {
        nodes.keySet().removeIf(p -> p.getX() >> 4 == cx && p.getZ() >> 4 == cz);
        if (!(level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) return;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            // A lista de blocos de cada pedaço já diz se vale a pena olhar um por um
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(WANTED)) continue;
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int n = 0; n < 4096; n++) {
                if (WANTED.test(sections[i].getBlockState(n & 15, n >> 8, n >> 4 & 15))) put(level, new BlockPos((cx << 4) + (n & 15), bottom + (n >> 8), (cz << 4) + (n >> 4 & 15)));
            }
        }
    }

    private static void put(ClientLevel level, BlockPos pos) {
        int same = -1, obsidian = 0, stone = 0; // o próprio bloco também passa pela conta
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState s = level.getBlockState(p);
            if (s.is(NODE)) same++;
            else if (s.is(Blocks.OBSIDIAN)) obsidian++;
            else if (s.is(Blocks.END_STONE)) stone++;
        }
        if (same < WALL) nodes.put(pos, obsidian > stone);
    }

    private static BlockPos choose(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition();
        List<BlockPos> near = new ArrayList<>(nodes.keySet());
        near.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(eye)));
        for (BlockPos p : near.subList(0, Math.min(TESTED, near.size()))) if (esp() || seen(mc, eye, p)) return p;
        return null;
    }

    /** Basta ver um pedaço de uma das faces viradas para o jogador. */
    private static boolean seen(Minecraft mc, Vec3 eye, BlockPos pos) {
        Vec3 middle = Vec3.atCenterOf(pos);
        for (Direction d : Direction.values()) {
            Vec3 out = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
            Vec3 face = middle.add(out.scale(0.5));
            if (eye.subtract(face).dot(out) <= 0) continue;
            for (double[] s : SPOTS) {
                Vec3 spot = face.subtract(out.scale(0.05)).add(d.getStepX() == 0 ? s[0] : 0, d.getStepY() != 0 ? 0 : d.getStepX() == 0 ? s[1] : s[0], d.getStepZ() == 0 ? s[1] : 0);
                var hit = mc.level.clip(new ClipContext(eye, spot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos)) return true;
            }
        }
        return false;
    }

    // ---- desenho

    private static void draw(Config c, Vec3 camera) {
        boolean esp = esp();
        nodes.forEach((pos, obsidian) -> {
            // De longe o contorno precisa de mais folga para não piscar dentro do bloco
            AABB box = new AABB(pos).inflate(0.01 + Math.sqrt(pos.distToCenterSqr(camera)) * 0.0004);
            int color = obsidian ? OBSIDIAN : END_STONE;
            if (esp) Draw.through(Kind.NODE, box, color);
            else Draw.visible(Kind.NODE, box, color);
        });
        Boolean kind = nearest == null ? null : nodes.get(nearest);
        if (kind == null) return;
        int color = kind ? OBSIDIAN : END_STONE;
        Vec3 middle = Vec3.atCenterOf(nearest);
        Draw.name(Kind.NODE, middle.add(0, 0.9, 0), kind ? t("Node de Obsidian", "Obsidian node") : t("Node de End Stone", "End Stone node"), color, false);
        if (!c.enderNodeLine) return;
        Vec3 aim = camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5));
        if (esp) Draw.line(Kind.OTHER_LINE, aim, middle, color, 2.5F);
        else Draw.sight(Kind.OTHER_LINE, aim, middle.add(0, 0.5, 0), color, 1);
    }
}
