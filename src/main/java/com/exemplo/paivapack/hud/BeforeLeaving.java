package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Daily;
import com.exemplo.paivapack.core.Leaving;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Clocks;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;

/** No menu do Esc, à esquerda dos botões: o que vai ficar parado se o jogador sair agora. Um clique leva até lá. */
public final class BeforeLeaving {
    private static final float ROW = 34;
    private static final float WIDE = 420;
    /** Os botões do jogo ocupam isto no meio da tela, em medidas da interface. */
    private static final int BUTTONS = 212;
    private static final Ink ink = new Ink();
    private static List<Leaving.Loose> shown = List.of();
    private static float left;
    private static float top;
    private static float width;
    private static float row;

    private BeforeLeaving() { }

    static void register() {
        SkyBlock.onRead(() -> { if (PaivaPack.config().beforeLeaving) Leaving.forge(Notes.book(), SkyBlock.tab().emptyForges()); });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            shown = List.of();
            if (!(screen instanceof PauseScreen pause) || !pause.showsPauseMenu() || !PaivaPack.config().beforeLeaving || !SkyBlock.active() || SkyBlock.inDungeon()) return;
            shown = list();
            if (shown.isEmpty()) return;
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> draw(g));
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                int at = event.button() == 0 ? at() : -1;
                if (at < 0 || shown.get(at).command().isEmpty()) return true;
                String command = shown.get(at).command();
                s.onClose();
                KeyCommands.send(command);
                return false;
            });
        });
    }

    public static List<Leaving.Loose> shown() { return shown; }

    /** O meio de uma linha, em pontos reais da tela. */
    public static double[] middle(int line) { return new double[] {left + width / 2, top + (line + 0.5) * row}; }

    private static List<Leaving.Loose> list() {
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        List<String> ready = c.clocks ? Clocks.mine(now).stream().filter(w -> w.ready(now)).map(Clocks.Wait::name).toList() : List.of();
        return Leaving.list(Notes.book(), ready, c.dailyList ? Daily.tasks(Notes.book(), c.dailyTasks, now) : List.of(), true, c.katReminder);
    }

    /** A linha embaixo do mouse, ou -1. */
    private static int at() {
        var mouse = Minecraft.getInstance().mouseHandler;
        if (mouse.xpos() < left || mouse.xpos() > left + width || mouse.ypos() < top) return -1;
        int at = (int) ((mouse.ypos() - top) / row);
        return at < shown.size() ? at : -1;
    }

    private static void draw(GuiGraphicsExtractor g) {
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale(Size.ALERTS);
        float free = (window.getWidth() - BUTTONS * window.getGuiScale()) / 2F;
        width = Math.min(WIDE * s, free - 48 * s);
        if (width < 150 * s) return; // janela estreita: os botões do jogo precisam do lugar
        left = free - width - 24 * s;
        row = ROW * s;
        float height = 34 * s + shown.size() * row;
        top = (window.getHeight() - height) / 2 + 34 * s;
        ink.start(Size.ALERTS);
        ink.shaded(Style.ROW.at(s), t("Antes de sair", "Before you leave"), left, top - 18 * s, Colors.argb(1, Colors.WHITE));
        Type body = Style.BODY.at(s);
        int over = at();
        for (int i = 0; i < shown.size(); i++) {
            Leaving.Loose l = shown.get(i);
            float y = top + i * row;
            boolean goes = !l.command().isEmpty();
            ink.rect(left, y, width, Math.max(1, Math.round(s)), Colors.argb(0.14, Colors.WHITE));
            ink.shaded(body, body.fit(l.text(), width), left, y + 22 * s, Colors.argb(1, i == over && goes ? Colors.MOON : 0xD0D0D0));
        }
        ink.show(g);
    }
}
