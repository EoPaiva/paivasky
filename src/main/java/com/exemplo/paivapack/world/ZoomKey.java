package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Zoom;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** A tecla do zoom: segura para aproximar, e a roda do mouse escolhe quanto. */
public final class ZoomKey {
    private static final Zoom zoom = new Zoom();
    private static KeyMapping key;
    private static boolean turned;

    private ZoomKey() { }

    public static void register(KeyMapping.Category category) {
        key = Keys.add("zoom", InputConstants.KEY_C, category);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> keep());
    }

    private static boolean held() { return key != null && key.isDown() && PaivaPack.config().zoom && Minecraft.getInstance().gui.screen() == null; }

    /** O campo de visão deste quadro. */
    public static float angle(float degrees) {
        boolean held = held();
        if (!held) keep();
        return (float) Zoom.angle(degrees, zoom.step(held, PaivaPack.config().zoomTimes, System.currentTimeMillis()));
    }

    /** De perto, a mão tem que andar menos para o mesmo movimento do mouse. */
    public static double turn(double by) { return by / zoom.shown(); }

    /** Verdadeiro se a roda é do zoom, e não da barra de itens. */
    public static boolean wheel(double turns) {
        if (turns == 0 || !held()) return false;
        PaivaPack.config().zoomTimes = Zoom.wheel(PaivaPack.config().zoomTimes, Math.signum(turns));
        turned = true;
        return true;
    }

    private static void keep() {
        if (turned) PaivaPack.config().save();
        turned = false;
    }
}
