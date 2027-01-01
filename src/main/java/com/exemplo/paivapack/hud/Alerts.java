package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.OwnSounds;
import com.exemplo.paivapack.core.OwnSound;
import com.exemplo.paivapack.core.AlertSong;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SafariStyle;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Background;
import com.exemplo.paivapack.performance.Outside;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Avisos curtos no alto da tela, com som. Só aparecem para o jogador. */
public final class Alerts {
    private record Alert(String text, String detail, int color, long at, long life, boolean bar) {
        Alert(String text, String detail, int color, long at, long life) { this(text, detail, color, at, life, false); }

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
        if (!OwnSounds.drop()) Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.6F)));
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

    /** Só o texto: o som é o que o jogador escolheu para o limite de criaturas. */
    public static void cap(String text, int color) {
        Outside.call();
        add(text, color, LIFE);
        OwnSounds.play(OwnSound.CAP);
    }

    /** Com uma linha menor embaixo, que explica, e no lugar do anterior deste tipo, que já não vale. O tom do som diz qual é sem precisar ler. */
    public static void show(String text, String detail, int color, float pitch) {
        Outside.call();
        alerts.removeIf(a -> !a.detail.isEmpty());
        add(text, detail, color, LIFE);
        if (pitch > 0) Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, pitch)));
    }

    /** Um aviso do Safari, do jeito que o jogador escolheu para ele. @param tint a cor de fábrica quando ela depende do bioma */
    public static void safari(Notice what, String detail, int tint, Map<String, String> words) {
        SafariStyle style = PaivaPack.config().safariStyle;
        SafariStyle.Look look = style.look(what);
        if (look.off) return;
        Outside.call();
        if (style.mode(what) != SafariStyle.SOUND) {
            String text = style.text(what, words);
            last = text;
            alerts.removeIf(a -> a.text.equals(text));
            if (alerts.size() >= MAX) alerts.removeFirst();
            alerts.add(new Alert(text, detail, look.color >= 0 ? look.color : what.color >= 0 ? what.color : tint, System.currentTimeMillis(), Math.round(look.seconds * 1000 * PaivaPack.config().alertTime), style.bars));
        }
        float volume = style.volume(what) / 100F;
        if (style.mode(what) == SafariStyle.SILENT || volume == 0) return;
        // Quem escolheu um som só para este aviso fica com ele
        if ((what == Notice.MEDAL || what == Notice.TICKET) && look.sound.isEmpty() && OwnSounds.medal()) return;
        play(style.sound(what), (float) style.pitch(what), volume);
    }

    /** As notas de uma melodia que ainda vão tocar. */
    private record Coming(long at, String sound, float pitch, float volume) { }

    private static final List<Coming> coming = new ArrayList<>();
    private static final long TICK = 50;

    /** Um som do jogo, ou uma das melodias. */
    public static void play(String sound, float pitch, float volume) {
        List<AlertSong.Note> notes = AlertSong.notes(sound);
        if (notes.isEmpty()) {
            one(sound, pitch, volume);
            return;
        }
        long now = System.currentTimeMillis();
        for (AlertSong.Note n : notes) coming.add(new Coming(now + n.tick() * TICK, "block.note_block." + n.sound(), n.pitch() * pitch, volume));
    }

    private static void one(String sound, float pitch, float volume) {
        Identifier id = Identifier.tryParse(sound);
        if (id != null) Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id), pitch, volume)));
    }

    private static void sing() {
        if (coming.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Coming n : List.copyOf(coming)) if (now >= n.at) {
            coming.remove(n);
            one(n.sound, n.pitch, n.volume);
        }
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
        FeastShow.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> sing());
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "alerts"),
                (g, delta) -> { if (!alerts.isEmpty() && !inMenu()) draw(g); });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (covers(screen)) ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (!alerts.isEmpty()) over(g); });
        });
    }

    private static boolean inMenu() { return covers(Minecraft.getInstance().gui.screen()); }

    /** As telas que ficam por cima do aviso. A do Safari mostra a prévia de cada um. */
    private static boolean covers(Object screen) { return screen instanceof AbstractContainerScreen || screen instanceof com.exemplo.paivapack.ui.SafariScreen; }

    /** Com um baú aberto, o aviso do meio da tela ficaria atrás dele: vai para o alto, por cima de tudo e em um fundo que se lê. */
    private static void over(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        alerts.removeIf(a -> now - a.at > a.life);
        if (!Hud.visible()) return;
        var window = Minecraft.getInstance().getWindow();
        MarkStyle look = PaivaPack.config().mark(Kind.ALERT);
        float s = Ink.scale(Size.ALERTS) * (float) look.letters;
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
            ink.fade((float) look.line * Math.clamp(Math.min(in, (a.life - age) / (float) LEAVE), 0, 1));
            Kit.sheet(ink, (window.getWidth() - wide) / 2, top, wide, tall, 19 * s, 0.9);
            ink.text(type, text, (window.getWidth() - type.width(text)) / 2, top + 26 * s, Colors.argb(1, look.color(a.color)));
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
        MarkStyle look = PaivaPack.config().mark(Kind.ALERT);
        float s = Ink.scale(Size.ALERTS) * (float) look.letters;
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
            ink.fade((float) look.line * Math.clamp(Math.min(in, (a.life - age) / (float) LEAVE), 0, 1));
            ink.shaded(type, text, (window.getWidth() - type.width(text)) / 2, y + (1 - in) * 16 * s, Colors.argb(1, look.color(a.color)));
            if (!a.detail.isEmpty()) {
                Type small = Style.ROW.at(s);
                ink.shaded(small, a.detail, (window.getWidth() - small.width(a.detail)) / 2, y + (30 + (1 - in) * 16) * s, Colors.argb(0.85, Colors.WHITE));
                y += 32 * s;
            }
            if (a.bar) {
                float line = Math.min(room, Math.max(90 * s, type.width(text) * 0.6F));
                float full = line * Math.clamp(1 - age / (float) a.life, 0, 1), base = y + 10 * s;
                ink.rect((window.getWidth() - line) / 2, base, line, Math.max(1, Math.round(2 * s * (float) look.width)), Colors.argb(0.22, look.color(a.color)));
                ink.rect((window.getWidth() - line) / 2, base, full, Math.max(1, Math.round(2 * s * (float) look.width)), Colors.argb(0.9, look.color(a.color)));
                y += 10 * s;
            }
            y += (a.big() ? 110 : i == alerts.size() - 1 ? 50 : 42) * s;
        }
        ink.show(g);
    }
}
