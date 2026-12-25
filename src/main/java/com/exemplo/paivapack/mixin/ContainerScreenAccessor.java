package com.exemplo.paivapack.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("hoveredSlot") Slot paivapack$hovered();
    @Accessor("leftPos") int paivapack$left();
    @Accessor("topPos") int paivapack$top();
    @Accessor("imageWidth") int paivapack$width();
    @Accessor("imageHeight") int paivapack$height();
    @Invoker("slotClicked") void paivapack$click(Slot slot, int id, int button, ContainerInput input);
}
