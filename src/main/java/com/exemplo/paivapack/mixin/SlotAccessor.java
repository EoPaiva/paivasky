package com.exemplo.paivapack.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Onde um espaço aparece na tela. Só o desenho e o mouse usam isto; o servidor conhece o espaço pelo número. */
@Mixin(Slot.class)
public interface SlotAccessor {
    @Mutable @Accessor("x") void paivapack$x(int x);
    @Mutable @Accessor("y") void paivapack$y(int y);
}
