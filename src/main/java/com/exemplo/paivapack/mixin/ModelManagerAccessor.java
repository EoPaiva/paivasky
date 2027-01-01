package com.exemplo.paivapack.mixin;

import java.util.Map;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Todos os desenhos de item do jogo e dos pacotes; o jogo só deixa pedir um por um. */
@Mixin(ModelManager.class)
public interface ModelManagerAccessor {
    @Accessor("bakedItemStackModels") Map<Identifier, ItemModel> paivapack$items();
}
