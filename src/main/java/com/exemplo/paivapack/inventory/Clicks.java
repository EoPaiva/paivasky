package com.exemplo.paivapack.inventory;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Cliques que são do mod. O Minecraft não pode ver nem o aperto nem o soltar: ao soltar ele larga o item da mão. */
final class Clicks {
    private Clicks() { }

    static void handle(Screen screen, Predicate<MouseButtonEvent> used) {
        boolean[] mine = {false};
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            mine[0] = used.test(event);
            return !mine[0];
        });
        ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
            boolean ignore = mine[0];
            mine[0] = false;
            return !ignore;
        });
    }
}
