package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Outra tecla para o que largar o item faz na dungeon: sozinha usa a ultimate, com Ctrl a habilidade. Um aperto, um uso. */
public final class ClassKeys {
    private ClassKeys() { }

    public static void register(KeyMapping.Category category) {
        KeyMapping ultimate = Keys.add("ultimate", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping ability = Keys.add("habilidade", InputConstants.UNKNOWN.getValue(), category);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (ultimate.consumeClick()) use(mc, false);
            while (ability.consumeClick()) use(mc, true);
        });
    }

    /** Fora de uma corrida a mesma tecla jogaria o item no chão. */
    private static void use(Minecraft mc, boolean all) {
        if (PaivaPack.config().classKeys && mc.player != null && SkyBlock.inDungeon() && Dungeon.run.running()) mc.player.drop(all);
    }
}
