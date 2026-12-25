package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.ItemNames;
import com.exemplo.paivapack.inventory.Mousemat;
import com.exemplo.paivapack.inventory.RarityBack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HotbarMixin {
    @Shadow private ItemStack lastToolHighlight;

    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void paivapack$rarity(GuiGraphicsExtractor g, int x, int y, DeltaTracker delta, Player player, ItemStack item, int seed,
                                  CallbackInfo ci) {
        RarityBack.draw(g, item, x, y);
    }

    /** Depois do item, para o desenho dele não cobrir a linha. */
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void paivapack$mousemat(GuiGraphicsExtractor g, int x, int y, DeltaTracker delta, Player player, ItemStack item, int seed,
                                    CallbackInfo ci) {
        Mousemat.draw(g, item, x, y);
    }

    /** O nome que aparece ao trocar de item na mão. */
    @ModifyExpressionValue(method = "extractSelectedItemName", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    private Component paivapack$renamed(Component original) {
        Component mine = ItemNames.of(lastToolHighlight);
        return mine == null ? original : mine;
    }
}
