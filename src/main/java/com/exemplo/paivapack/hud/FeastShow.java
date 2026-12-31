package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.core.Feast;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** A comemoração de uma sparkling, por cima do jogo e só para o jogador. O desenho é refeito 40 vezes por segundo, não a cada quadro. */
public final class FeastShow {
    private static final long FRAME = 25;
    private static final String TITLE = "SPARKLING!";

    private static final Ink ink = new Ink();
    private static final Ink words = new Ink();
    private static Feast now;
    private static String name = "";
    private static int color;
    private static long since;
    private static boolean preview;
    private static long drawn = -1;
    private static int wide, tall, pieces;

    private FeastShow() { }

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "feast"),
                (g, delta) -> { if (now != null && !preview && Hud.visible()) draw(g); });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof com.exemplo.paivapack.ui.SafariScreen) {
                ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (now != null && preview) draw(g); });
                ScreenEvents.remove(screen).register(s -> { if (preview) stop(); });
            }
        });
    }

    /** @param trial a prévia da tela do Safari, que some com ela */
    public static void start(Feast of, String critter, int tint, boolean trial) {
        now = of;
        name = critter;
        color = tint;
        preview = trial;
        since = System.currentTimeMillis();
        drawn = -1;
        FeastMusic.start(of);
    }

    public static void stop() {
        now = null;
        FeastMusic.stop();
    }

    public static boolean playing() { return now != null; }

    /** Para os testes: quantas peças o último quadro teve. */
    public static int pieces() { return now == null ? 0 : pieces; }

    private static void draw(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - since;
        if (age >= now.life()) {
            stop();
            return;
        }
        FeastMusic.play(age);
        var window = Minecraft.getInstance().getWindow();
        float left = Math.min(1, (now.life() - age) / Math.min(1200F, now.life() / 3F));
        if (age / FRAME != drawn || wide != window.getWidth() || tall != window.getHeight()) {
            drawn = age / FRAME;
            wide = window.getWidth();
            tall = window.getHeight();
            build(drawn * FRAME, left);
        }
        ink.show(g);
        words.show(g);
    }

    private static void build(long age, float left) {
        Feast f = now;
        int alpha = Math.round(255 * left);
        float unit = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        int w = Math.round(wide / unit), h = Math.round(tall / unit);
        ink.start();
        int cycle = f.pulse() == 0 ? 3600 : Math.max(480, 1180 - f.pulse() * 130);
        double calm = 18 + f.pulse() * 7; // no original pisca rápido; aqui respira devagar, por quem é sensível a luz
        int wash = (int) (f.pulse() == 0 ? 22 : calm + calm * (0.5 + 0.5 * Math.sin(age * Math.PI / 600)));
        ink.rect(0, 0, wide, tall, Math.min(alpha, wash) << 24 | hue(age % (cycle * 4L) / (cycle * 4F), 0.72F));
        FeastEffects.Quads quads = new FeastEffects.Quads(ink, unit);
        FeastEffects.draw(quads, w, h, Math.max(2, h / 90), alpha, age, f, f.detail());
        pieces = quads.made();
        float s = Ink.scale();
        words.start();
        Type title = Style.TITLE.at(1.9F * s);
        float x = (wide - title.width(TITLE)) / 2 + shake(age, f, 1) * unit, y = tall * 0.44F + shake(age, f, 2) * unit;
        for (int i = 0; i < TITLE.length(); i++) {
            String letter = TITLE.substring(i, i + 1);
            float phase = (f.gradient() == 0 ? 0 : age / (8000F / f.gradient())) + i / (float) TITLE.length() * 0.5F;
            words.shaded(title, letter, x, y, alpha << 24 | hue(phase, 0.5F));
            x += title.width(letter);
        }
        Type sub = Style.TITLE.at(s);
        words.shaded(sub, name, (wide - sub.width(name)) / 2 + shake(age, f, 3) * unit, tall * 0.44F + 62 * s, Colors.argb(left, color));
        if (f.callout() == 0 || f.caption().isEmpty()) return;
        Type small = Style.MARK.at(s);
        String text = small.fit(f.caption(), wide * 0.8F);
        float at = (wide - small.width(text)) / 2;
        words.shaded(small, text, at, tall / 7F, Colors.argb(left, Colors.WHITE));
        if (f.callout() == 2) words.shaded(small, text, at, tall - tall / 7F, Colors.argb(left, Colors.WHITE));
    }

    private static int shake(long age, Feast f, int salt) { return FeastEffects.textShakeOffset(age, f.shake(), salt * 0x27D4); }

    private static int hue(float at, float strength) { return java.awt.Color.HSBtoRGB(at, strength, 1) & 0xFFFFFF; }
}
