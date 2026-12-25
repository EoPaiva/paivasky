package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.performance.Startup;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.BackendCreationException;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No modo padrão o jogo usa o OpenGL e testa o Vulkan só para anotar o resultado. Se o OpenGL falhar, ele ainda tenta o Vulkan. */
@Mixin(Minecraft.class)
abstract class VulkanCheckMixin {

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vulkan/VulkanBackend;checkBackendAvailable()Lcom/mojang/blaze3d/systems/BackendCreationException;"), require = 0)
    private BackendCreationException paivapack$skip(Operation<BackendCreationException> check) { return Startup.fast() ? null : check.call(); }
}
