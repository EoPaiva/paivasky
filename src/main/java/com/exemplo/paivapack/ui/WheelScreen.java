package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Shortcuts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Os primeiros atalhos em volta do meio da tela. Segura a tecla, aponta e solta: sai um comando. */
public final class WheelScreen extends Screen {
    private static final int MOST = 8;
    private static final float RADIUS = 190;
    private static final float QUIET = 46;
    private final KeyMapping key;
    private final List<String> commands = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private final Ink ink = new Ink();
    private final float[] glow = new float[MOST];
    private int chosen = -1;

    public WheelScreen(KeyMapping key) {
        super(Component.literal("PaivaSky"));
        this.key = key;
        for (Shortcut s : PaivaPack.config().shortcuts) {
            String command = Shortcuts.command(s.command);
            if (!command.isEmpty() && !commands.contains(command) && commands.size() < MOST) commands.add(command);
        }
    }

    public List<String> commands() { return commands; }

    public int chosen() { return chosen; }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!key.matches(event)) return super.keyReleased(event);
        String send = chosen >= 0 ? commands.get(chosen) : null;
        onClose();
        if (send != null && KeyCommands.onHypixel()) KeyCommands.send(send);
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var window = minecraft.getWindow();
        float s = Ink.screens();
        float w = window.getWidth();
        float h = window.getHeight();
        float dx = (float) (minecraft.mouseHandler.xpos() * w / window.getScreenWidth()) - w / 2;
        float dy = (float) (minecraft.mouseHandler.ypos() * h / window.getScreenHeight()) - h / 2;
        int n = commands.size();
        chosen = n == 0 || Math.hypot(dx, dy) < QUIET * s ? -1 : Math.floorMod(Math.round((float) (Math.atan2(dx, -dy) / (2 * Math.PI) * n)), n);
        float in = Ease.expoOut(Math.min(1, (System.currentTimeMillis() - opened) / 260F));
        ink.start();
        ink.fade(in);
        ink.rect(0, 0, w, h, 0x59000000);
        Type name = Style.ROW.at(s);
        if (n == 0) {
            String hint = t("Crie atalhos no menu e eles aparecem aqui", "Create shortcuts in the menu and they show up here");
            ink.shaded(name, hint, (w - name.width(hint)) / 2, h / 2, Colors.argb(1, Colors.WHITE));
        }
        for (int i = 0; i < n; i++) {
            glow[i] = Ease.follow(glow[i], i == chosen ? 1 : 0, 0.016F, 18);
            double a = 2 * Math.PI * i / n;
            float reach = RADIUS * s * (0.86F + 0.14F * in + 0.05F * glow[i]);
            String text = name.fit(commands.get(i), 230 * s);
            float width = name.width(text);
            float x = w / 2 + (float) Math.sin(a) * reach * 1.35F;
            float y = h / 2 - (float) Math.cos(a) * reach;
            float pad = 16 * s;
            ink.round(x - width / 2 - pad, y - 20 * s, width + 2 * pad, 40 * s, 20 * s, Colors.argb(0.42F + 0.5F * glow[i], glow[i] > 0.5F ? Colors.WHITE : 0x101216));
            ink.text(name, text, x - width / 2, y + 6 * s, glow[i] > 0.5F ? 0xFF101216 : Colors.argb(1, Colors.WHITE));
        }
        ink.round(w / 2 - 3 * s, h / 2 - 3 * s, 6 * s, 6 * s, 3 * s, Colors.argb(chosen < 0 ? 0.9F : 0.35F, Colors.WHITE));
        ink.show(g);
    }
}
