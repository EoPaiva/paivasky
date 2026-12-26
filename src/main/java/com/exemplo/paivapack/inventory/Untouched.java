package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;

/** Menus que o mod deixa como o Hypixel mandou, porque outros mods leem o que está neles. */
public final class Untouched {
    private static final String MOUNTAIN = "Heart of the Mountain";
    /** As duas respostas juntas: o brilho dos itens pode ser perguntado fora da linha do jogo. */
    private record Seen(Screen screen, boolean bare) { }

    private static volatile Seen last = new Seen(null, false);

    private Untouched() { }

    public static boolean is(Screen screen) {
        Seen now = last;
        if (screen != now.screen) { // é perguntado para cada item desenhado
            now = new Seen(screen, screen instanceof ContainerScreen chest && Texts.plain(chest.getTitle()).strip().equals(MOUNTAIN));
            last = now;
        }
        return now.bare;
    }

    /** Se um deles está aberto agora. */
    public static boolean open() { return is(Minecraft.getInstance().gui.screen()); }
}
