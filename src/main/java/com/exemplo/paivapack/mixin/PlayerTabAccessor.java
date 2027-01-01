package com.exemplo.paivapack.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerTabOverlay.class)
public interface PlayerTabAccessor {
    @Accessor("header") Component paivapack$header();
    @Accessor("footer") Component paivapack$footer();
}
