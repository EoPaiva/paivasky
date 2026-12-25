package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.hud.DebugPanel;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** O jogo escolhe e escreve as linhas do F3; o pacote desenha. Os gráficos continuam sendo os do jogo. */
@Mixin(DebugScreenOverlay.class)
abstract class DebugOverlayMixin {
    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntry;display(Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
    private boolean paivapack$due(DebugScreenEntry entry, DebugScreenDisplayer to, Level level, LevelChunk client, LevelChunk server) { return !DebugPanel.on() || DebugPanel.due(); }

    @WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;extractLines(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;Z)V"))
    private boolean paivapack$lines(DebugScreenOverlay self, GuiGraphicsExtractor g, List<String> lines, boolean left) {
        if (!DebugPanel.on()) return true;
        DebugPanel.lines(g, lines, left);
        return false;
    }
}
