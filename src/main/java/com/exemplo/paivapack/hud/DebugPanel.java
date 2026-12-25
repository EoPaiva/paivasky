package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DebugLook;
import com.exemplo.paivapack.core.DebugText;
import com.exemplo.paivapack.core.DebugText.Line;
import com.exemplo.paivapack.core.DebugText.Part;
import com.exemplo.paivapack.core.DebugText.Piece;
import com.exemplo.paivapack.core.DebugText.Reading;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * O F3 com a cara do pacote. As linhas são as do jogo, com as dos outros mods; muda como aparecem.
 * O jogo monta tudo de novo a cada quadro. Aqui, vinte vezes por segundo, ou cinco no modo leve, e entre uma e outra o desenho pronto se repete.
 */
public final class DebugPanel {
    /** Menor que isto as letras param de encolher e as linhas se encostariam. */
    private static final float LEAST = 0.7F;
    private static final float LINE = 20;
    private static final float HEAD = 24;
    private static final float HERO = 44;
    private static final float SPACE = 14;
    /** Quanto da largura um lado pode tomar. */
    private static final float SIDE = 0.46F;
    private static final long CLOSING = 160_000_000L;
    private static final boolean OTHER = FabricLoader.getInstance().isModLoaded("betterf3");

    private static final Ink ink = new Ink();
    /** A largura não encolhe enquanto o F3 está aberto: com números mudando, a coluna da direita tremeria. */
    private static final float[] held = new float[2];
    private static List<String> left = List.of();
    private static Reading reading;
    private static boolean due = true;
    private static boolean open;
    private static long read;
    private static long opened;
    private static long drawn;
    private static int width;
    private static int height;
    private static int generation;

    private DebugPanel() { }

    public static boolean on() { return PaivaPack.config().f3 && !OTHER; }

    /** Se é hora de o jogo montar as linhas de novo. */
    public static boolean due() {
        // Depois de uma pausa (F1, troca de mundo) o que está guardado já não vale
        if (System.nanoTime() - drawn > CLOSING) due = true;
        return due;
    }

    static boolean showing() { return Minecraft.getInstance().debugEntries.isOverlayVisible(); }

    /** Verdadeiro quando o F3 está aberto e o jogador quer só ele na tela. */
    static boolean alone() { return PaivaPack.config().f3Alone && on() && showing(); }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!open || !mc.debugEntries.getCurrentlyEnabled().isEmpty()) return;
            open = false;
            due = true;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> { if (PaivaPack.config().f3Always && on()) mc.debugEntries.setOverlayVisible(true); });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "f3"), (g, delta) -> {
            // O jogo para de chamar o F3 na hora em que ele fecha: a saída é desenhada daqui
            long since = System.nanoTime() - drawn;
            if (reading == null || since > CLOSING || !on() || !PaivaPack.config().f3Move || !Hud.visible()
                    || !Minecraft.getInstance().debugEntries.getCurrentlyEnabled().isEmpty()) return;
            paint(1 - (float) since / CLOSING);
            ink.show(g);
        });
    }

    /** Recebe um lado de cada vez, o esquerdo primeiro. */
    public static void lines(GuiGraphicsExtractor g, List<String> lines, boolean first) {
        if (first) {
            if (due) left = List.copyOf(lines);
            return;
        }
        long now = System.nanoTime();
        Config c = PaivaPack.config();
        boolean fresh = due;
        if (due) {
            reading = DebugText.read(left, lines);
            read = now;
        }
        if (!open) {
            open = true;
            opened = now;
            held[0] = held[1] = 0;
        }
        drawn = now;
        due = now - read >= (c.lightVideo ? 200_000_000L : 50_000_000L);
        if (reading == null || Minecraft.getInstance().gui.screen() instanceof Curtain) return;
        float in = c.f3Move ? Ease.expoOut((now - opened) / 1e9F / 0.4F) : 1;
        var window = Minecraft.getInstance().getWindow();
        if (fresh || in < 1 || width != window.getWidth() || height != window.getHeight() || generation != Atlas.generation()) {
            if (width != window.getWidth()) held[0] = held[1] = 0;
            width = window.getWidth();
            height = window.getHeight();
            paint(in);
            generation = Atlas.generation();
        }
        ink.show(g);
    }

    private static void paint(float in) {
        var mc = Minecraft.getInstance();
        var overlay = mc.gui.hud.getDebugOverlay();
        // Os gráficos do jogo ficam embaixo
        float charts = overlay.showFpsCharts() || overlay.showNetworkCharts() ? 76 * mc.getWindow().getGuiScale() : 0;
        ink.start(Size.DEBUG);
        layout(ink, reading, PaivaPack.config().debug, 0, 0, mc.getWindow().getWidth(), mc.getWindow().getHeight() - charts, Ink.scale(Size.DEBUG), in, held);
    }

    /** Desenha os dois lados dentro de um retângulo; a tela de ajustes usa o mesmo desenho na prévia. */
    public static void layout(Ink ink, Reading r, DebugLook look, float x, float y, float w, float h, float s, float in, float[] held) {
        for (int i = 0; i < 2; i++) side(ink, r, look, x, y, w, h, s, in, held, i == 1);
        ink.fade(1);
        ink.move(0, 0);
    }

    private static void side(Ink ink, Reading r, DebugLook look, float x, float y, float w, float h, float s, float in, float[] held, boolean right) {
        List<DebugLook.Place> places = new ArrayList<>();
        float tall = 0;
        for (DebugLook.Place p : look.places) {
            if (!p.on || p.right != right || r.of(p.part).isEmpty() && !hero(r, p.part)) continue;
            places.add(p);
            tall += (hero(r, p.part) ? HERO : HEAD) + r.of(p.part).size() * LINE + SPACE;
        }
        if (places.isEmpty()) return;
        float edge = 22 * s;
        float room = h - 2 * edge;
        s = Math.max(Math.min(Math.max(s, LEAST), 0.8F), Math.min(s, room / tall));
        float heads = 0;
        for (DebugLook.Place p : places) heads += (hero(r, p.part) ? HERO : HEAD) + SPACE;
        int[] shown = DebugText.share(places.stream().mapToInt(p -> r.of(p.part).size()).toArray(), (int) ((room / s - heads + SPACE) / LINE));
        Type name = Style.DETAIL.at(s);
        Type value = Style.VALUE.at(s);
        float gap = 14 * s;
        float names = 0;
        float values = 0;
        for (DebugLook.Place p : places) {
            for (Line l : r.of(p.part)) {
                names = Math.max(names, name.width(l.label()));
                values = Math.max(values, wide(value, l, s));
            }
        }
        float most = w * SIDE - edge;
        names = Math.min(names, most * 0.5F);
        float wide = Math.min(most, Math.max(held[right ? 1 : 0], names + (names > 0 ? gap : 0) + values));
        held[right ? 1 : 0] = wide;
        float from = right ? x + w - edge - wide : x + edge;
        float bottom = y + h - edge;
        ink.fade(in);
        ink.move((1 - in) * (right ? 26 : -26) * s, 0);
        float base = y + edge;
        for (int k = 0; k < places.size(); k++) {
            DebugLook.Place p = places.get(k);
            List<Line> lines = r.of(p.part);
            boolean hero = hero(r, p.part);
            float head = (hero ? HERO : HEAD) * s;
            // Sem espaço nem para uma linha, a parte inteira fica de fora
            int fit = Math.min(shown[k], (int) ((bottom - base - head) / (LINE * s) + 0.01F));
            if (fit < 1 && !(hero && bottom - base >= head)) break;
            fit = Math.max(0, fit);
            if (look.back > 0) ink.round(from - 11 * s, base - 5 * s, wide + 22 * s, head + fit * LINE * s + 9 * s, 9 * s, Colors.argb(look.back, Colors.BLACK));
            if (hero) {
                Type big = Style.HERO.at(s);
                String fps = "" + r.fps();
                ink.shaded(big, fps, from, base + 32 * s, Colors.argb(1, DebugText.speed(r.fps())));
                ink.shaded(name, t("quadros por segundo", "frames per second"), from + big.width(fps) + 8 * s, base + 32 * s, Colors.argb(0.8, Colors.WHITE));
            } else ink.shaded(value, p.part.label(), from, base + 14 * s, Colors.argb(1, Colors.WHITE));
            base += head;
            for (int i = 0; i < fit; i++) {
                Line l = lines.get(i);
                float at = base + 14 * s;
                if (i == fit - 1 && fit < lines.size()) {
                    ink.shaded(name, "+" + (lines.size() - i), from, at, Colors.argb(0.7, Colors.WHITE));
                } else {
                    ink.shaded(name, name.fit(l.label(), names), from, at, Colors.argb(0.66, Colors.WHITE));
                    boolean bare = l.label().isEmpty();
                    pieces(ink, value, l, from + (bare || names == 0 ? 0 : names + gap), at, from + wide, p.color == -1 ? 0xF2F2F2 : p.color, s);
                }
                base += LINE * s;
            }
            base += SPACE * s;
        }
    }

    private static boolean hero(Reading r, Part part) { return part == Part.GAME && r.fps() >= 0; }

    private static float wide(Type type, Line l, float s) {
        float all = -8 * s;
        for (Piece p : l.value()) all += type.width(p.text()) + 8 * s;
        return all;
    }

    private static void pieces(Ink ink, Type type, Line l, float x, float base, float end, int color, float s) {
        for (Piece p : l.value()) {
            if (x >= end - 4 * s) return;
            String text = type.fit(p.text(), end - x + 1);
            ink.shaded(type, text, x, base, p.color() == DebugText.FAINT ? Colors.argb(0.6, Colors.WHITE) : Colors.argb(1, p.color() == DebugText.PLAIN ? color : p.color()));
            x += type.width(text) + 8 * s;
        }
    }

    /** Para os testes: as linhas de uma parte. */
    public static String text(Part part) {
        StringBuilder all = new StringBuilder();
        if (reading != null) for (Line l : reading.of(part)) all.append(l.label()).append(' ').append(l.text()).append('\n');
        return all.toString();
    }

    /** Para os testes: há quanto tempo o F3 foi desenhado, em milésimos. */
    public static long drawnAgo() { return (System.nanoTime() - drawn) / 1_000_000; }
}
