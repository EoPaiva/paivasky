package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.HollowsPlace;
import com.exemplo.paivapack.core.HollowsPlace.Quarter;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Procura os lugares nos blocos que o jogo já recebeu, um pedaço por vez. Só na Completa e só para quem ligou.
 * As sequências de blocos são do Odin (BSD-3-Clause), como o Stray (CC0) as escreve para esta versão.
 */
final class HollowsScan {
    private static final int LOW = 202 >> 4;
    private static final int SIDE = (823 >> 4) - LOW + 1;
    private static final int TOP = 170;
    private static final int EVERY = 2;
    /** Sem nenhum pedaço novo, espera isto antes de procurar outra vez. */
    private static final int REST = 20;

    /** @param up de baixo para cima; nulo vale qualquer bloco */
    private record Shape(HollowsPlace place, Quarter quarter, int dx, int dy, int dz, Block... up) { }

    private static final Map<Block, List<Shape>> shapes = new HashMap<>();
    private static final Set<Block> glass = Set.of(Blocks.STAINED_GLASS.magenta(), Blocks.STAINED_GLASS_PANE.magenta());
    private static final BitSet read = new BitSet(SIDE * SIDE);
    private static int wait;

    private HollowsScan() { }

    static boolean on() { return Edition.FULL && PaivaPack.config().hollowsScan; }

    static void register(Config c) {
        Block brick = Blocks.STONE_BRICKS, stairs = Blocks.DARK_OAK_STAIRS, red = Blocks.DYED_TERRACOTTA.red(), air = Blocks.AIR;
        add(HollowsPlace.KING, Quarter.GOBLIN, 1, -1, 2, Blocks.WOOL.red(), stairs, stairs, stairs);
        add(HollowsPlace.QUEEN, Quarter.ANY, 0, 5, 0, Blocks.STONE, Blocks.ACACIA_WOOD, Blocks.ACACIA_WOOD, Blocks.ACACIA_WOOD, Blocks.ACACIA_WOOD, Blocks.CAULDRON);
        add(HollowsPlace.DIVAN, Quarter.MITHRIL, 0, 5, 0, Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.STONE_BRICK_STAIRS, Blocks.CHISELED_STONE_BRICKS);
        add(HollowsPlace.CITY, Quarter.PRECURSOR, 24, 0, -17, brick, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS,
                Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE, stairs);
        add(HollowsPlace.TEMPLE, Quarter.ANY, -45, 47, -18, Blocks.BEDROCK, Blocks.BEDROCK, Blocks.BEDROCK, Blocks.BEDROCK, Blocks.STONE, Blocks.CLAY, Blocks.CLAY, Blocks.CLAY,
                Blocks.OAK_LEAVES, Blocks.OAK_LEAVES, Blocks.DYED_TERRACOTTA.lime(), Blocks.DYED_TERRACOTTA.lime(), Blocks.DYED_TERRACOTTA.green());
        Block[] bal = Collections.nCopies(11, Blocks.BARRIER).toArray(Block[]::new);
        bal[0] = Blocks.LAVA;
        add(HollowsPlace.KHAZAD, Quarter.MAGMA, 0, 1, 0, bal);
        Block[] dock = new Block[28];
        for (int i : new int[] {0, 1, 2, 3, 24, 25, 27}) dock[i] = brick;
        dock[26] = Blocks.FIRE;
        add(HollowsPlace.CORLEONE, Quarter.MITHRIL, 23, 11, 17, dock);
        add(HollowsPlace.CORLEONE, Quarter.MITHRIL, -18, -1, 29, Blocks.SMOOTH_STONE_SLAB, Blocks.POLISHED_ANDESITE, brick, Blocks.POLISHED_GRANITE);
        add(HollowsPlace.GUARDIAN, Quarter.JUNGLE, 0, 0, 0, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_PLANKS, Blocks.GLOWSTONE);
        add(HollowsPlace.GUARDIAN, Quarter.JUNGLE, 0, 0, 0, Blocks.STONE, Blocks.POLISHED_GRANITE, Blocks.JUNGLE_SLAB);
        add(HollowsPlace.XALX, Quarter.GOBLIN, -2, 1, -2, Blocks.STONE, Blocks.COAL_BLOCK, Blocks.FIRE, Blocks.NETHER_QUARTZ_ORE, air, air, air, air, air, air, air);
        add(HollowsPlace.PETE, Quarter.GOBLIN, 0, 0, 0, Blocks.NETHERRACK, Blocks.FIRE, Blocks.IRON_BARS, air, air, air, air, air, air, air);
        add(HollowsPlace.ODAWA, Quarter.JUNGLE, 0, 0, 0, Blocks.JUNGLE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_STAIRS, Blocks.JUNGLE_LOG);
        add(HollowsPlace.DRAGON, Quarter.ANY, 0, -3, 5, Blocks.STONE, red, red, red, Blocks.PLAYER_HEAD, Blocks.WOOL.red());
        add(HollowsPlace.WORM, Quarter.PRECURSOR, 0, 0, 0, Blocks.LAVA, air);
        SkyBlock.onLeave(HollowsScan::restart);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (c.hollowsScan && mc.level != null && mc.player != null && --wait <= 0 && Mining.inHollows()) step(mc.level, mc.player.chunkPosition()); });
    }

    /** Outro lobby: tudo por ler outra vez. */
    static void restart() {
        read.clear();
        wait = 0;
    }

    private static void add(HollowsPlace place, Quarter quarter, int dx, int dy, int dz, Block... up) {
        shapes.computeIfAbsent(up[0], b -> new java.util.ArrayList<>()).add(new Shape(place, quarter, dx, dy, dz, up));
    }

    /** Lê o pedaço mais perto do jogador que ainda não foi lido. */
    private static void step(ClientLevel level, ChunkPos me) {
        int mx = Math.clamp(me.x() - LOW, 0, SIDE - 1), mz = Math.clamp(me.z() - LOW, 0, SIDE - 1);
        wait = EVERY;
        for (int ring = 0; ring < SIDE; ring++) for (int dx = -ring; dx <= ring; dx++) {
            int jump = Math.abs(dx) == ring ? 1 : 2 * ring; // nas pontas a coluna inteira; no meio, só em cima e embaixo
            for (int dz = -ring; dz <= ring; dz += jump) {
                int x = mx + dx, z = mz + dz;
                if (x < 0 || z < 0 || x >= SIDE || z >= SIDE || read.get(x * SIDE + z) || !level.getChunkSource().hasChunk(LOW + x, LOW + z)) continue;
                read.set(x * SIDE + z);
                look(level.getChunk(LOW + x, LOW + z));
                return;
            }
        }
        wait = REST;
    }

    private static void look(LevelChunk chunk) {
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection part = chunk.getSection(i);
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            // A lista de blocos de cada pedaço já diz se vale a pena olhar um por um
            if (bottom + 15 < 0 || bottom > TOP || part.hasOnlyAir() || !part.maybeHas(s -> shapes.containsKey(s.getBlock()) || glass.contains(s.getBlock()))) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                Block block = part.getBlockState(x, y, z).getBlock();
                List<Shape> known = shapes.get(block);
                if (known != null) for (Shape s : known) match(chunk, s, x, bottom + y, z);
                else if (glass.contains(block)) HollowsMap.found(HollowsPlace.GROTTO, chunk.getPos().getMinBlockX() + x + 0.5, bottom + y, chunk.getPos().getMinBlockZ() + z + 0.5);
            }
        }
    }

    private static void match(LevelChunk chunk, Shape s, int x, int y, int z) {
        int wx = chunk.getPos().getMinBlockX() + x, wz = chunk.getPos().getMinBlockZ() + z;
        if (!s.quarter.near(wx, y, wz) || s.place == HollowsPlace.WORM && !worm(wx, y, wz)) return;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 1; i < s.up.length; i++) if (s.up[i] != null && !chunk.getBlockState(at.set(wx, y + i, wz)).is(s.up[i])) return;
        if (!HollowsMap.knows(s.place)) HollowsMap.found(s.place, wx + s.dx + 0.5, y + s.dy, wz + s.dz + 0.5);
    }

    /** Os Worms só aparecem na lava de cima, dentro dos Precursor Remnants. */
    private static boolean worm(int x, int y, int z) { return y > 63 && (x >= 564 && z >= 513 || x >= 513 && z >= 564); }
}
