package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ChatLine;
import com.exemplo.paivapack.core.ChatLine.Channel;
import com.exemplo.paivapack.core.ChatSearch;
import com.exemplo.paivapack.core.ChatSearch.Folded;
import com.exemplo.paivapack.core.ChatSearch.Hits;
import com.exemplo.paivapack.core.ChatSearch.Query;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/** Ctrl+F no chat do próprio jogo: uma faixa acima do campo de escrever, com a letra do jogo. O que estava escrito fica lá. */
public final class ChatFind {
    /** @param who quem falou, ou vazio */
    private record Known(String text, Folded folded, String who, Channel channel) { }

    private record Spot(String name, int x, int y, int w, int h, Runnable act) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    /** Uma letra da linha com a cor dela. */
    private record Glyph(int point, Style style) { }

    private static final List<Channel> CHANNELS = new ArrayList<>();
    private static final int HIGH = 13;
    private static final int GRAY = 0xFFAAAAAA;
    private static final int WHITE = 0xFFFFFFFF;

    static {
        CHANNELS.add(null);
        CHANNELS.addAll(List.of(Channel.PUBLIC, Channel.PARTY, Channel.GUILD, Channel.COOP, Channel.PRIVATE));
    }

    /** Nulo com a busca fechada. */
    private static Input input;
    private static int channel;
    private static int before;
    private static final Hits<GuiMessage> hits = new Hits<>();
    private static Map<GuiMessage, Known> known = new IdentityHashMap<>();
    private static final List<Spot> spots = new ArrayList<>();
    private static int ticks;

    private ChatFind() { }

    private static boolean on() { return PaivaPack.config().chatFind && !ChatView.on(); }

    private static ChatLines game() { return (ChatLines) Minecraft.getInstance().gui.hud.getChat(); }

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !on() || !key(event));
            ScreenKeyboardEvents.allowCharType(screen).register((s, event) -> {
                if (!on() || input == null) return true;
                String old = input.text();
                input.type(event.codepointAsString());
                changed(old);
                return false;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !on() || !click(event));
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (on()) draw(g, s.width, s.height, mx, my); });
            ScreenEvents.remove(screen).register(s -> forget());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (input != null && ++ticks % 5 == 0) search(); });
    }

    private static void forget() {
        input = null;
        known = new IdentityHashMap<>();
        hits.reset();
    }

    // ---- procurar

    private static void open() {
        if (input != null) return;
        input = new Input("", 80);
        before = game().paivapack$scroll();
    }

    /** O rascunho nunca foi tocado; só a rolagem precisa voltar. */
    private static void close() {
        forget();
        game().paivapack$scroll(before);
    }

    private static void changed(String old) {
        if (input.text().equals(old)) return;
        hits.reset();
        search();
        show();
    }

    private static void step(int by) {
        hits.step(by);
        show();
    }

    /** O histórico é o do jogo: o que o F3+D limpa ou o servidor apaga some daqui também. */
    private static void search() {
        Query q = ChatSearch.query(input.text());
        List<GuiMessage> found = new ArrayList<>();
        if (!q.empty()) {
            ChatLines game = game();
            Map<GuiMessage, Known> now = new IdentityHashMap<>();
            for (GuiMessage m : game.paivapack$all()) {
                Known k = known.get(m);
                if (k == null) k = read(m);
                now.put(m, k);
                if (CHANNELS.get(channel) != null && CHANNELS.get(channel) != k.channel) continue;
                if (ChatSearch.matches(k.folded, k.who, q) && game.paivapack$allowed(m)) found.add(m);
            }
            known = now;
        }
        hits.update(found);
    }

    private static Known read(GuiMessage m) {
        String text = m.content().getString();
        ChatLine line = ChatLine.read(Texts.plain(m.content()), n -> true);
        return new Known(text, ChatSearch.fold(text), line.player() ? line.name() : "", line.channel());
    }

    /** Rola até o resultado aparecer, no meio do chat. */
    private static void show() {
        ChatLines game = game();
        List<GuiMessage.Line> lines = game.paivapack$lines();
        GuiMessage now = hits.now();
        if (now == null) return;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).parent() != now) continue;
            int page = game.paivapack$page(), scroll = game.paivapack$scroll();
            if (i < scroll || i >= scroll + page) game.paivapack$scroll(i - page / 2);
            return;
        }
    }

    // ---- teclas e mouse

    private static boolean key(KeyEvent event) {
        int key = event.key();
        if (Minecraft.getInstance().hasControlDown() && key == GLFW.GLFW_KEY_F) {
            open();
            return true;
        }
        if (input == null) return false;
        String old = input.text();
        if (event.isSelectAll()) input.selectAll();
        else if (event.isPaste()) input.type(Minecraft.getInstance().keyboardHandler.getClipboard());
        else if (event.isCopy()) Minecraft.getInstance().keyboardHandler.setClipboard(input.selected());
        else switch (key) {
            case GLFW.GLFW_KEY_ESCAPE -> {
                close();
                return true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> step(Minecraft.getInstance().hasShiftDown() ? -1 : 1);
            case GLFW.GLFW_KEY_UP -> step(1);
            case GLFW.GLFW_KEY_DOWN -> step(-1);
            case GLFW.GLFW_KEY_BACKSPACE -> input.erase(-1);
            case GLFW.GLFW_KEY_DELETE -> input.erase(1);
            case GLFW.GLFW_KEY_LEFT -> input.move(-1, Minecraft.getInstance().hasShiftDown());
            case GLFW.GLFW_KEY_RIGHT -> input.move(1, Minecraft.getInstance().hasShiftDown());
            case GLFW.GLFW_KEY_HOME -> input.home(Minecraft.getInstance().hasShiftDown());
            case GLFW.GLFW_KEY_END -> input.end(Minecraft.getInstance().hasShiftDown());
            case GLFW.GLFW_KEY_PAGE_UP, GLFW.GLFW_KEY_PAGE_DOWN -> { return false; }
            default -> { }
        }
        changed(old);
        return true;
    }

    private static boolean click(MouseButtonEvent event) {
        for (Spot s : List.copyOf(spots)) {
            if (!s.has(event.x(), event.y())) continue;
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) s.act.run();
            return true;
        }
        return false;
    }

    // ---- desenhar

    private static void draw(GuiGraphicsExtractor g, int width, int height, int mx, int my) {
        spots.clear();
        Font font = Minecraft.getInstance().font;
        if (input == null) {
            lens(g, width - 13, height - 12, mx, my);
            return;
        }
        marks(g, font, height);
        int y = height - 15 - HIGH, end = width - 2;
        g.fill(2, y, end, y + HIGH, 0xC0000000);
        spots.add(new Spot("faixa", 2, y, end - 2, HIGH, () -> { }));
        end = word(g, font, "fechar", "x", end - 4, y, mx, my, ChatFind::close);
        end = word(g, font, "canal", name(CHANNELS.get(channel)), end - 8, y, mx, my, () -> {
            channel = (channel + 1) % CHANNELS.size();
            hits.reset();
            search();
            show();
        });
        end = word(g, font, "novo", "↓", end - 8, y, mx, my, () -> step(-1));
        end = word(g, font, "antigo", "↑", end - 6, y, mx, my, () -> step(1));
        String count = ChatSearch.query(input.text()).empty() ? "" : hits.size() == 0 ? t("nada", "nothing") : hits.number() + t(" de ", " of ") + hits.size();
        end -= 8 + font.width(count);
        g.text(font, count, end, y + 3, hits.size() == 0 ? 0xFFFF7777 : WHITE, true);
        String text = input.text();
        int x = 6, room = end - 12;
        if (text.isEmpty()) g.text(font, font.plainSubstrByWidth(t("Buscar no chat. de:nome mostra só uma pessoa", "Search the chat. from:name shows one person"), room), x + 3, y + 3, GRAY, true);
        int skip = 0;
        while (skip < input.cursor() && font.width(text.substring(skip, input.cursor())) > room - 4) skip++;
        String shown = font.plainSubstrByWidth(text.substring(skip), room);
        if (input.from() != input.to()) {
            int a = Math.clamp(input.from() - skip, 0, shown.length()), b = Math.clamp(input.to() - skip, 0, shown.length());
            g.fill(x + font.width(shown.substring(0, a)), y + 2, x + font.width(shown.substring(0, b)), y + HIGH - 2, 0x806E9BFF);
        }
        g.text(font, shown, x, y + 3, WHITE, true);
        if (System.currentTimeMillis() / 300 % 2 == 0) {
            int at = x + font.width(text.substring(skip, input.cursor()));
            g.fill(at, y + 2, at + 1, y + HIGH - 2, WHITE);
        }
    }

    private static String name(Channel c) {
        return c == null ? t("todos", "all") : switch (c) {
            case PARTY -> "Party";
            case GUILD -> "Guild";
            case COOP -> "Co-op";
            case PRIVATE -> t("privadas", "private");
            default -> t("público", "public");
        };
    }

    private static int word(GuiGraphicsExtractor g, Font font, String id, String text, int end, int y, int mx, int my, Runnable act) {
        int w = font.width(text);
        Spot s = new Spot(id, end - w - 2, y, w + 4, HIGH, act);
        spots.addFirst(s);
        g.text(font, text, end - w, y + 3, s.has(mx, my) ? WHITE : GRAY, true);
        return end - w;
    }

    /** Uma lupa de pontinhos no fim do campo de escrever. */
    private static void lens(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        Spot s = new Spot("lupa", x - 2, y - 2, 13, 13, ChatFind::open);
        spots.add(s);
        int color = s.has(mx, my) ? WHITE : 0xB0FFFFFF;
        g.fill(x + 1, y, x + 5, y + 1, color);
        g.fill(x + 1, y + 5, x + 5, y + 6, color);
        g.fill(x, y + 1, x + 1, y + 5, color);
        g.fill(x + 5, y + 1, x + 6, y + 5, color);
        for (int i = 0; i < 3; i++) g.fill(x + 5 + i, y + 5 + i, x + 7 + i, y + 7 + i, color);
    }

    /** Pinta o trecho achado em cima das linhas à vista; o resultado atual é o mais forte. */
    private static void marks(GuiGraphicsExtractor g, Font font, int height) {
        Query q = ChatSearch.query(input.text());
        if (hits.size() == 0) return;
        ChatLines game = game();
        List<GuiMessage.Line> lines = game.paivapack$lines();
        double scale = game.paivapack$scale();
        int tall = game.paivapack$lineHeight();
        int bottom = (int) Math.floor((height - 40) / scale);
        int from = game.paivapack$scroll(), to = Math.min(lines.size(), from + game.paivapack$page());
        g.pose().pushMatrix();
        g.pose().scale((float) scale, (float) scale);
        g.pose().translate(4, 0);
        for (int i = from; i < to;) {
            GuiMessage m = lines.get(i).parent();
            int first = i, last = i;
            while (first > 0 && lines.get(first - 1).parent() == m) first--;
            while (last + 1 < lines.size() && lines.get(last + 1).parent() == m) last++;
            i = last + 1;
            Known k = known.get(m);
            if (k == null || !ChatSearch.matches(k.folded, k.who, q) || CHANNELS.get(channel) != null && CHANNELS.get(channel) != k.channel) continue;
            boolean current = m == hits.now();
            int color = current ? 0x80FFC83D : 0x40FFC83D;
            if (current) {
                int a = Math.max(first, from), b = Math.min(last, to - 1);
                g.fill(-4, bottom - (b - from + 1) * tall, -2, bottom - (a - from) * tall, 0xFFFFC83D);
            }
            List<int[]> ranges = ChatSearch.find(k.folded, q.what());
            int start = 0;
            for (int n = last; n >= first; n--) { // a última da lista é a primeira linha da mensagem
                List<Glyph> glyphs = new ArrayList<>();
                StringBuilder text = new StringBuilder();
                lines.get(n).content().accept((at, style, point) -> {
                    glyphs.add(new Glyph(point, style));
                    text.appendCodePoint(point);
                    return true;
                });
                int[] where = ChatSearch.align(k.text, text.toString(), start);
                start = where[text.length()];
                if (n < from || n >= to) continue;
                int y = bottom - (n - from + 1) * tall;
                paint(glyphs, where, ranges, (a, b) -> g.fill(width(font, glyphs, a), y, width(font, glyphs, b), y + tall, color));
            }
        }
        g.pose().popMatrix();
    }

    private static void paint(List<Glyph> glyphs, int[] where, List<int[]> ranges, BiConsumer<Integer, Integer> fill) {
        int begin = -1;
        for (int n = 0, at = 0; n <= glyphs.size(); n++) {
            int letter = n < glyphs.size() ? where[at] : -1;
            boolean in = letter >= 0 && ranges.stream().anyMatch(r -> letter >= r[0] && letter < r[1]);
            if (in && begin < 0) begin = n;
            if (!in && begin >= 0) {
                fill.accept(begin, n);
                begin = -1;
            }
            if (n < glyphs.size()) at += Character.charCount(glyphs.get(n).point);
        }
    }

    private static int width(Font font, List<Glyph> glyphs, int count) {
        FormattedCharSequence part = sink -> {
            for (int i = 0; i < count; i++) if (!sink.accept(i, glyphs.get(i).style, glyphs.get(i).point)) return false;
            return true;
        };
        return font.width(part);
    }

    // ---- para os testes

    /** O meio de um botão, em pontos da interface. */
    public static double[] spot(String name) { return spots.stream().filter(s -> s.name.equals(name)).findFirst().map(s -> new double[] {s.x + s.w / 2.0, s.y + s.h / 2.0}).orElse(null); }

    /** "3 de 18: a mensagem", ou nulo com a busca fechada. */
    public static String state() { return input == null ? null : hits.number() + "/" + hits.size() + (hits.now() == null ? "" : ": " + hits.now().content().getString()); }
}
