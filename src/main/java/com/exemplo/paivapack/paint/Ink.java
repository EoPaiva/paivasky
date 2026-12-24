package com.exemplo.paivapack.paint;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/**
 * Monta um desenho em pontos reais da tela e o entrega ao jogo inteiro, de uma vez. Um desenho que não mudou pode ser mostrado de novo sem
 * ser remontado. As cores são ARGB.
 */
public final class Ink implements GuiElementRenderState {
    private static final Map<Integer, Atlas.Spot> curves = new HashMap<>();
    private static int curvesGeneration = -1;

    private float[] quads = new float[8 * 256];
    private int[] colors = new int[256];
    private int count;
    private float alpha = 1;
    private float dx;
    private float dy;
    private float clipLeft = Float.NEGATIVE_INFINITY;
    private float clipTop = Float.NEGATIVE_INFINITY;
    private float clipRight = Float.POSITIVE_INFINITY;
    private float clipBottom = Float.POSITIVE_INFINITY;
    private final Matrix3x2f pose = new Matrix3x2f();
    private ScreenRectangle bounds;
    private ScreenRectangle scissor;

    /** Quanto cresce tudo que foi pensado para 1080 pontos de altura. Nas telas pequenas o texto não encolhe junto. */
    public static float scale() {
        var window = Minecraft.getInstance().getWindow();
        return Math.max(0.8F, Math.min(window.getWidth() / 1920F, window.getHeight() / 1080F));
    }

    public Ink start() {
        Atlas.prepare(scale());
        count = 0;
        alpha = 1;
        dx = dy = 0;
        noClip();
        return this;
    }

    public void fade(float value) { alpha = Math.clamp(value, 0, 1); }

    public void move(float x, float y) {
        dx = x;
        dy = y;
    }

    public void clip(float x, float y, float w, float h) {
        clipLeft = x;
        clipTop = y;
        clipRight = x + w;
        clipBottom = y + h;
    }

    public void noClip() {
        clipLeft = clipTop = Float.NEGATIVE_INFINITY;
        clipRight = clipBottom = Float.POSITIVE_INFINITY;
    }

    public boolean isEmpty() { return count == 0; }

    private void quad(float x0, float y0, float x1, float y1, Atlas.Spot s, int argb) { quad(x0, y0, x1, y1, s.u0(), s.v0(), s.u1(), s.v1(), argb); }

    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int argb) {
        x0 += dx;
        x1 += dx;
        y0 += dy;
        y1 += dy;
        if (x0 >= clipRight || x1 <= clipLeft || y0 >= clipBottom || y1 <= clipTop) return;
        int a = Math.round((argb >>> 24) * alpha);
        if (a <= 0) return;
        float du = (u1 - u0) / (x1 - x0);
        float dv = (v1 - v0) / (y1 - y0);
        if (x0 < clipLeft) {
            u0 += (clipLeft - x0) * du;
            x0 = clipLeft;
        }
        if (x1 > clipRight) {
            u1 -= (x1 - clipRight) * du;
            x1 = clipRight;
        }
        if (y0 < clipTop) {
            v0 += (clipTop - y0) * dv;
            y0 = clipTop;
        }
        if (y1 > clipBottom) {
            v1 -= (y1 - clipBottom) * dv;
            y1 = clipBottom;
        }
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
            quads = Arrays.copyOf(quads, quads.length * 2);
        }
        int i = count * 8;
        quads[i] = x0;
        quads[i + 1] = y0;
        quads[i + 2] = x1;
        quads[i + 3] = y1;
        quads[i + 4] = u0;
        quads[i + 5] = v0;
        quads[i + 6] = u1;
        quads[i + 7] = v1;
        colors[count++] = a << 24 | argb & 0xFFFFFF;
    }

    public void rect(float x, float y, float w, float h, int argb) {
        if (w > 0 && h > 0) quad(x, y, x + w, y + h, Atlas.white(), argb);
    }

    /** Cantos em curva de verdade, na medida exata da tela. */
    public void round(float left, float top, float width, float height, float radius, int argb) {
        // Medidas inteiras: com frações, as peças se sobrepõem e a emenda aparece
        int x = Math.round(left);
        int y = Math.round(top);
        int w = Math.round(left + width) - x;
        int h = Math.round(top + height) - y;
        int r = Math.min(Math.round(radius), Math.min(w, h) / 2);
        if (r <= 0) {
            rect(x, y, w, h, argb);
            return;
        }
        corners(x, y, w, h, r, curve(r, 0), argb);
        rect(x + r, y, w - 2 * r, r, argb);
        rect(x, y + r, w, h - 2 * r, argb);
        rect(x + r, y + h - r, w - 2 * r, r, argb);
    }

    /** Só o contorno. */
    public void ring(float left, float top, float width, float height, float radius, int thick, int argb) {
        int x = Math.round(left);
        int y = Math.round(top);
        int w = Math.round(left + width) - x;
        int h = Math.round(top + height) - y;
        int r = Math.min(Math.round(radius), Math.min(w, h) / 2);
        corners(x, y, w, h, r, curve(r, thick), argb);
        rect(x + r, y, w - 2 * r, thick, argb);
        rect(x + r, y + h - thick, w - 2 * r, thick, argb);
        rect(x, y + r, thick, h - 2 * r, argb);
        rect(x + w - thick, y + r, thick, h - 2 * r, argb);
    }

    private void corners(float x, float y, float w, float h, int r, Atlas.Spot s, int argb) {
        quad(x, y, x + r, y + r, s.u0(), s.v0(), s.u1(), s.v1(), argb);
        quad(x + w - r, y, x + w, y + r, s.u1(), s.v0(), s.u0(), s.v1(), argb);
        quad(x, y + h - r, x + r, y + h, s.u0(), s.v1(), s.u1(), s.v0(), argb);
        quad(x + w - r, y + h - r, x + w, y + h, s.u1(), s.v1(), s.u0(), s.v0(), argb);
    }

    /** O canto de cima à esquerda; os outros são ele espelhado. */
    private static Atlas.Spot curve(int r, int thick) {
        if (curvesGeneration != Atlas.generation()) {
            curves.clear();
            curvesGeneration = Atlas.generation();
        }
        return curves.computeIfAbsent(r << 8 | thick, k -> {
            byte[] alpha = new byte[r * r];
            for (int y = 0; y < r; y++) {
                for (int x = 0; x < r; x++) {
                    double d = Math.hypot(r - x - 0.5, r - y - 0.5);
                    double cover = Math.clamp(r - d + 0.5, 0, 1);
                    if (thick > 0) cover *= Math.clamp(d - (r - thick) + 0.5, 0, 1);
                    alpha[y * r + x] = (byte) Math.round(cover * 255);
                }
            }
            return Atlas.put(alpha, r, r);
        });
    }

    /** Um segmento em qualquer direção, com as pontas retas. */
    public void line(float x0, float y0, float x1, float y1, float thick, int argb) {
        float length = (float) Math.hypot(x1 - x0, y1 - y0);
        int dots = Math.max(1, Math.round(length * 2));
        for (int i = 0; i <= dots; i++) { // linhas curtas de ícone: um rastro de pontos é mais simples que girar um retângulo
            float t = (float) i / dots;
            float x = x0 + (x1 - x0) * t;
            float y = y0 + (y1 - y0) * t;
            rect(x - thick / 2, y - thick / 2, thick, thick, argb);
        }
    }

    private static int paint(char code, int now, int first) {
        int rgb = Colors.code(code);
        return rgb >= 0 ? first & 0xFF000000 | rgb : code == 'r' || code == 'R' ? first : now;
    }

    /** Entende os códigos de cor e negrito do jogo no meio do texto. @return onde o texto termina */
    public float text(Type first, String text, float x, float baseline, int color) {
        float at = x;
        int bottom = Math.round(baseline);
        Type type = first;
        int argb = color;
        for (int i = 0; i < text.length(); i++) {
            if (Type.code(text, i)) {
                char mark = text.charAt(++i);
                type = first.after(mark, type);
                argb = paint(mark, argb, color);
                continue;
            }
            int code = text.charAt(i);
            Type.Glyph whole = type.glyph(code, 0);
            float exact = at + type.inset(code, whole);
            int left = (int) Math.floor(exact);
            int step = type.steps() == 1 ? 0 : (int) ((exact - left) * type.steps());
            if (type.steps() == 1) left = Math.round(exact);
            Type.Glyph g = step == 0 ? whole : type.glyph(code, step);
            if (g.w() > 0) quad(left + g.left(), bottom - g.top(), left + g.left() + g.w(), bottom - g.top() + g.h(), g.spot(), argb);
            at += type.step(code, whole);
        }
        return at;
    }

    /** Texto por cima do jogo: primeiro as sombras de todas as letras, depois as letras. */
    public float shaded(Type first, String text, float x, float baseline, int argb) {
        float at = x;
        int bottom = Math.round(baseline);
        int shade = argb & 0xFF000000;
        Type type = first;
        for (int i = 0; i < text.length(); i++) {
            if (Type.code(text, i)) {
                type = first.after(text.charAt(++i), type);
                continue;
            }
            int code = text.charAt(i);
            Type.Glyph g = type.shadow(code);
            int left = Math.round(at + type.inset(code, g));
            if (g.w() > 0) quad(left + g.left(), bottom - g.top(), left + g.left() + g.w(), bottom - g.top() + g.h(), g.spot(), shade);
            at += type.step(code, g);
        }
        return text(first, text, x, baseline, argb);
    }

    public void dot(float x, float y, float size, int argb) { quad(x, y, x + size, y + size, Atlas.white(), argb); }

    /** Mostra neste quadro. Pode ser repetido enquanto o desenho servir. */
    public void show(GuiGraphicsExtractor g) {
        if (count == 0) return;
        float unit = 1F / Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().get(pose).scale(unit);
        bounds = new ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight());
        scissor = null;
        g.guiRenderState.addGuiElement(this);
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int q = 0; q < count; q++) {
            int i = q * 8;
            int c = colors[q];
            out.addVertexWith2DPose(pose, quads[i], quads[i + 1]).setUv(quads[i + 4], quads[i + 5]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i], quads[i + 3]).setUv(quads[i + 4], quads[i + 7]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i + 2], quads[i + 3]).setUv(quads[i + 6], quads[i + 7]).setColor(c);
            out.addVertexWith2DPose(pose, quads[i + 2], quads[i + 1]).setUv(quads[i + 6], quads[i + 5]).setColor(c);
        }
    }

    @Override
    public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }

    @Override
    public TextureSetup textureSetup() { return Atlas.texture(); }

    @Override
    public ScreenRectangle scissorArea() { return scissor; }

    @Override
    public ScreenRectangle bounds() { return bounds; }
}
