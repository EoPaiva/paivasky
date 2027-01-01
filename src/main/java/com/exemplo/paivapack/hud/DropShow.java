package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.OwnSounds;
import com.exemplo.paivapack.core.DropList;
import com.exemplo.paivapack.core.DropNews;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Background;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** O item que caiu, no centro da tela: ele em cima da mira, o nome e o valor embaixo. A mira fica livre. */
public final class DropShow {
    /** @param x de onde ele sai, em pixels, com o tamanho que tinha lá; 0 de tamanho nasce no próprio lugar */
    private record Turn(DropNews news, DropReel.Slot item, float x, float y, float size) { }

    private static final long LIFE = 3000;
    private static final long ENTER = 650;
    private static final long COUNT = 900;
    private static final long LEAVE = 300;
    private static final long PULSE = 800;
    /** Quantos esperam a vez; depois disso, só o texto. */
    private static final int WAITING = 3;
    private static final int RAYS = 12;
    private static final float ICON = 124;
    private static final Ink ink = new Ink();

    private static final Deque<Turn> turns = new ArrayDeque<>();
    /** Quando o primeiro da fila apareceu, ou 0. */
    private static long from;

    /** Avisos que falam do mesmo item e só saem depois dele, para não estragar a surpresa. */
    private static final Deque<String> after = new ArrayDeque<>();

    private DropShow() { }

    /** Diz sem som quando não houver drop nem outro aviso na tela. */
    public static void later(String text) { after.add(text); }

    /** O item que está no centro agora, ou vazio. */
    public static String showing() { return turns.isEmpty() ? "" : turns.getFirst().news.name(); }

    /** O que está escrito dele, em uma linha. */
    public static String text() { return turns.isEmpty() ? "" : turns.getFirst().news.text(); }

    /** Conta um drop do jeito que o jogador escolheu: a fita, o centro da tela ou o aviso escrito. */
    public static void tell(DropNews news) {
        var c = PaivaPack.config();
        if (c.dropReel && DropReel.start(news, null)) return;
        if (!start(news, DropReel.slot(news.name(), news.tier(), DropList.find(news.name(), news.tier())), 0, 0, 0) && c.dropAlert) Alerts.drop(news.text());
    }

    /** @return falso se fica para o aviso escrito: desligado, sem o desenho do item, com um baú na frente ou muitos de uma vez */
    static boolean start(DropNews news, DropReel.Slot item, float x, float y, float size) {
        if (!PaivaPack.config().dropShow || item == null || Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen) return false;
        for (Turn t : turns) if (t.news.equals(news)) return true;
        if (turns.size() >= WAITING) return false;
        turns.add(new Turn(news, item, x, y, turns.isEmpty() ? size : 0));
        return true;
    }

    /** Completa o que está escrito embaixo do item. @return se ele está na tela ou na fila */
    public static boolean join(String name, String end) {
        for (int i = turns.size(); i > 0; i--) {
            Turn t = turns.removeFirst();
            boolean mine = t.news.name().equals(name) && t.news.after().isEmpty();
            turns.addLast(mine ? new Turn(t.news.with(end), t.item, t.x, t.y, t.size) : t);
            if (!mine) continue;
            while (--i > 0) turns.addLast(turns.removeFirst());
            return true;
        }
        return false;
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!after.isEmpty() && turns.isEmpty() && DropReel.showing().isEmpty() && Alerts.none()) Alerts.quiet(after.removeFirst());
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "drop"), (g, delta) -> { if (!turns.isEmpty()) draw(g); });
    }

    private static void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        long life = Math.round(LIFE * PaivaPack.config().alertTime);
        if (from != 0 && now - from > life) {
            turns.removeFirst();
            from = 0;
            if (turns.isEmpty()) return;
        }
        if (from == 0) {
            from = now;
            if (!OwnSounds.drop()) Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.5F)));
        }
        if (!Hud.visible() || Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen) return;
        Turn turn = turns.getFirst();
        long age = now - from;
        var window = Minecraft.getInstance().getWindow();
        MarkStyle look = PaivaPack.config().mark(Kind.DROP);
        float s = Ink.scale(Size.ALERTS) * (float) look.letters;
        float middle = window.getWidth() / 2F, center = window.getHeight() / 2F;
        float in = Ease.expoOut(age / (float) ENTER);
        float out = Math.clamp((life - age) / (float) LEAVE, 0, 1);
        int color = look.color(turn.item.color());
        // Vindo da fita, ele viaja até o centro; sozinho, nasce no lugar e passa um pouco do tamanho antes de assentar
        boolean travels = turn.size > 0;
        float bounce = travels ? 0 : 0.18F * (float) Math.sin(Math.PI * Math.clamp(age / (double) ENTER, 0, 1));
        float full = ICON * s;
        float size = (turn.size + (full - turn.size) * in + full * bounce) * (0.6F + 0.4F * out) * (out > 0 ? 1 : 0);
        float home = center - 126 * s + (float) Math.sin(age / 420.0) * 3 * s;
        float x = travels ? turn.x + (middle - turn.x) * in : middle;
        float y = (travels ? turn.y + (home - turn.y) * in : home) - (1 - out) * 14 * s;

        ink.start(Size.ALERTS);
        ink.fade(in * out * (float) look.line);
        float thin = Math.max(1.3F, 2.4F * s) * (float) look.width;
        for (int i = 0; i < RAYS; i++) {
            double angle = Math.PI * 2 * i / RAYS + age / 5200.0;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            float near = 74 * s, far = (i % 2 == 0 ? 100 : 88) * s * in;
            if (far > near) ink.line(x + cos * near, y + sin * near, x + cos * far, y + sin * far, thin, Colors.argb(0.95, color));
        }
        if (age < PULSE) {
            float open = Ease.expoOut(age / (float) PULSE);
            float r = (52 + 96 * open) * s;
            ink.ring(x - r, y - r, 2 * r, 2 * r, r, Math.max(1, Math.round(2 * s * (float) look.width)), Colors.argb(0.7 * (1 - open), color));
        }
        float room = window.getWidth() * 0.86F, low = center + (1 - in) * 14 * s;
        Type name = Style.HERO.at(s);
        String label = name.fit(turn.news.label(), room);
        ink.shaded(name, label, middle - name.width(label) / 2, low + 62 * s, Colors.argb(1, color));
        float next = low + 62 * s;
        String value = turn.news.value(Ease.expoOut(age / (float) COUNT));
        if (!value.isEmpty()) {
            Type big = Style.ALERT.at(s);
            next += 52 * s;
            ink.shaded(big, value, middle - big.width(value) / 2, next, Colors.argb(1, Colors.WHITE));
        }
        if (!turn.news.after().isEmpty()) {
            Type small = Style.ROW.at(s);
            String tries = small.fit(turn.news.after().strip(), room);
            ink.shaded(small, tries, middle - small.width(tries) / 2, next + 30 * s, Colors.argb(0.85, Colors.WHITE));
        }
        ink.show(g);

        if (size < 3) return;
        // Uma volta como moeda enquanto chega
        float turnScale = Math.max(0.06F, (float) Math.abs(Math.cos((1 - in) * Math.PI * 2)));
        float gui = window.getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate((x - size * turnScale / 2) / gui, (y - size / 2) / gui);
        g.pose().scale(size * turnScale / 16 / gui, size / 16 / gui);
        g.item(turn.item.icon(), 0, 0);
        g.pose().popMatrix();
    }
}
