package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Spread;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Nomes de lugares do mundo, escritos na tela por cima do lugar, sempre do mesmo tamanho. */
public final class Labels {
    private record Label(Vec3 at, String name, int color, boolean edge, boolean plain, float size, boolean far, float alpha, int plate) {
        Label(Vec3 at, String name, int color, boolean edge, boolean plain, float size, boolean far, float alpha) { this(at, name, color, edge, plain, size, far, alpha, 0); }

        /** De lado: os nomes empilhados no mesmo lugar ficam na ordem em que vieram. */
        double away(Vec3 eye) { return (at.x - eye.x) * (at.x - eye.x) + (at.z - eye.z) * (at.z - eye.z); }
    }

    private record Arrow(Vec3 at, int color, float alpha, float thick) { }

    /** De perto a distância não ajuda. */
    private static final double NEAR = 6;
    private static final int MARGIN = 40;
    /** Sobre o mundo a letra precisa ser maior do que em um painel. */
    private static final float LETTERS = 1.25F;

    private static final List<Label> labels = new ArrayList<>();
    private static final List<Arrow> arrows = new ArrayList<>();
    private static final List<Runnable> sources = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static final Spread spread = new Spread();
    private static int arrowsShown;
    private static int shown;

    private Labels() { }

    /** Quem chama a cada quadro as marcas que não dependem do mundo ser desenhado. */
    public static void source(Runnable adder) { sources.add(adder); }

    /** Vale para este quadro. @param edge se fora da vista o nome fica na borda da tela, do lado certo */
    public static void add(Vec3 at, String name, int color, boolean edge) { add(at, name, color, edge, 1, true); }

    /** @param size vezes o tamanho normal da letra @param far se a distância vem junto */
    public static void add(Vec3 at, String name, int color, boolean edge, float size, boolean far) { labels.add(new Label(at, name, color, edge, false, size, far, 1)); }

    /** Um nome sem marca em volta, com o visual que o jogador escolheu para ele. */
    public static void add(Kind kind, Vec3 at, String name, int color, boolean edge) {
        MarkStyle m = PaivaPack.config().mark(kind);
        if (m.on) labels.add(new Label(at, name, m.color(color), edge, false, (float) m.letters, m.distance, (float) m.line));
    }

    /** O nome de uma criatura: as letras na cor dela, sobre um fundo leve. @param rainbow cada letra de uma cor, andando */
    public static void tag(Vec3 at, String text, int color, boolean rainbow, float size, boolean far, float alpha) { labels.add(new Label(at, text, color, false, true, size, far, alpha, rainbow ? 2 : 1)); }

    /** Só o texto, na própria cor, sem ponto nem distância: um tempo ou uma porcentagem em cima de algo. */
    public static void note(Vec3 at, String text, int color) {
        MarkStyle m = PaivaPack.config().mark(Kind.FLOATING);
        if (m.on) labels.add(new Label(at, text, m.color(color), false, true, (float) m.letters, false, (float) m.line));
    }

    /** Uma seta na borda da tela, só enquanto o lugar está fora da vista. */
    public static void arrow(Vec3 at, int color, float alpha) {
        MarkStyle m = PaivaPack.config().mark(Kind.ARROW);
        if (m.on) arrows.add(new Arrow(at, m.color(color), alpha * (float) m.line, (float) m.width));
    }

    /** Quantas setas apareceram no último quadro, para o teste. */
    public static int arrowsShown() { return arrowsShown; }

    /** Quantos nomes apareceram no último quadro, para o teste. */
    public static int shown() { return shown; }

    static void register() {
        HudElementRegistry.attachElementBefore(Hud.PANELS, Identifier.fromNamespaceAndPath("paivapack", "labels"),
                (g, delta) -> {
                    for (Runnable s : sources) s.run();
                    arrowsShown = shown = 0;
                    if (labels.isEmpty() && arrows.isEmpty()) return;
                    if (Hud.visible()) draw(g);
                    labels.clear();
                    arrows.clear();
                });
    }

    private static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.mainCamera();
        var look = camera.forwardVector();
        int screenW = mc.getWindow().getWidth();
        int screenH = mc.getWindow().getHeight();
        float base = Ink.scale(Size.LABELS);
        ink.start(Size.LABELS);
        spread.clear();
        labels.sort(Comparator.comparingDouble(l -> l.away(camera.position()))); // o mais perto escolhe o lugar primeiro
        for (Label l : labels) {
            float s = base * LETTERS * l.size;
            Type name = Style.VALUE.at(s);
            Type far = Style.DETAIL.at(s);
            Vec3 to = l.at.subtract(camera.position());
            boolean ahead = to.x * look.x() + to.y * look.y() + to.z * look.z() > 0;
            Vec3 p = mc.gameRenderer.projectPointToScreen(l.at);
            boolean seen = ahead && Math.abs(p.x) < 1 && Math.abs(p.y) < 1;
            if (!seen && !l.edge) continue;
            String distance = l.plain && l.plate == 0 || !l.far || to.length() < NEAR ? "" : Math.round(to.length()) + " m";
            float gap = distance.isEmpty() ? 0 : 8 * s;
            float dot = l.plain ? 0 : 10 * s;
            float space = l.plain ? 0 : 8 * s;
            float width = dot + space + name.width(l.name) + gap + far.width(distance);
            double side = ahead ? p.x : p.x > 0 ? -2 : 2; // atrás da câmera a conta sai espelhada
            float room = Math.max(MARGIN * s, width / 2 + 12 * s);
            float x = (float) Math.clamp((side + 1) / 2 * screenW, room, Math.max(room, screenW - room)) - width / 2;
            float y = (float) Math.clamp((1 - (ahead ? p.y : -p.y)) / 2 * screenH, MARGIN * s, screenH - 180 * s);
            y = spread.place(x - 3 * s, y - 14 * s, width + 6 * s, 19 * s) + 14 * s;
            if (Float.isNaN(y) || y < 14 * s) continue; // amontoados não se lê nenhum
            shown++;
            if (!l.plain) {
                ink.round(x - 2, y - 10.5F * s - 2, dot + 4, dot + 4, dot, Colors.argb(0.6 * l.alpha, Colors.BLACK));
                ink.round(x, y - 10.5F * s, dot, dot, dot, Colors.argb(l.alpha, l.color));
            }
            if (l.plate > 0) ink.round(x - 4 * s, y - 13.5F * s, width + 8 * s, 18 * s, 2 * s, Colors.argb(0.25 * l.alpha, Colors.BLACK));
            if (l.plate == 2) {
                float at = x, turn = System.currentTimeMillis() % 4_000 / 4_000F;
                for (int i = 0; i < l.name.length(); i++) at = ink.shaded(name, l.name.substring(i, i + 1), at, y, Colors.argb(l.alpha, java.awt.Color.HSBtoRGB((turn + i * 0.035F) % 1, 0.55F, 1) & 0xFFFFFF));
                ink.shaded(far, distance, at + gap, y, Colors.argb(0.75 * l.alpha, Colors.WHITE));
                continue;
            }
            float end = ink.shaded(name, l.name, x + dot + space, y, Colors.argb(l.alpha, l.plain ? l.color : Colors.WHITE));
            ink.shaded(far, distance, end + gap, y, Colors.argb(0.75 * l.alpha, Colors.WHITE));
        }
        for (Arrow a : arrows) point(mc, camera, a, screenW, screenH, base);
        ink.show(g);
    }

    private static void point(Minecraft mc, Camera camera, Arrow a, int screenW, int screenH, float s) {
        Vec3 to = a.at.subtract(camera.position());
        var look = camera.forwardVector();
        Vec3 p = mc.gameRenderer.projectPointToScreen(a.at);
        if (to.x * look.x() + to.y * look.y() + to.z * look.z() > 0 && Math.abs(p.x) < 1 && Math.abs(p.y) < 1) return;
        var left = camera.leftVector();
        var up = camera.upVector();
        double dx = -(to.x * left.x() + to.y * left.y() + to.z * left.z());
        double dy = -(to.x * up.x() + to.y * up.y() + to.z * up.z());
        double length = Math.hypot(dx, dy);
        if (length < 1e-4) {
            dx = length = 1;
            dy = 0;
        }
        float x = (float) (dx / length);
        float y = (float) (dy / length);
        // Uma curva por dentro da borda, acima da barra de itens
        float tipX = screenW / 2F + x * screenW * 0.44F;
        float tipY = screenH / 2F + y * screenH * 0.36F;
        chevron(tipX, tipY, x, y, 24 * s, (5 * a.thick + 4) * s, Colors.argb(0.5 * a.alpha, Colors.BLACK));
        chevron(tipX, tipY, x, y, 24 * s, 5 * a.thick * s, Colors.argb(a.alpha, a.color));
        arrowsShown++;
    }

    private static void chevron(float tipX, float tipY, float x, float y, float size, float thick, int argb) {
        ink.line(tipX, tipY, tipX - (x - y * 0.8F) * size, tipY - (y + x * 0.8F) * size, thick, argb);
        ink.line(tipX, tipY, tipX - (x + y * 0.8F) * size, tipY - (y - x * 0.8F) * size, thick, argb);
    }
}
