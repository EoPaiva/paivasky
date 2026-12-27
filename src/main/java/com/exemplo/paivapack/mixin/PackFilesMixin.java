package com.exemplo.paivapack.mixin;

import com.exemplo.paivapack.inventory.PlainLook;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** O pacote do Hypixel também troca as cores do texto, as dicas e a barra de armadura do jogo inteiro. */
@Mixin(FallbackResourceManager.class)
abstract class PackFilesMixin {
    @Shadow public abstract List<Resource> getResourceStack(Identifier id);

    @ModifyReturnValue(method = "listResources", at = @At("RETURN"))
    private Map<Identifier, Resource> paivapack$plain(Map<Identifier, Resource> found) { return PlainLook.files(found, this::getResourceStack); }
}
