package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Listeners;
import java.util.function.Consumer;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;

/** Os sons que o servidor manda, para quem precisa ouvir. */
public final class Sounds {
    private static final Listeners<ClientboundSoundPacket> listeners = new Listeners<>("os sons");

    private Sounds() { }

    public static void listen(Consumer<ClientboundSoundPacket> listener) { listeners.add(listener); }

    public static void heard(ClientboundSoundPacket packet) {
        if (SkyBlock.active()) listeners.send(packet);
    }

    static String name(ClientboundSoundPacket packet) { return packet.getSound().value().location().getPath(); }
}
