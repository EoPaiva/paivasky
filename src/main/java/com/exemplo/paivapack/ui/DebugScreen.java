package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DebugLook;
import com.exemplo.paivapack.core.DebugLook.Place;
import com.exemplo.paivapack.core.DebugText;
import com.exemplo.paivapack.core.DebugText.Reading;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.hud.DebugPanel;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Os ajustes do F3: o lado, a ordem e a cor de cada parte, com o resultado ao lado. */
public final class DebugScreen extends ColorScreen {
    private static final int[] TONES = {-1, 0xC9B8FF, 0x9CC4FF, 0x9BE8BF, 0xFFD58A, 0xFF9B9B, 0xF5B3EC};
    /** Um F3 de exemplo: a tela funciona fora de um mundo e não depende do que está ligado no jogo. */
    private static final List<String> LEFT = List.of("Minecraft 26.2 (Fabric)", "144 fps T: 144", "", "Integrated server @ 0.6/50.0 ms, 21 tx, 1 rx", "C: 212/2616 D: 12", "E: 38/120, SD: 12",
            "Biome: minecraft:plains", "Day #12", "", "XYZ: -48.500 / 200.00000 / -121.312", "Block: -49 200 -122", "Chunk: -4 12 -8", "Facing: north (Towards negative Z) (178.4 / 12.0)", "", "Client Light: 15 (15 sky, 0 block)");
    private static final List<String> RIGHT = List.of("Mem: 42% 1290/3072MiB", "Allocation rate: 120MiB/s", "", "Java: 25.0.1", "CPU: 4x Intel Core i3", "Display: 1920x1080", "Intel UHD Graphics", "OpenGL 3.3.0", "",
            "Targeted Block: -49, 199, -122", "minecraft:grass_block", "snowy: false", "", "Outro mod: linha dele", "", "To edit: press F3+F6");

    private final Reading sample = DebugText.read(LEFT, RIGHT);

    public DebugScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        Config c = PaivaPack.config();
        DebugLook look = c.debug;
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "F3", margin, base, Colors.WHITE);
        float list = (wide ? 560 : 430) * s;
        float from = base + (tall ? 50 : 20) * s;
        float bottom = h - (tall ? 64 : 24) * s;

        float row = Math.min((tall ? 50 : 36) * s, (bottom - from - 92 * s) / look.places.size());
        for (int i = 0; i < look.places.size(); i++) row(look, look.places.get(i), margin, from + i * row, list, row, arrive(i));
        controls(c, look, margin, from + look.places.size() * row + 16 * s);

        float x = margin + list + (wide ? 90 : 40) * s;
        float width = w - margin - x;
        float high = Math.min(bottom - from, width * 0.72F);
        ink.ring(x, from, width, high, 10 * s, line(), Colors.argb(0.16, Colors.WHITE));
        ink.clip(x, from, width, high);
        // Menor que na tela de verdade, para as duas colunas caberem na prévia
        float small = Math.min(1, width / (900 * s));
        DebugPanel.layout(ink, sample, look, x, from, width, high, s * small * (float) c.size(Size.DEBUG), (float) c.fade(Size.DEBUG), new float[2]);
        ink.noClip();
    }

    private void row(DebugLook look, Place p, float x, float y, float width, float row, float in) {
        String id = p.part.name().toLowerCase(java.util.Locale.ROOT);
        float middle = y + row / 2;
        float high = Math.min(28 * s, row - 6 * s);
        Type body = Style.BODY.at(s);
        spot("tone:" + id, x - 4 * s, middle - 12 * s, 24 * s, 24 * s, () -> p.color = next(p.color));
        ink.round(x + 1 * s, middle - 6 * s, 12 * s, 12 * s, 6 * s, Colors.argb(p.on ? in : 0.3 * in, p.color == -1 ? Colors.WHITE : p.color));
        ink.text(body, p.part.label(), x + 28 * s, middle + 5 * s, Colors.argb(in, p.on ? Colors.WHITE : Colors.DIM));
        String left = t("Esquerda", "Left");
        String right = t("Direita", "Right");
        String none = t("Fora", "Off");
        float at = x + width - pillWidth(none);
        pill("off:" + id, none, at, middle - high / 2, pillWidth(none), high, !p.on, () -> p.on = false);
        at -= pillWidth(right) + 6 * s;
        pill("right:" + id, right, at, middle - high / 2, pillWidth(right), high, p.on && p.right, () -> p.on = p.right = true);
        at -= pillWidth(left) + 6 * s;
        pill("left:" + id, left, at, middle - high / 2, pillWidth(left), high, p.on && !p.right, () -> { p.on = true; p.right = false; });
        arrow("down:" + id, at - 26 * s, middle, 1, () -> look.move(p, 1));
        arrow("up:" + id, at - 52 * s, middle, -1, () -> look.move(p, -1));
    }

    private static int next(int color) {
        for (int i = 0; i < TONES.length; i++) if (TONES[i] == color) return TONES[(i + 1) % TONES.length];
        return TONES[0];
    }

    private void arrow(String name, float x, float y, int way, Runnable action) {
        boolean over = spot(name, x - 13 * s, y - 13 * s, 26 * s, 26 * s, action);
        int color = Colors.argb(over ? 1 : 0.5, Colors.WHITE);
        ink.line(x - 5 * s, y - way * 2.5F * s, x, y + way * 2.5F * s, 1.6F * s, color);
        ink.line(x, y + way * 2.5F * s, x + 5 * s, y - way * 2.5F * s, 1.6F * s, color);
    }

    private void controls(Config c, DebugLook look, float x, float y) {
        float high = 28 * s;
        float at = x;
        at = step("size", t("Tamanho", "Size"), c.size(Size.DEBUG), at, y, v -> c.sizes.put(Size.DEBUG, Math.clamp(v, Size.LEAST, Size.MOST)));
        at = step("fade", t("Opacidade", "Opacity"), c.fade(Size.DEBUG), at, y, v -> c.fades.put(Size.DEBUG, Math.clamp(v, 0.2, 1)));
        step("back", t("Fundo", "Background"), look.back, at, y, v -> look.back = Math.clamp(v, 0, 0.8));
        String reset = t("Voltar ao normal", "Back to normal");
        pill("reset", reset, x, y + high + 10 * s, pillWidth(reset), high, false, () -> {
            c.debug = new DebugLook().fix();
            c.sizes.remove(Size.DEBUG);
            c.fades.remove(Size.DEBUG);
        });
    }

    private float step(String id, String name, double value, float x, float y, java.util.function.DoubleConsumer set) {
        Type small = Style.LABEL.at(s);
        float base = y + 18 * s;
        ink.text(small, name, x, base, Colors.argb(1, Colors.DIM));
        x += small.width(name) + 8 * s;
        word(id + "-", "−", x, base + s, false, () -> set.accept(Math.round((value - 0.1) * 10) / 10.0));
        String text = Math.round(value * 100) + "%";
        ink.text(small, text, x + 16 * s + (34 * s - small.width(text)) / 2, base, 0xFFFFFFFF);
        word(id + "+", "+", x + 56 * s, base + s, false, () -> set.accept(Math.round((value + 0.1) * 10) / 10.0));
        return x + 56 * s + 26 * s;
    }

    @Override
    public void removed() {
        PaivaPack.config().save();
        super.removed();
    }
}
