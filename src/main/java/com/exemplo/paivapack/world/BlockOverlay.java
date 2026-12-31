package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.paint.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** O bloco na mira, com a cor do mod no lugar da linha preta fina do jogo. Respeita as paredes. */
public final class BlockOverlay {
    private static final double OUT = 0.003;

    private BlockOverlay() { }

    public static void register() {
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            var state = context.levelState();
            if (!PaivaPack.config().blockOverlay || state.blockOutlineRenderState == null) return;
            BlockPos pos = state.blockOutlineRenderState.pos();
            state.blockOutlineRenderState = null;
            LocalPlayer player = Minecraft.getInstance().player;
            // Agachado com a pá, quem marca o bloco é o Etherwarp
            if (player == null || PaivaPack.config().etherwarp && player.isShiftKeyDown() && SkyBlock.active() && Etherwarp.range(player.getMainHandItem()) > 0) return;
            VoxelShape shape = context.level().getBlockState(pos).getShape(context.level(), pos, CollisionContext.of(player));
            if (shape.isEmpty()) return;
            Draw.block(Kind.BLOCK, shape.toAabbs().stream().map(part -> part.move(pos).inflate(OUT)).toList(), shape.bounds().move(pos).inflate(OUT), Colors.MOON);
        });
    }
}
