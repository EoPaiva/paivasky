package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A lava com a aparência da água. Só a aparência: ela continua sendo lava. */
@Mixin(FluidStateModelSet.class)
abstract class FluidMixin {

    @ModifyVariable(method = "get", at = @At("HEAD"), argsOnly = true)
    private FluidState paivapack$lava(FluidState state) {
        if (!PaivaPack.config().lavaAsWater) return state;
        if (state.getType() == Fluids.LAVA) return Fluids.WATER.defaultFluidState();
        return state.getType() == Fluids.FLOWING_LAVA ? Fluids.FLOWING_WATER.defaultFluidState() : state;
    }
}
