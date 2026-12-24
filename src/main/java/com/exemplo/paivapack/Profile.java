package com.exemplo.paivapack;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.core.Menus;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Perfil do SkyBlock em uso. O Hypixel avisa no chat ao entrar e ao trocar. */
public final class Profile {
    private static final List<Consumer<String>> listeners = new ArrayList<>();
    private static String id;

    private Profile() { }

    /** Nulo enquanto o Hypixel não disser. */
    public static String id() { return id; }

    /** Avisa antes da troca: {@link #id()} ainda é o perfil antigo. */
    public static void onChange(Consumer<String> listener) { listeners.add(listener); }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !KeyCommands.onHypixel()) return;
            String next = Menus.profileId(Texts.plain(message));
            if (next == null || next.equals(id)) return;
            listeners.forEach(l -> l.accept(next));
            id = next;
        });
    }
}
