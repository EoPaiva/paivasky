package com.exemplo.paivapack;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** Teclas que aparecem nos controles do Minecraft. */
public final class Keys {
    private Keys() { }

    public static KeyMapping add(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.paivapack." + name, InputConstants.Type.KEYSYM, key, category));
    }
}
