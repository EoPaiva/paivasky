package com.exemplo.paivapack.world;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** As batidas do servidor, que param quando ele trava. O Hypixel manda um ping em cada uma; sem pings valem as do jogo. */
public final class ServerClock {
    private static long now;
    private static boolean pinged;
    private static int last;
    private static int same;

    private ServerClock() { }

    static void register() {
        SkyBlock.onLeave(() -> pinged = false);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!pinged && mc.level != null) now++; });
    }

    /** @param id o mesmo número duas vezes seguidas é a mesma batida; muitas vezes, é um servidor que não numera */
    public static void ping(int id) {
        same = pinged && id == last ? same + 1 : 0;
        if (same > 0 && same < 4) return;
        last = id;
        pinged = true;
        now++;
    }

    static long now() { return now; }
}
