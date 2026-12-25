package com.exemplo.paivapack.world;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Travel;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** Vê para onde o jogador foi por comando. Um lugar só conta quando ele chega lá. */
public final class Traveler {
    private static final int PATIENCE = 200;
    private static final double JUMP = 8;
    private static String going;
    private static int left;
    private static ClientLevel level;
    private static Vec3 last;

    private Traveler() { }

    public static Travel travel() { return new Travel(Notes.book()); }

    public static void register() {
        ClientSendMessageEvents.COMMAND.register(command -> {
            if (!PaivaPack.config().travelMenu || !KeyCommands.onHypixel()) return;
            String target = Travel.target(command);
            if (target == null) return;
            Minecraft mc = Minecraft.getInstance();
            going = target;
            left = PATIENCE;
            level = mc.level;
            last = null;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (going == null || overlay) return;
            String text = Texts.plain(message);
            if (text.equals("You haven't unlocked this fast travel destination!")) travel().refused(going);
            else if (!text.startsWith("Unknown destination!")) return;
            going = null;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (going != null) follow(mc); });
    }

    private static void follow(Minecraft mc) {
        if (mc.player == null) return; // entre um servidor e outro
        Vec3 now = mc.player.position();
        if (mc.level != level || last != null && now.distanceTo(last) > JUMP) {
            travel().arrived(going);
            going = null;
        } else if (--left <= 0) going = null;
        last = now;
        if (going == null) level = null;
    }
}
