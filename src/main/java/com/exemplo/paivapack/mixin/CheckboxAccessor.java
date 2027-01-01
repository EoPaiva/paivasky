package com.exemplo.paivapack.mixin;

import net.minecraft.client.gui.components.Checkbox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Marca a caixa sem contar como um clique da pessoa. */
@Mixin(Checkbox.class)
public interface CheckboxAccessor {
    @Accessor("selected") void paivapack$selected(boolean on);
}
