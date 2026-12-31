package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.Guide;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/** Junta o que se sabe da corrida e guarda qual navegação vale neste tick. */
public final class Guides {
    private static int ticks;
    private static int at = -1;
    private static DungeonRooms.Room room;
    private static boolean opened;
    private static Guide now = Guide.NONE;

    private Guides() { }

    static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(mc -> ticks++);
        SkyBlock.onLeave(() -> {
            at = -1;
            room = null;
            now = Guide.NONE;
        });
    }

    /** A conta é feita uma vez por tick, e de novo se o jogador trocou de sala ou o sangue abriu no meio dele. */
    public static Guide now() {
        if (!SkyBlock.inDungeon()) return Guide.NONE;
        if (at == ticks && room == DungeonRooms.here() && opened == BloodRush.opened()) return now;
        at = ticks;
        room = DungeonRooms.here();
        opened = BloodRush.opened();
        Config c = PaivaPack.config();
        return now = Guide.of(new Guide.Now(true, Dungeon.run.inBoss(), c.bloodRusher, opened, BloodRush.clearing(), c.secretRoute || c.allSecrets, c.routeAfterClear, room(room), DungeonRoute.done(),
                c.doorRoute && DungeonDoors.held()));
    }

    static boolean is(Guide g) { return now() == g; }

    /** Sem o mapa não dá para saber se ela está limpa: vale como por limpar. */
    private static Guide.Room room(DungeonRooms.Room here) {
        var player = Minecraft.getInstance().player;
        if (here == null || player == null) return Guide.Room.UNKNOWN;
        DungeonGrid.Cell c = DungeonGrid.cell(player.getX(), player.getZ());
        return DungeonMap.cleared(c.col(), c.row()) ? Guide.Room.CLEAN : Guide.Room.DIRTY;
    }
}
