package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.SkyBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Team;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Uma linha a mais no placar do jogo, e as linhas dele em português. */
@Mixin(Hud.class)
abstract class SidebarMixin {
    @ModifyExpressionValue(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/scores/Scoreboard;listPlayerScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;"))
    private Collection<PlayerScoreEntry> paivapack$soulflow(Collection<PlayerScoreEntry> lines) { return SkyBlock.sidebar(lines); }

    /** Aqui a linha já está escolhida, e o jogo junta os pedaços que o servidor mandou no time. */
    @WrapOperation(method = "lambda$displayScoreboardSidebar$1", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/scores/PlayerTeam;formatNameForTeam(Lnet/minecraft/world/scores/Team;Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent paivapack$portuguese(Team team, Component name, Operation<MutableComponent> original) { return GameText.line(team, original.call(team, name)); }
}
