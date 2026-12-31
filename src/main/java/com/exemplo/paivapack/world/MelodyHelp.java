package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Melody;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

/** O Melody demora mais que os outros terminais: conta ao grupo como vai o meu e mostra o dos outros. */
final class MelodyHelp {
    private static final long LIFE = 4000;
    private static Melody.Said said;
    private static long at;
    private static Object menu;
    private static int told;

    private MelodyHelp() { }

    static void register(Config c) {
        SkyBlock.onLeave(() -> said = null);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !c.melodyShow || !Dungeon.boss('7')) return;
            Melody.Said now = Melody.read(Texts.plain(message), Minecraft.getInstance().getUser().getName());
            if (now == null) return;
            said = now;
            at = System.currentTimeMillis();
        });
        Countdown.source(() -> {
            if (said == null || System.currentTimeMillis() - at > LIFE) return null;
            return new Countdown.Beat(t("Melody de ", "Melody: ") + said.who(), said.done() + "/" + said.all(), Colors.WHITE, (float) said.done() / said.all());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!c.melodyTell || !Dungeon.boss('7') || !(mc.gui.screen() instanceof ContainerScreen chest) || !Texts.plain(chest.getTitle()).strip().equals(Melody.TITLE)) {
                menu = null;
                return;
            }
            if (menu == null) told = -1; // o servidor troca de menu durante o terminal, sem fechar a tela
            menu = chest;
            Set<Integer> green = new HashSet<>();
            for (Slot s : chest.getMenu().slots) if (s.getItem().is(Items.DYED_TERRACOTTA.lime())) green.add(s.index);
            int done = Melody.done(green);
            if (done <= told) return;
            told = done;
            KeyCommands.send(Brand.party("Melody " + done + "/" + Melody.ALL));
        });
    }
}
