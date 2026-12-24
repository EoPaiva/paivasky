package com.exemplo.paivapack.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** As batidas do servidor, que param quando ele trava. O Hypixel manda um ping em cada uma; sem pings valem as do jogo. */
public final class ServerClock {
    private static long now;
    private static boolean pinged;

    private ServerClock() { }

    static void register() {
        SkyBlock.onLeave(() -> pinged = false);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!pinged && mc.level != null) now++; });
    }

    public static void ping() {
        pinged = true;
        now++;
    }

    static long now() { return now; }
}
