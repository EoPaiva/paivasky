package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DoorBlocks;
import com.exemplo.paivapack.core.Edition;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Portas da dungeon e pilares do Storm desenhados como vidro. O bloco do jogo não muda, só o desenho. Ideia do NoammAddons (GPL-3.0). */
public final class Glass {
    private static final int DOORS = 1;
    private static final int PILLARS = 2;
    /** Lido pelas linhas que montam o desenho do mundo. */
    private static volatile int what;

    private Glass() { }

    static void register() {
        if (!Edition.FULL) return;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Config c = PaivaPack.config();
            int now = mc.level == null || !SkyBlock.inDungeon() ? 0 : c.glassPillars && Dungeon.boss('7') ? PILLARS : c.glassDoors && !Dungeon.run.inBoss() ? DOORS : 0;
            if (now == what) return;
            int before = what;
            what = now;
            if (mc.level != null) redraw(mc, before | now);
        });
    }

    /** O que já estava desenhado precisa ser refeito uma vez. */
    private static void redraw(Minecraft mc, int which) {
        if ((which & DOORS) != 0) mc.levelExtractor.setBlocksDirty(-200, 69, -200, -10, 72, -10);
        if ((which & PILLARS) != 0) mc.levelExtractor.setBlocksDirty(43, 169, 38, 103, 206, 68);
    }

    /** Chamado para cada bloco desenhado: desligado, custa uma comparação. */
    public static BlockState of(int x, int y, int z, BlockState state) {
        int now = what;
        if (!Edition.FULL || now == 0 || state.isAir()) return state;
        Block to = null;
        if (now == DOORS) {
            if (DoorBlocks.door(x, y, z)) {
                if (state.is(Blocks.COAL_BLOCK)) to = Blocks.STAINED_GLASS.gray();
                else if (state.is(Blocks.DYED_TERRACOTTA.red())) to = Blocks.STAINED_GLASS.red();
                else if (state.is(Blocks.INFESTED_CHISELED_STONE_BRICKS)) to = Blocks.STAINED_GLASS.lime();
            }
        } else if (state.is(Blocks.DIORITE) || state.is(Blocks.POLISHED_DIORITE)) {
            to = switch (DoorBlocks.pillar(x, y, z)) {
                case 0 -> Blocks.STAINED_GLASS.lime();
                case 1 -> Blocks.STAINED_GLASS.yellow();
                case 2 -> Blocks.STAINED_GLASS.purple();
                case 3 -> Blocks.STAINED_GLASS.red();
                default -> null;
            };
        }
        return to == null ? state : to.defaultBlockState();
    }
}
