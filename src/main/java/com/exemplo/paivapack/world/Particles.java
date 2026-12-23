package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Listeners;
import java.util.function.Consumer;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;

/** Avisa quem precisa das partículas que o servidor manda, mesmo com elas desligadas no vídeo. */
public final class Particles {
    private static final Listeners<ClientboundLevelParticlesPacket> listeners = new Listeners<>("as partículas");

    private Particles() { }

    static void listen(Consumer<ClientboundLevelParticlesPacket> listener) { listeners.add(listener); }

    public static void seen(ClientboundLevelParticlesPacket packet) {
        if (SkyBlock.active()) listeners.send(packet);
    }
}
