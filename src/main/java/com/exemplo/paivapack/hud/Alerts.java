package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Background;
import com.exemplo.paivapack.performance.Outside;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** Avisos curtos no alto da tela, com som. Só aparecem para o jogador. */
public final class Alerts {
    private record Alert(String text, String detail, int color, long at, long life) {
        boolean big() { return life == LONG; }
    }

    private static final long LIFE = 3500;
    private static final long LONG = 8000;
    private static final long SHORT = 2200;
    private static final long ENTER = 450;
    private static final long LEAVE = 220;
    private static final int MAX = 3;

    private static final List<Alert> alerts = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static String last = "";
    /** A última resposta a algo que o jogador fez. */
    private static Alert answer;

    private Alerts() { }

    public static String last() { return last; }

    /** Se não há nenhum aviso na tela. */
    static boolean none() { return alerts.isEmpty(); }

    public static void show(String text, int color) {
        Outside.call();
        add(text, color, LIFE);
        Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.3F)));
    }

    /** Do tamanho de um título e por mais tempo, para o que não pode passar batido. */
    public static void big(String text, int color) {
        Outside.call();
        add(text, color, LONG);
        Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1)));
    }

    /** Um drop passa rápido, para não cobrir a luta. */
    public static void drop(String text) {
        add(text, Colors.MYTHIC, SHORT);
        Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.6F)));
    }

    /** Completa o aviso de drop que acabou de sair, em vez de dar outro para a mesma coisa. @return se havia um */
    public static boolean join(String name, String end) {
        for (int i = alerts.size() - 1; i >= 0; i--) {
            Alert a = alerts.get(i);
            if (System.currentTimeMillis() - a.at > 1000 || !a.text.equals(name + "!") && !a.text.startsWith(name + " [")) continue;
            last = (a.text.endsWith("!") ? name : a.text) + end;
            alerts.set(i, new Alert(last, a.detail, a.color, a.at, LIFE));
            return true;
        }
        return false;
    }

    /** Com uma linha menor embaixo, que explica, e no lugar do anterior deste tipo, que já não vale. O tom do som diz qual é sem precisar ler. */
    public static void show(String text, String detail, int color, float pitch) {
        Outside.call();
        alerts.removeIf(a -> !a.detail.isEmpty());
        add(text, detail, color, LIFE);
        Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, pitch)));
    }

    /** O que está escrito embaixo do último aviso. */
    public static String detail() { return alerts.isEmpty() ? "" : alerts.getLast().detail; }

    private static void add(String text, int color, long life) { add(text, "", color, life); }

    private static void add(String text, String detail, int color, long life) {
        last = text;
        alerts.removeIf(a -> a.text.equals(text));
        if (alerts.size() >= MAX) alerts.removeFirst();
        alerts.add(new Alert(text, detail, color, System.currentTimeMillis(), life == LONG ? life : Math.round(life * PaivaPack.config().alertTime)));
    }

    /** Sem som, para responder a algo que o próprio jogador fez. */
    public static void quiet(String text) {
        last = text;
        alerts.removeIf(a -> a == answer || a.text.equals(text)); // a resposta nova vale no lugar da anterior
        answer = new Alert(text, "", Colors.WHITE, System.currentTimeMillis(), LIFE);
        alerts.add(answer);
    }

    static void register() {
        SignHelp.register();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "alerts"),
                (g, delta) -> { if (!alerts.isEmpty() && !inMenu()) draw(g); });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen) ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (!alerts.isEmpty()) over(g); });
        });
    }

    private static boolean inMenu() { return Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen; }

    /** Com um baú aberto, o aviso do meio da tela ficaria atrás dele: vai para o alto, por cima de tudo e em um fundo que se lê. */
    private static void over(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        alerts.removeIf(a -> now - a.at > a.life);
        if (!Hud.visible()) return;
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale(Size.ALERTS);
        ink.start(Size.ALERTS);
        Type type = Style.MARK.at(s);
        Type small = Style.BODY.at(s);
        float room = window.getWidth() * 0.86F;
        float y = 10 * s;
        for (Alert a : alerts.reversed()) {
            long age = now - a.at;
            float in = Ease.expoOut(age / (float) ENTER);
            String text = type.fit(a.text, room);
            String detail = small.fit(a.detail, room);
            float wide = Math.max(type.width(text), small.width(detail)) + 40 * s;
            float tall = (detail.isEmpty() ? 38 : 62) * s;
            float top = y - (1 - in) * 10 * s;
            ink.fade(Math.min(in, (a.life - age) / (float) LEAVE));
            ink.round((window.getWidth() - wide) / 2, top, wide, tall, 19 * s, Colors.argb(0.9, Colors.BLACK));
            ink.text(type, text, (window.getWidth() - type.width(text)) / 2, top + 26 * s, Colors.argb(1, a.color));
            if (!detail.isEmpty()) ink.text(small, detail, (window.getWidth() - small.width(detail)) / 2, top + 48 * s, Colors.argb(0.85, Colors.WHITE));
            y += tall + 6 * s;
        }
        ink.show(g);
    }

    private static void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        alerts.removeIf(a -> now - a.at > a.life);
        if (!Hud.visible()) return;
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale(Size.ALERTS);
        ink.start(Size.ALERTS);
        float y = Math.max(window.getHeight() * (float) PaivaPack.config().alertHeight, Math.max(Hud.busy() + 52 * s, ScreenExtras.titleEnd(s) + 50 * s));
        for (int i = alerts.size() - 1; i >= 0; i--) { // o mais novo em cima e maior
            Alert a = alerts.get(i);
            long age = now - a.at;
            float in = Ease.expoOut(age / (float) ENTER);
            float room = window.getWidth() * 0.86F;
            Type type = (i == alerts.size() - 1 ? Style.ALERT : Style.HERO).at(s);
            if (a.big()) { // o maior que cabe entre os painéis dos lados
                type = Style.TITLE.at(1.5F * s);
                float most = window.getWidth() * 0.6F;
                if (type.width(a.text) > most) type = Style.TITLE.at(1.5F * s * most / type.width(a.text));
            } else if (type.width(a.text) > room) type = Style.MARK.at(s);
            String text = type.fit(a.text, room);
            ink.fade(Math.min(in, (a.life - age) / (float) LEAVE));
            ink.shaded(type, text, (window.getWidth() - type.width(text)) / 2, y + (1 - in) * 16 * s, Colors.argb(1, a.color));
            if (!a.detail.isEmpty()) {
                Type small = Style.ROW.at(s);
                ink.shaded(small, a.detail, (window.getWidth() - small.width(a.detail)) / 2, y + (30 + (1 - in) * 16) * s, Colors.argb(0.85, Colors.WHITE));
                y += 32 * s;
            }
            y += (a.big() ? 110 : i == alerts.size() - 1 ? 50 : 42) * s;
        }
        ink.show(g);
    }
}
