package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.SkyBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Collection;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Uma linha a mais no placar do jogo. */
@Mixin(Hud.class)
abstract class SidebarMixin {
    @ModifyExpressionValue(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/scores/Scoreboard;listPlayerScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;"))
    private Collection<PlayerScoreEntry> paivapack$soulflow(Collection<PlayerScoreEntry> lines) { return SkyBlock.sidebar(lines); }
}
