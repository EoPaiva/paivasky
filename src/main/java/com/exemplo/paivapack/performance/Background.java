package com.exemplo.paivapack.performance;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** O jogo gasta menos e fala mais baixo enquanto o jogador está em outra janela. */
public final class Background {
    /** Com menos que isto o jogo não consegue acompanhar o relógio do servidor. */
    private static final int LEAST = 4;
    private static final float QUIET = 0.2F;
    /** Os avisos do mod, que ficam no volume normal: é longe da tela que eles mais servem. */
    private static final Set<SoundInstance> alerts = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean quiet;

    private Background() { }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean now = PaivaPack.config().quietBackground && !mc.isWindowActive();
            if (now == quiet) return;
            quiet = now;
            mc.getSoundManager().refreshCategoryVolume(SoundSource.MASTER); // o que já está tocando também muda
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"fpsfundo", "bgfps"}) {
                dispatcher.register(ClientCommands.literal(name).then(ClientCommands.argument("fps", IntegerArgumentType.integer(LEAST, 60)).executes(c -> {
                    Config all = PaivaPack.config();
                    all.saveInBackground = true;
                    all.backgroundFps = IntegerArgumentType.getInteger(c, "fps");
                    all.save();
                    Offer.say(t("Fora do jogo: ", "In background: ") + all.backgroundFps + " FPS.", Colors.WHITE);
                    return 1;
                })));
            }
        });
    }

    /** Só com o jogador já no mundo: carregando, cada quadro a menos por segundo atrasa a entrada. */
    public static int limitFps(int limit) {
        Minecraft mc = Minecraft.getInstance();
        if (!PaivaPack.config().saveInBackground || mc.isWindowActive() || mc.player == null || mc.gui.overlay() != null
                || mc.gui.screen() instanceof LevelLoadingScreen) return limit;
        return Math.min(limit, mc.getWindow().isIconified() ? LEAST : PaivaPack.config().backgroundFps);
    }

    /** Um som que sai no volume normal mesmo fora do jogo. */
    public static SoundInstance loud(SoundInstance sound) {
        alerts.add(sound);
        return sound;
    }

    public static float volume(SoundInstance sound, float volume) { return quiet && !alerts.contains(sound) ? volume * QUIET : volume; }
}
