package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Um som do mundo que toca igual nos dois ouvidos. A distância continua valendo no volume. */
public interface MonoChannel {
    /** O jogador andou ou a opção mudou: o som volta para o lugar certo. */
    void paivapack$center();

    static boolean on() { return PaivaPack.config() != null && PaivaPack.config().monoSound; }

    /** Um ponto bem na frente, à mesma distância. */
    static float[] ahead(Vec3 at) {
        return new float[] {0, 0, -(float) at.distanceTo(Minecraft.getInstance().getSoundManager().getListenerTransform().position())};
    }
}
