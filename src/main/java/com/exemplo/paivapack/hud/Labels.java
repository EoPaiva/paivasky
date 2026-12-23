package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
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
    private record Label(Vec3 at, String name, int color, boolean edge, boolean plain) { }

    /** De perto a distância não ajuda. */
    private static final double NEAR = 6;
    private static final int MARGIN = 40;

    private static final List<Label> labels = new ArrayList<>();
    private static final List<Runnable> sources = new ArrayList<>();
    private static final Ink ink = new Ink();

    private Labels() { }

    /** Quem chama a cada quadro as marcas que não dependem do mundo ser desenhado. */
    public static void source(Runnable adder) { sources.add(adder); }

    /** Vale para este quadro. @param edge se fora da vista o nome fica na borda da tela, do lado certo */
    public static void add(Vec3 at, String name, int color, boolean edge) { labels.add(new Label(at, name, color, edge, false)); }

    /** Só o texto, na própria cor, sem ponto nem distância: um tempo ou uma porcentagem em cima de algo. */
    public static void note(Vec3 at, String text, int color) { labels.add(new Label(at, text, color, false, true)); }

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "labels"),
                (g, delta) -> {
                    for (Runnable s : sources) s.run();
                    if (labels.isEmpty()) return;
                    if (Hud.visible()) draw(g);
                    labels.clear();
                });
    }

    private static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.mainCamera();
        var look = camera.forwardVector();
        int screenW = mc.getWindow().getWidth();
        int screenH = mc.getWindow().getHeight();
        float s = Ink.scale();
        ink.start();
        Type name = Style.VALUE.at(s);
        Type far = Style.DETAIL.at(s);
        for (Label l : labels) {
            Vec3 to = l.at.subtract(camera.position());
            boolean ahead = to.x * look.x() + to.y * look.y() + to.z * look.z() > 0;
            Vec3 p = mc.gameRenderer.projectPointToScreen(l.at);
            boolean seen = ahead && Math.abs(p.x) < 1 && Math.abs(p.y) < 1;
            if (!seen && !l.edge) continue;
            String distance = l.plain || to.length() < NEAR ? "" : Math.round(to.length()) + " m";
            float gap = distance.isEmpty() ? 0 : 8 * s;
            float dot = l.plain ? 0 : 7 * s;
            float space = l.plain ? 0 : 8 * s;
            float width = dot + space + name.width(l.name) + gap + far.width(distance);
            double side = ahead ? p.x : p.x > 0 ? -2 : 2; // atrás da câmera a conta sai espelhada
            float room = Math.max(MARGIN * s, width / 2 + 12 * s);
            float x = (float) Math.clamp((side + 1) / 2 * screenW, room, Math.max(room, screenW - room)) - width / 2;
            float y = (float) Math.clamp((1 - (ahead ? p.y : -p.y)) / 2 * screenH, MARGIN * s, screenH - 180 * s);
            if (!l.plain) {
                ink.round(x - 1, y - 9 * s - 1, dot + 2, dot + 2, dot, 0x80000000);
                ink.round(x, y - 9 * s, dot, dot, dot, Colors.argb(1, l.color));
            }
            float end = ink.shaded(name, l.name, x + dot + space, y, Colors.argb(1, l.plain ? l.color : Colors.WHITE));
            ink.shaded(far, distance, end + gap, y, Colors.argb(0.75, Colors.WHITE));
        }
        ink.show(g);
    }
}
