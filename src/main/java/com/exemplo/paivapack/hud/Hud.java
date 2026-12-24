package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.ProfitPanel;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Todos os painéis da tela, em um desenho só. Ele fica pronto e é repetido até algum painel mudar. */
public final class Hud {
    private static final int EVERY = 5;
    private static final float EDGE = 8;
    private static final float GAP = 2;
    private static final Stack.Side[] SIDES = {Stack.Side.LEFT, Stack.Side.TOP, Stack.Side.CORNER, Stack.Side.RIGHT}; // o canto vem antes da direita
    private static final List<Panel> panels = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static List<Panel> shown = List.of();
    private static float busy;
    private static int drawnWith = -1;
    private static int drawnWidth;
    private static int drawnHeight;
    private static boolean changed = true;
    private static int covered = Integer.MAX_VALUE;
    private static int ticks;

    private Hud() { }

    public static void add(Panel panel) { panels.add(panel); }

    /** Daqui para a direita, em pontos da tela, há outra coisa: os painéis que encostam nela esperam. */
    public static void cover(int from) {
        changed |= from != covered;
        covered = from;
    }

    /** Alguma opção mudou: remonta no próximo quadro. */
    public static void touch() { changed = true; }

    static List<Panel> enabled() {
        List<Panel> on = new ArrayList<>(panels.size());
        for (Panel p : panels) if (p.on.getAsBoolean()) on.add(p);
        return on;
    }

    /** Põe cada painel no seu lugar. A ordem em que foram criados é a ordem na pilha. */
    static void layout(List<Panel> list, int width, int height) {
        float s = Ink.scale();
        int corner = height;
        for (Stack.Side side : SIDES) {
            Stack stack = new Stack(side, width, height, Math.round(EDGE * s), Math.round(GAP * s));
            if (side == Stack.Side.RIGHT) stack.until(corner);
            for (Panel p : list) if (p.side == side) p.settle(stack, width, height);
            if (side == Stack.Side.CORNER) corner = stack.highest();
        }
    }

    /** Até onde os painéis ocupam o meio do topo da tela. */
    static float busy() { return busy; }

    /** O que o painel mostra agora. */
    public static List<Row> rows(String id) {
        return panels.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow().rows();
    }

    private static void draw(GuiGraphicsExtractor g) {
        var window = Minecraft.getInstance().getWindow();
        if (changed || drawnWith != Atlas.generation() || drawnWidth != window.getWidth() || drawnHeight != window.getHeight()) {
            changed = false;
            ink.start();
            drawnWith = Atlas.generation();
            drawnWidth = window.getWidth();
            drawnHeight = window.getHeight();
            layout(shown, drawnWidth, drawnHeight);
            busy = 0;
            for (Panel p : shown) {
                if (p.left() + p.width() > covered) continue;
                p.draw(ink, PaivaPack.config().panelBackground);
                busy = Math.max(busy, p.centerEnd(drawnWidth, drawnHeight));
            }
        }
        ink.show(g);
        for (Panel p : shown) if (!p.rows().isEmpty() && p.left() + p.width() <= covered) p.over(g);
    }

    /** Verdadeiro se a interface está à vista: o F1 esconde a do jogo e a nossa. */
    static boolean visible() {
        return !Minecraft.getInstance().gui.hud.isHidden() && !(Minecraft.getInstance().gui.screen() instanceof Curtain c && c.closed());
    }

    /** Tudo que o Minecraft desenha por cima do mundo. */
    private static final Identifier[] VANILLA = {VanillaHudElements.MISC_OVERLAYS, VanillaHudElements.CROSSHAIR, VanillaHudElements.HOTBAR,
            VanillaHudElements.ARMOR_BAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR,
            VanillaHudElements.MOUNT_HEALTH, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL,
            VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.MOB_EFFECTS, VanillaHudElements.BOSS_BAR, VanillaHudElements.SCOREBOARD,
            VanillaHudElements.OVERLAY_MESSAGE, VanillaHudElements.TITLE_AND_SUBTITLE, VanillaHudElements.CHAT};

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks % EVERY != 0) return;
            Words.use(PaivaPack.config().language, mc.options.languageCode);
            if (!SkyBlock.active()) return;
            List<Panel> now = enabled();
            changed |= !now.equals(shown);
            shown = now;
            boolean editing = mc.gui.screen() instanceof HudEditor;
            for (Panel p : now) {
                changed |= p.update();
                if (editing) p.showSample();
            }
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "panels"),
                (g, delta) -> {
                    if (SkyBlock.active() && visible() && !ChestValue.listing() && !ProfitPanel.showing()
                            && !(Minecraft.getInstance().gui.screen() instanceof HudEditor)) draw(g);
                });
        for (Identifier id : VANILLA) {
            HudElementRegistry.replaceElement(id, before -> (g, delta) -> {
                if (Minecraft.getInstance().gui.screen() instanceof Curtain) return;
                if (id == VanillaHudElements.BOSS_BAR && PaivaPack.config().hideBossBar && SkyBlock.active()) return;
                if ((id == VanillaHudElements.HEALTH_BAR || id == VanillaHudElements.FOOD_BAR || id == VanillaHudElements.ARMOR_BAR)
                        && VitalBars.showing()) return;
                before.extractRenderState(g, delta);
            });
        }
        DarkMode.register();
        Labels.register();
        Alerts.register();
        ScreenExtras.register();
        VitalBars.register();
        TabPanel.register();
        Notices.register();
    }
}
