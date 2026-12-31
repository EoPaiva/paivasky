package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** O tempo que não dá para procurar no canto da tela: grande, logo abaixo da mira, com uma linha que encurta. */
public final class Countdown {
    /** @param part quanto falta, de 1 a 0 */
    public record Beat(String label, String value, int color, float part) { }

    private static final List<Supplier<Beat>> sources = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static final float LINE = 190;

    private Countdown() { }

    public static void source(Supplier<Beat> source) { sources.add(source); }

    /** O que está na tela agora, ou vazio. */
    public static List<Beat> shown() { return sources.stream().map(Supplier::get).filter(Objects::nonNull).toList(); }

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "countdown"), (g, delta) -> { if (Hud.visible()) draw(g); });
    }

    private static void draw(GuiGraphicsExtractor g) {
        List<Beat> all = shown();
        if (all.isEmpty()) return;
        var window = Minecraft.getInstance().getWindow();
        MarkStyle look = PaivaPack.config().mark(Kind.COUNTDOWN);
        float s = Ink.scale(Size.ALERTS) * (float) look.letters;
        float middle = window.getWidth() / 2F;
        float y = window.getHeight() * 0.56F;
        ink.start(Size.ALERTS);
        ink.fade((float) look.line);
        Type label = Style.BODY.at(s);
        Type value = Style.ALERT.at(s);
        for (Beat b : all) {
            ink.shaded(label, b.label, Math.round(middle - label.width(b.label) / 2), y + 15 * s, Colors.argb(0.8, Colors.WHITE));
            ink.shaded(value, b.value, Math.round(middle - value.width(b.value) / 2), y + 62 * s, Colors.argb(1, look.color(b.color)));
            float thick = Math.max(1, Math.round(2 * s * (float) look.width));
            float wide = LINE * s;
            ink.rect(middle - wide / 2, y + 80 * s, wide, thick, Colors.argb(0.22, Colors.WHITE));
            float left = wide * Math.clamp(b.part, 0, 1);
            ink.rect(middle - left / 2, y + 80 * s, left, thick, Colors.argb(1, look.color(b.color)));
            y += 104 * s;
        }
        ink.show(g);
    }
}
