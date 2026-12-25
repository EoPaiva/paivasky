package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.AwayText;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Com o jogador em outra janela, o botão do jogo na barra do sistema pisca quando algo precisa dele. */
public final class Outside {
    private static final long AGAIN = 5000;
    private static long last;
    private static int calls;

    private Outside() { }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active() && AwayText.needsYou(Texts.plain(message))) call();
        });
    }

    /** Não faz nada com o jogo na frente. */
    public static void call() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (!PaivaPack.config().outsideCall || mc.isWindowActive() || now - last < AGAIN) return;
        last = now;
        calls++;
        GLFW.glfwRequestWindowAttention(mc.getWindow().handle());
    }

    /** Quantas vezes chamou desde que o jogo abriu. */
    public static int calls() { return calls; }
}
