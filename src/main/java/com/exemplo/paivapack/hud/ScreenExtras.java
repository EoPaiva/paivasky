package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ClickRate;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Tps;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** O nome do lugar ao chegar, as bordas vermelhas com pouca vida e como está o servidor. */
public final class ScreenExtras {
    private static final long TITLE_LIFE = 3200;
    private static final long TITLE_ENTER = 700;
    private static final long TITLE_LEAVE = 500;
    /** O mesmo lugar não se repete antes disso. */
    private static final long AGAIN = 60_000;
    private static final float LOW = 0.3F;
    private static final int STEPS = 14;
    private static final long LAG = 1000;
    private static final Tps tps = new Tps();
    private static final Ink ink = new Ink();
    private static String place = "";
    private static String shown = "";
    private static long shownAt = -TITLE_LIFE;
    private static float red;
    private static final int COLD_FROM = 30;
    private static float blue;
    private static int cold;

    private static final DateTimeFormatter[] HOURS = {DateTimeFormatter.ofPattern("HH:mm"), DateTimeFormatter.ofPattern("HH:mm:ss"),
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH), DateTimeFormatter.ofPattern("h:mm:ss a", Locale.ENGLISH)};
    private static final ClickRate left = new ClickRate();
    private static final ClickRate right = new ClickRate();

    private ScreenExtras() { }

    /** O aviso de hora que o servidor já manda sozinho. */
    /** Começa a contar o atraso do servidor, para a corrida que começou agora. */
    public static void countLag() { tps.count(); }

    public static long lag() { return tps.lost(); }

    public static void time(long gameTime) {
        long now = System.currentTimeMillis();
        com.exemplo.paivapack.performance.HitchWatch.server(tps.silent(now));
        tps.time(gameTime, now);
    }

    private static String hour() {
        Config c = PaivaPack.config();
        return LocalTime.now().format(HOURS[(c.hourTwelve ? 2 : 0) + (c.hourSeconds ? 1 : 0)]);
    }

    /** Um botão do mouse desceu com o jogo em primeiro plano, sem menu aberto. */
    public static void clicked(int button) {
        if (button == 0) left.click(System.currentTimeMillis());
        else if (button == 1) right.click(System.currentTimeMillis());
    }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("servidor", "Servidor", "Server", Stack.Side.CORNER, () -> c.serverPanel, ScreenExtras::rows, () -> List.of(
                Row.of("TPS", "19.8"), Row.of("Ping", "142 ms"), Row.of("FPS", "120"))));
        Hud.add(new Panel("relogio", "Relógio", "Clock", Stack.Side.CORNER, () -> c.hourPanel, () -> List.of(Row.of(t("Hora", "Time"), hour())), () -> List.of(
                Row.of(t("Hora", "Time"), hour()))));
        Hud.add(new Panel("cliques", "Cliques por segundo", "Clicks per second", Stack.Side.CORNER, () -> c.clicksPanel, () -> {
            long now = System.currentTimeMillis();
            return List.of(Row.of("CPS", left.count(now) + "  |  " + right.count(now)));
        }, () -> List.of(Row.of("CPS", "8  |  2"))));
        SkyBlock.onLeave(() -> {
            tps.clear();
            place = "";
        });
        SkyBlock.onRead(() -> {
            cold = c.coldScreen ? MiningText.cold(SkyBlock.board()) : 0;
            String now = SmallText.place(SkyBlock.board());
            if (now.isEmpty() || now.equals(place)) return;
            place = now;
            if (!c.placeTitle || SkyBlock.inDungeon() || now.equals(shown) && System.currentTimeMillis() - shownAt < AGAIN) return;
            shown = now;
            shownAt = System.currentTimeMillis();
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "extras"), (g, delta) -> {
            boolean title = System.currentTimeMillis() - shownAt < TITLE_LIFE;
            var life = VitalBars.now();
            float want = c.lowHealth && life != null && life.maxHealth() > 0 && SkyBlock.active() ? Math.clamp(1 - (float) life.health() / life.maxHealth() / LOW, 0, 1) : 0;
            red += (want - red) * 0.12F;
            blue += ((c.coldScreen && SkyBlock.active() ? Math.clamp((cold - COLD_FROM) / (100F - COLD_FROM), 0, 1) : 0) - blue) * 0.06F;
            if (Hud.visible() && (title || red > 0.02F || blue > 0.02F)) draw(g, title);
        });
    }

    public static String title() { return shown; }

    private static float titleTop(float s) { return Math.max(Minecraft.getInstance().getWindow().getHeight() * 0.16F, Hud.busy() + 38 * s); }

    /** Onde o nome do lugar acaba enquanto está na tela; zero sem ele. Os avisos ficam abaixo. */
    static float titleEnd(float s) { return System.currentTimeMillis() - shownAt < TITLE_LIFE ? titleTop(s) + 18 * s * (float) PaivaPack.config().mark(Kind.PLACE_TITLE).letters : 0; }

    private static void draw(GuiGraphicsExtractor g, boolean title) {
        var window = Minecraft.getInstance().getWindow();
        float w = window.getWidth();
        float h = window.getHeight();
        float s = Ink.scale(Size.ALERTS);
        ink.start(Size.ALERTS);
        if (blue > 0.02F) edges(w, h, blue, Kind.COLD, 0x9FD4FF);
        if (red > 0.02F) edges(w, h, red, Kind.LOW_HEALTH, 0xE04848);
        if (title) {
            MarkStyle look = PaivaPack.config().mark(Kind.PLACE_TITLE);
            s *= (float) look.letters;
            long age = System.currentTimeMillis() - shownAt;
            float in = Ease.expoOut(Math.min(1, age / (float) TITLE_ENTER));
            ink.fade((float) look.line * Math.min(in, Math.min(1, (TITLE_LIFE - age) / (float) TITLE_LEAVE)));
            Type type = Style.TITLE_SMALL.at(s);
            String text = type.fit(shown, w * 0.8F);
            float width = type.width(text);
            float y = titleTop(s) + (1 - in) * 14 * s;
            ink.shaded(type, text, (w - width) / 2, y, Colors.argb(1, look.color(Colors.WHITE)));
            float line = width * 0.36F * in;
            ink.rect((w - line) / 2, y + 18 * s, line, Math.max(1, 1.5F * s * (float) look.width), Colors.argb(0.6F, look.color(Colors.WHITE)));
        }
        ink.show(g);
    }

    /** Só as bordas ganham cor; o meio da tela fica livre. */
    private static void edges(float w, float h, float power, Kind kind, int normal) {
        MarkStyle look = PaivaPack.config().mark(kind);
        int rgb = look.color(normal);
        float step = Math.min(w, h) * 0.13F * (float) look.width / STEPS;
        for (int i = 0; i < STEPS; i++) {
            float part = 1 - i / (float) STEPS;
            int color = Colors.argb(0.3F * (float) look.line * power * part * part, rgb);
            float at = i * step;
            ink.rect(at, at, w - 2 * at, step, color);
            ink.rect(at, h - at - step, w - 2 * at, step, color);
            ink.rect(at, at + step, step, h - 2 * (at + step), color);
            ink.rect(w - at - step, at + step, step, h - 2 * (at + step), color);
        }
    }

    /** Nulo enquanto não há medida. */
    public static String tps() { return tps.value() < 0 ? null : String.format(Locale.ROOT, "%.1f", tps.value()); }

    /** Em milésimos; zero ou um se o servidor não conta. */
    public static int ping() {
        Minecraft mc = Minecraft.getInstance();
        var me = mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return me == null ? 0 : me.getLatency();
    }

    private static List<Row> rows() {
        Minecraft mc = Minecraft.getInstance();
        List<Row> rows = new ArrayList<>();
        if (tps() != null) rows.add(Row.of("TPS", tps(), tps.value() < 15 ? Colors.DANGER : Colors.WHITE));
        long silent = tps.silent(System.currentTimeMillis());
        if (silent > LAG) rows.add(Row.of(t("Servidor travado", "Server stopped"), String.format(Locale.ROOT, "%.1fs", silent / 1000.0), Colors.DANGER));
        if (ping() > 1) rows.add(Row.of("Ping", ping() + " ms"));
        rows.add(Row.of("FPS", "" + mc.getFps()));
        return rows;
    }
}
