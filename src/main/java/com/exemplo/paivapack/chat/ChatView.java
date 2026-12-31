package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.performance.Background;
import com.exemplo.paivapack.core.ChatLine;
import com.exemplo.paivapack.core.ChatLine.Channel;
import com.exemplo.paivapack.core.ChatSearch;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.core.Translation;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.mixin.EditBoxAccessor;
import com.exemplo.paivapack.mixin.SuggestionListAccessor;
import com.exemplo.paivapack.mixin.SuggestionsAccessor;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.multiplayer.RestrictionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.lwjgl.glfw.GLFW;

/** O chat novo: a letra dos painéis, um risco de cor por canal, abas, busca e o campo de escrever. Fechado, não tem fundo nenhum. */
public final class ChatView {
    public static final int KEPT = 600;
    /** Com o histórico longo. Só o que está à vista é desenhado. */
    public static final int LONG = 10_000;

    private enum Tab {
        ALL(null), PLAYERS(null), PARTY(Channel.PARTY), GUILD(Channel.GUILD), COOP(Channel.COOP), PRIVATE(Channel.PRIVATE), DROPS(Channel.DROP);

        final Channel channel;

        Tab(Channel channel) { this.channel = channel; }

        String word() {
            return switch (this) {
                case ALL -> t("Tudo", "All");
                case PLAYERS -> t("Jogadores", "Players");
                case PARTY -> "Party";
                case GUILD -> "Guild";
                case COOP -> "Co-op";
                case PRIVATE -> t("Privadas", "Private");
                case DROPS -> "Drops";
            };
        }

        boolean has(ChatEntry e) {
            return this == ALL || (this == PLAYERS ? e.line.player() : e.line.channel() == channel);
        }
    }

    private record Spot(String name, float x, float y, float w, float h, Runnable action) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    /** O que não é letra do mod: rostos e símbolos do jogo, desenhados depois. */
    private record Extra(ChatEntry face, ChatEntry.Piece piece, float x, float y, float alpha) { }

    /** Uma mensagem no lugar em que está agora. */
    private record Placed(ChatEntry entry, ChatEntry.Shape shape, float y) { }

    private static final long LIFE = 10_000;
    private static final long FADE = 900;
    private static final long ENTER = 260;
    /** Mensagens seguidas da mesma pessoa, sem repetir o nome. */
    private static final long GROUP = 60_000;
    private static final int HUD_LINES = 11;
    private static final int PARTNERS = 5;
    private static final float GUTTER = 30;
    private static final float FACE = 18;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private static final Ink back = new Ink();
    private static final Ink ink = new Ink();
    private static final Ink above = new Ink();
    private static final List<Extra> extras = new ArrayList<>();
    private static final List<Spot> spots = new ArrayList<>();
    private static final Map<Channel, Integer> unread = new EnumMap<>(Channel.class);

    private static List<ChatEntry> entries = new ArrayList<>();
    private static List<ChatEntry> shown = List.of();
    /** Muda a cada mensagem que entra ou sai. */
    private static int version;
    private static int shownFor = -1;

    private static float s;
    private static float z;
    private static float w;
    private static float h;
    private static float mx;
    private static float my;
    private static float left;
    private static float wide;
    private static float bottom;
    private static long lastFrame;
    private static float seconds;
    /** Quanto a lista ainda precisa subir por causa da mensagem que acabou de chegar. */
    private static float rise;
    private static int riseFor;

    private static Tab tab = Tab.ALL;
    private static String partner = "";
    private static Input search;
    private static float scroll;
    private static float scrollTo;
    private static float furthest;
    private static ChatEntry anchor;
    private static int late;
    private static long openedAt;
    private static boolean opened;
    private static ChatEntry over;
    /** A mensagem embaixo do mouse, mesmo com os botões presos em outra. */
    private static ChatEntry pointed;
    private static ChatEntry.Piece overPiece;
    private static long copiedAt;
    private static boolean sizing;
    private static boolean railing;
    private static boolean marking;
    private static int skip;
    private static float typeX;
    private static long stillKey;
    private static boolean typed;
    /** O que foi para o tradutor, o que voltou, e se ainda está esperando. */
    private static String wrote = "";
    private static String became = "";
    private static boolean translating;
    /** O que os outros vão entender, no seu idioma. Nulo enquanto confere, vazio se não deu para conferir. */
    private static String check;
    private static boolean doubt;
    /** A mensagem em que você clicou: os botões ficam nela até clicar fora. */
    private static ChatEntry chosen;
    /** Os botões da mensagem no último quadro: de quem são e onde estavam. */
    private static ChatEntry tooled;
    private static float toolsX;
    private static float toolsY;
    private static float toolsW;

    private ChatView() { }

    public static boolean on() { return PaivaPack.config().newChat; }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on()) {
                forget();
                return;
            }
            sync();
            if (opened && !(mc.gui.screen() instanceof ChatScreen)) close();
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof ChatScreen chat)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !on() || !click(chat, event));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                if (sizing) PaivaPack.config().save();
                sizing = marking = railing = false;
                return true;
            });
            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> !on() || !drag(chat));
            ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, sx, sy) -> !on() || !wheel(chat, sy));
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !on() || !key(event));
            ScreenKeyboardEvents.allowCharType(screen).register((s, event) -> {
                if (!on() || search == null) return true;
                search.type(event.codepointAsString());
                refilter();
                return false;
            });
        });
        // A aba escolhida diz para onde vai o que você escreveu, e isso aparece ao lado do campo
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (on() && typed && alone()) {
                // Sem ninguém escolhido, a mensagem iria para o chat público
                Alerts.show(t("Escolha com quem falar", "Pick who to talk to"), Colors.DANGER);
                return false;
            }
            String command = on() && typed ? target() : "";
            if (command.isEmpty()) return true;
            KeyCommands.send(command + message);
            return false;
        });
    }

    /** Verdadeiro só enquanto o jogo manda o que foi escrito no campo do chat. */
    public static void typed(boolean now) { typed = now; }

    /** Para os testes. */
    public static boolean typing() { return typed; }

    /** Na aba das privadas, sem ninguém escolhido. */
    private static boolean alone() { return KeyCommands.onHypixel() && tab == Tab.PRIVATE && partner.isEmpty(); }

    private static String target() { return KeyCommands.onHypixel() && tab.channel != null ? ChatLine.command(tab.channel, partner) : ""; }

    // ---- as mensagens

    private static ChatLines game() { return (ChatLines) Minecraft.getInstance().gui.hud.getChat(); }

    /** O jogo é quem guarda as mensagens: aqui só se acompanha o que entrou e o que saiu. */
    private static void sync() {
        List<GuiMessage> all = game().paivapack$all();
        if (same(all)) return;
        int fresh = fresh(all);
        if (fresh > 0) {
            List<ChatEntry> now = new ArrayList<>(all.size());
            for (int i = 0; i < fresh; i++) {
                ChatEntry e = new ChatEntry(all.get(i));
                arrived(e);
                now.add(e);
            }
            now.addAll(entries.subList(0, all.size() - fresh));
            entries = now;
            version++;
            return;
        }
        Map<GuiMessage, ChatEntry> old = new IdentityHashMap<>();
        for (ChatEntry e : entries) old.put(e.message, e);
        List<ChatEntry> now = new ArrayList<>(all.size());
        boolean any = !entries.isEmpty() || all.size() < 20;
        for (GuiMessage m : all) {
            ChatEntry e = old.get(m);
            if (e == null) {
                e = new ChatEntry(m);
                if (any) arrived(e);
            }
            now.add(e);
        }
        entries = now;
        version++;
    }

    /** Quantas chegaram, se o resto continua igual: é quase sempre o caso, e evita refazer a lista inteira. Senão, 0. */
    private static int fresh(List<GuiMessage> all) {
        if (entries.isEmpty()) return 0;
        for (int k = 1; k < Math.min(9, all.size()); k++) {
            if (all.get(k) != entries.getFirst().message) continue;
            if (all.size() - k > entries.size()) return 0;
            for (int i = 0; i < all.size() - k; i++) if (all.get(k + i) != entries.get(i).message) return 0;
            return k;
        }
        return 0;
    }

    /** O servidor também apaga mensagens do meio da lista, trocando uma por outra: a contagem sozinha não basta. */
    private static boolean same(List<GuiMessage> all) {
        if (all.size() != entries.size()) return false;
        for (int i = 0; i < all.size(); i++) if (all.get(i) != entries.get(i).message) return false;
        return true;
    }

    /** Com o chat novo desligado nada fica guardado, para ele não avisar de tudo de uma vez quando voltar. */
    private static void forget() {
        if (entries.isEmpty() && !opened) return;
        entries = new ArrayList<>();
        shown = List.of();
        version++;
        close();
    }

    private static void arrived(ChatEntry e) {
        Channel channel = e.line.channel();
        if (channel == Channel.PRIVATE && (partner.isEmpty() || !opened && tab != Tab.PRIVATE)) partner = e.line.name();
        if (!e.line.mine() && ChatEntry.color(channel) >= 0 && !(opened && tab.channel == channel)) unread.merge(channel, 1, Integer::sum);
        if (opened && scroll > 1 && tab.has(e)) late++;
        if (PaivaPack.config().translate && PaivaPack.config().translateAll && ChatEntry.color(channel) >= 0 && channel != Channel.DROP && !e.line.mine()
                && !e.line.name().equals(Minecraft.getInstance().getUser().getName()) && Translation.foreign(e.said(), Words.english())) translate(e, true);
        if (e.mention) Minecraft.getInstance().getSoundManager().play(Background.loud(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1.5F)));
    }

    private static void refilter() {
        shownFor = -1;
        scroll = scrollTo = 0;
        late = 0;
        anchor = null;
    }

    private static void filter() {
        if (shownFor == version) return;
        shownFor = version;
        ChatSearch.Query find = ChatSearch.query(search == null ? "" : search.text());
        ChatLines game = game();
        List<ChatEntry> now = new ArrayList<>();
        for (ChatEntry e : entries) {
            if (!tab.has(e) || tab == Tab.PRIVATE && !partner.isEmpty() && !e.line.name().equals(partner)) continue;
            if (!find.empty() && !e.found(find) || !game.paivapack$allowed(e.message)) continue;
            now.add(e);
        }
        shown = now;
    }

    private static List<String> partners() {
        List<String> names = new ArrayList<>();
        for (ChatEntry e : entries) {
            if (e.line.channel() != Channel.PRIVATE || names.contains(e.line.name())) continue;
            names.add(e.line.name());
            if (names.size() == PARTNERS) break;
        }
        return names;
    }

    // ---- o lugar na tela

    private static void measure() {
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        long now = System.nanoTime();
        seconds = Math.min(0.1F, (now - lastFrame) / 1e9F);
        lastFrame = now;
        s = Ink.scale();
        z = s * (float) (Math.clamp(mc.options.chatScale().get(), 0.6, 1) * PaivaPack.config().chatSize);
        w = window.getWidth();
        h = window.getHeight();
        mx = (float) (mc.mouseHandler.xpos() * w / window.getScreenWidth());
        my = (float) (mc.mouseHandler.ypos() * h / window.getScreenHeight());
        left = Math.round(24 * s);
        wide = Math.min(PaivaPack.config().chatWide * s, w * 0.5F);
        bottom = h - Math.max(40 * window.getGuiScale(), 96 * s); // acima da barra de itens, no mesmo lugar aberto ou fechado
    }

    private static float room() { return wide - GUTTER * z - (PaivaPack.config().timestamps ? 46 * z : 0); }

    /** O espaço que o chat fechado pode ocupar, em pontos reais: {de cima, até embaixo, largura a partir da borda}. Os painéis desviam dele. */
    public static int[] zone() {
        measure();
        return new int[] {(int) (bottom - HUD_LINES * 21 * z), (int) bottom, (int) (left + wide + 12 * s)};
    }

    private static boolean head(List<ChatEntry> list, int i) { return i + 1 >= list.size() || !list.get(i).follows(list.get(i + 1), GROUP); }

    // ---- fechado

    public static void closed(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (ChatPeek.on() || mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN || mc.gui.screen() instanceof Curtain c && c.closed()) return;
        sync();
        if (entries.isEmpty()) return;
        long now = System.currentTimeMillis();
        long until = Long.MIN_VALUE;
        List<Placed> visible = new ArrayList<>();
        ChatLines game = game();
        measure();
        float room = room();
        float used = 0;
        boolean moving = false;
        float most = HUD_LINES * 21 * z;
        List<Float> alphas = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            ChatEntry e = entries.get(i);
            // O nome fica enquanto a última mensagem do grupo estiver na tela
            until = Math.max(e.at + LIFE, i > 0 && entries.get(i - 1).follows(e, GROUP) ? until : 0);
            if (now >= until) {
                if (now > e.at + 2 * GROUP) break;
                continue;
            }
            if (!game.paivapack$allowed(e.message)) continue;
            ChatEntry.Shape shape = e.shape(head(entries, i), z, room);
            if (used + shape.height() > most && used > 0) break;
            used += shape.height();
            float alpha = Math.min(1, (until - now) / (float) FADE) * Ease.expoOut((now - e.at) / (float) ENTER);
            moving |= alpha < 1;
            visible.add(new Placed(e, shape, used));
            alphas.add(alpha);
        }
        if (visible.isEmpty()) return;
        rise(visible.getFirst());
        moving |= rise > 0;
        float strength = (float) (mc.options.chatOpacity().get() * 0.9 + 0.1);
        long key = java.util.Objects.hash(version, visible.size(), used, w, h, z, room, strength, Atlas.generation());
        if (moving || key != stillKey) {
            extras.clear();
            ink.start();
            for (int i = 0; i < visible.size(); i++) {
                Placed p = visible.get(i);
                paint(p.entry, p.shape, bottom - p.y + rise, alphas.get(i) * strength, true, ink, List.of());
            }
            // Parado, o desenho pronto serve para os próximos quadros
            stillKey = moving ? 0 : java.util.Objects.hash(version, visible.size(), used, w, h, z, room, strength, Atlas.generation());
        }
        ink.show(g);
        extras(g);
    }

    /** A mensagem nova empurra as outras com calma, em vez de pular. */
    private static void rise(Placed first) {
        if (riseFor != version) {
            riseFor = version;
            if (System.currentTimeMillis() - first.entry.at < ENTER) rise = Math.min(60 * z, rise + first.shape.height());
        }
        rise = Ease.follow(rise, 0, seconds, 16);
        if (rise < 0.5F) rise = 0;
    }

    /** @param shade com a sombra que deixa a letra legível em cima do mundo */
    private static void paint(ChatEntry e, ChatEntry.Shape shape, float y, float alpha, boolean shade, Ink to, List<int[]> marks) {
        float x = left + GUTTER * z;
        if (e.blank || alpha <= 0) return;
        to.fade(alpha);
        if (e.rule) {
            to.rect(x, y + 8 * z, room(), Math.max(1, Math.round(z)), Colors.argb(0.3, e.color()));
            to.fade(1);
            return;
        }
        float top = y + shape.rows().getFirst().base() - 15 * z;
        int channel = ChatEntry.color(e.line.channel());
        boolean named = !shape.rows().getFirst().pieces().isEmpty() && e.line.said() && shape.rows().getFirst().base() > 20 * z;
        if (channel >= 0 || e.mention) to.rect(left, top + (named ? 0 : -1 * z), Math.max(2, Math.round(2 * z)), y + shape.height() - top, Colors.argb(e.mention ? 1 : 0.8, e.mention ? Colors.READY : channel));
        if (named && e.line.player() && PaivaPack.config().chatFaces) face(e, top, alpha, to);
        for (ChatEntry.Row row : shape.rows()) {
            float base = y + row.base();
            for (ChatEntry.Piece p : row.pieces()) piece(e, p, x + shape.indent(), base, alpha, shade, to, marks);
        }
        if (PaivaPack.config().timestamps && (named || !e.line.said())) {
            Type small = Style.LABEL.at(z);
            String clock = clock(e);
            if (shade) to.shaded(small, clock, left + wide - small.width(clock), y + shape.rows().getFirst().base(), Colors.argb(0.9, Colors.DIM));
            else to.text(small, clock, left + wide - small.width(clock), y + shape.rows().getFirst().base(), Colors.argb(0.9, Colors.DIM));
        }
        to.fade(1);
    }

    private static String clock(ChatEntry e) { return CLOCK.format(Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault())); }

    private static void face(ChatEntry e, float top, float alpha, Ink to) {
        float x = left + 6 * z;
        float y = top + 1 * z;
        if (e.face != null) {
            extras.add(new Extra(e, null, x, y, alpha));
            return;
        }
        Type type = Style.LABEL.at(z);
        String letter = e.line.name().substring(0, 1).toUpperCase(Locale.ROOT);
        to.round(x, y, FACE * z, FACE * z, FACE * z / 2, Colors.argb(0.24, e.color()));
        to.text(type, letter, x + (FACE * z - type.width(letter)) / 2, y + FACE * z / 2 + 4.6F * z, Colors.argb(1, e.color()));
    }

    private static void piece(ChatEntry e, ChatEntry.Piece p, float x, float base, float alpha, boolean shade, Ink to, List<int[]> marks) {
        x += p.x();
        boolean hot = p == overPiece && e == over;
        if (p.pill()) {
            float tall = 21 * z;
            float y = base - 15.5F * z;
            if (hot) to.round(x, y, p.w(), tall, tall / 2, Colors.argb(1, p.rgb()));
            else {
                if (shade) to.round(x, y, p.w(), tall, tall / 2, Colors.argb(0.35, Colors.BLACK));
                to.ring(x, y, p.w(), tall, tall / 2, Math.max(1, Math.round(z)), Colors.argb(0.75, p.rgb()));
            }
            to.text(p.type(), p.text(), x + 11 * z, base - 0.5F * z, hot ? 0xFF000000 : Colors.argb(1, p.rgb()));
            return;
        }
        if (p.game() == null && p.text().length() == p.to() - p.from()) for (int[] m : marks) {
            int from = Math.max(m[0], p.from()) - p.from(), end = Math.min(m[1], p.to()) - p.from(); // um trecho pode atravessar pedaços de cores diferentes
            if (from >= end) continue;
            back.round(x + p.type().width(p.text().substring(0, from)) - 2 * z, base - 14 * z, p.type().width(p.text().substring(from, end)) + 4 * z, 19 * z, 4 * z, Colors.argb(0.26, Colors.READY));
        }
        int rgb = Colors.argb(1, p.rgb());
        if (p.game() != null) extras.add(new Extra(null, p, x, base - 7 * ChatEntry.gameScale(z), alpha));
        else if (shade) to.shaded(p.type(), p.text(), x, base, rgb);
        else to.text(p.type(), p.text(), x, base, rgb);
        var style = p.style();
        if (style == null) return;
        boolean link = style.getClickEvent() != null;
        if (style.isUnderlined() || link && hot) to.rect(x, base + 3 * z, p.w(), Math.max(1, Math.round(z)), Colors.argb(hot ? 0.9 : 0.45, p.rgb()));
        if (style.isStrikethrough()) to.rect(x, base - 5 * z, p.w(), Math.max(1, Math.round(z)), rgb);
    }

    private static void extras(GuiGraphicsExtractor g) {
        if (extras.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float gui = mc.getWindow().getGuiScale();
        for (Extra e : extras) {
            float scale = (e.face != null ? FACE * z / 8 : ChatEntry.gameScale(z)) / gui;
            g.pose().pushMatrix();
            g.pose().translate(Math.round(e.x) / gui, Math.round(e.y) / gui);
            g.pose().scale(scale);
            if (e.face != null) PlayerFaceExtractor.extractRenderState(g, e.face.face.getSkin(), 0, 0, 8, Colors.argb(e.alpha, Colors.WHITE));
            else g.text(mc.font, e.piece.game(), 0, 0, Colors.argb(e.alpha, e.piece.rgb()), true);
            g.pose().popMatrix();
        }
    }

    // ---- espiado com um menu aberto

    private static final Ink peek = new Ink();
    private static float peekUp;
    private static float peekTo;
    private static float peekMost;
    private static long peekAt;

    static void peekStart() {
        peekUp = peekTo = 0;
        peekAt = System.nanoTime();
    }

    static void peekScroll(double by) { peekTo = Math.clamp(peekTo + (float) by * 84 * s, 0, peekMost); }

    static void peek(GuiGraphicsExtractor g) {
        measure();
        sync();
        peekUp = Ease.follow(peekUp, peekTo, seconds, 18);
        float in = Ease.expoOut((System.nanoTime() - peekAt) / 1e9F / 0.25F);
        float top = 40 * s;
        float base = h - 40 * s;
        ChatLines game = game();
        extras.clear();
        peek.start();
        peek.rect(0, 0, w, h, Colors.argb(0.88 * in, Colors.BLACK));
        peek.clip(0, top, w, base - top);
        float room = room();
        float used = -peekUp;
        boolean all = true;
        for (int i = 0; i < entries.size(); i++) {
            ChatEntry e = entries.get(i);
            if (!game.paivapack$allowed(e.message)) continue;
            if (used > base - top + 400 * s) {
                all = false;
                break;
            }
            ChatEntry.Shape shape = e.shape(head(entries, i), z, room);
            used += shape.height();
            float y = base - used;
            if (used > 0 && y < base && y + shape.height() > top) paint(e, shape, y, in * Math.clamp((y + shape.height() - top) / (30 * s), 0, 1), false, peek, List.of());
        }
        peekMost = Math.max(0, used + peekUp - (base - top) + (all ? 0 : 400 * s));
        peek.noClip();
        g.nextStratum();
        peek.show(g);
        extras(g);
        stillKey = 0; // o chat fechado refaz o desenho dele, já que os rostos são da mesma lista
    }

    // ---- aberto

    private static void close() {
        opened = sizing = marking = railing = false;
        search = null;
        unread.clear();
        overPiece = null;
        over = chosen = null;
        stillKey = 0;
        refilter();
    }

    public static void open(GuiGraphicsExtractor g, ChatScreen screen, int mouseX, int mouseY, float delta) {
        ChatTyping typing = (ChatTyping) screen;
        measure();
        sync();
        if (!opened) {
            opened = true;
            openedAt = System.nanoTime();
            refilter();
        }
        filter();
        if (tab.channel != null) unread.remove(tab.channel);
        float in = Ease.expoOut((System.nanoTime() - openedAt) / 1e9F / 0.4F);
        float tall = Math.clamp(PaivaPack.config().chatTall * s, 140 * s, bottom - 110 * s);
        float top = bottom - tall;
        spots.clear();
        extras.clear();
        back.start();
        ink.start();
        above.start();
        back.veil(0, top - 230 * s, left + wide + 330 * s, h - top + 230 * s, 380 * s, Colors.argb(0.62 * in, Colors.BLACK));
        list(top, in);
        nav(top, in);
        corner(top);
        write(typing, in);
        back.show(g);
        ink.show(g);
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        g.enableScissor(0, (int) Math.ceil(top / gui), g.guiWidth(), (int) (bottom / gui) + 1);
        extras(g);
        g.disableScissor();
        above.show(g);
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget != typing.paivapack$input()) widget.extractRenderState(g, mouseX, mouseY, delta);
        }
        if (overPiece != null && overPiece.style() != null) hint(g, overPiece.style().getHoverEvent(), mouseX, mouseY);
    }

    private static void hint(GuiGraphicsExtractor g, HoverEvent event, int x, int y) {
        var font = Minecraft.getInstance().font;
        switch (event) {
            case HoverEvent.ShowText text -> g.setTooltipForNextFrame(font, font.split(text.value(), Math.max(g.guiWidth() / 2, 200)), x, y);
            case HoverEvent.ShowItem item -> g.setTooltipForNextFrame(font, item.item().create(), x, y);
            case HoverEvent.ShowEntity entity -> g.setComponentTooltipForNextFrame(font, entity.entity().getTooltipLines(), x, y);
            case null, default -> { }
        }
    }

    private static boolean spot(String name, float x, float y, float width, float height, Runnable action) {
        spots.add(new Spot(name, x, y, width, height, action));
        return inside(x, y, width, height);
    }

    private static boolean inside(float x, float y, float width, float height) { return mx >= x && mx < x + width && my >= y && my < y + height; }

    private static float word(String name, String text, float x, float base, boolean on, float alpha, Runnable action) {
        Type type = Style.BODY.at(s);
        float width = type.width(text);
        boolean hot = spot(name, x - 6 * s, base - 19 * s, width + 12 * s, 27 * s, action);
        ink.shaded(type, text, x, base, Colors.argb(alpha, on || hot ? Colors.WHITE : 0xC4C4C4));
        return x + width;
    }

    private static void list(float top, float in) {
        float room = room();
        scrollTo = Math.clamp(scrollTo, 0, Math.max(0, furthest));
        // Quem está lendo mais acima não vê a lista andar quando chega mensagem
        if (anchor != null && scrollTo > 1 && !shown.isEmpty() && shown.getFirst() != anchor && shown.contains(anchor)) {
            float added = 0;
            for (int i = 0; i < shown.size() && shown.get(i) != anchor; i++) added += shown.get(i).shape(head(shown, i), z, room).height();
            scroll += added;
            scrollTo += added;
        }
        anchor = shown.isEmpty() ? null : shown.getFirst();
        scroll = Ease.follow(scroll, scrollTo, seconds, 18);
        if (scroll < 1) late = 0;
        ChatSearch.Query find = ChatSearch.query(search == null ? "" : search.text());
        ink.clip(0, top, w, bottom - top + 4 * s);
        back.clip(0, 0, w, h);
        over = pointed = null;
        overPiece = null;
        boolean busy = sizing || marking || railing || inside(0, bottom + 4 * s, w, h);
        // Os botões ficam por cima da mensagem de cima: com o mouse neles, continuam sendo da mesma mensagem
        ChatEntry held = !busy && tooled != null && inside(toolsX, toolsY, toolsW, 26 * s) ? tooled : null;
        float below = -scroll;
        float view = bottom - top;
        int laid = 0;
        List<Placed> visible = new ArrayList<>();
        for (int i = 0; i < shown.size() && below < view + 1200 * s; i++, laid++) {
            ChatEntry e = shown.get(i);
            ChatEntry.Shape shape = e.shape(head(shown, i), z, room);
            below += shape.height();
            if (below > 0 && below - shape.height() < view) visible.add(new Placed(e, shape, below));
        }
        furthest = Math.max(0, below + scroll - view + (laid < shown.size() ? 400 * s : 0));
        if (!visible.isEmpty() && scroll < 1) rise(visible.getFirst());
        else rise = 0;
        for (Placed p : visible) {
            float y = bottom - p.y + rise;
            boolean here = held != null ? held == p.entry : inside(left, Math.max(y, top), wide + 20 * s, Math.min(y + p.shape.height(), bottom) - Math.max(y, top));
            if (!busy && !p.entry.blank && !p.entry.rule && here) {
                over = pointed = p.entry;
                for (ChatEntry.Row row : p.shape.rows()) {
                    for (ChatEntry.Piece piece : row.pieces()) {
                        float x = left + GUTTER * z + p.shape.indent() + piece.x();
                        boolean active = piece.style() != null && (piece.style().getClickEvent() != null || piece.style().getHoverEvent() != null || piece.style().getInsertion() != null);
                        if (active && held == null && inside(x, y + row.base() - 16 * z, piece.w(), 22 * z)) overPiece = piece;
                    }
                }
                back.clip(0, top, w, bottom - top);
                back.round(left - 8 * s, y, wide + 16 * s, p.shape.height() + 2 * z, 6 * s, Colors.argb(0.06, Colors.WHITE));
                back.noClip();
            }
        }
        for (Placed p : visible) paint(p.entry, p.shape, bottom - p.y + rise, Math.min(1, (bottom - p.y + p.shape.height() - top) / (30 * s)), true, ink, find.what().isEmpty() ? List.of() : ChatSearch.find(p.entry.folded(), find.what()));
        ink.noClip();
        if (shown.isEmpty()) {
            String nothing = find.empty() ? t("Nada por aqui ainda.", "Nothing here yet.") : t("Nenhuma mensagem com esse texto.", "No message with that text.");
            ink.text(Style.BODY.at(s), nothing, left + GUTTER * z, bottom - 14 * s, Colors.argb(in, Colors.DIM));
        }
        rail(top, view, below + scroll);
        if (chosen != null && visible.stream().anyMatch(p -> p.entry == chosen)) over = chosen;
        else chosen = null;
        tooled = over;
        if (over != null) tools(top, visible);
        if (late > 0) button("late", late + (late == 1 ? t(" nova", " new") : t(" novas", " new")), () -> scrollTo = 0);
        else waiting();
    }

    /** O que o chat do jogo avisa na primeira linha: a conta com o chat limitado, ou mensagens presas pela opção de atraso. */
    private static void waiting() {
        Minecraft mc = Minecraft.getInstance();
        long held = mc.gui.chatListener().queueSize();
        if (held > 0) button("held", held + t(" esperando", " waiting"), () -> mc.gui.chatListener().acceptNextDelayedMessage());
        else if (mc.player != null && mc.player.chatAbilities().hasAnyRestrictions()) {
            button("limited", t("Chat limitado na sua conta", "Chat limited on your account"), () -> mc.gui.setScreen(new RestrictionsScreen(mc.gui.screen(), mc.player.chatAbilities())));
        }
    }

    private static void button(String name, String word, Runnable action) {
        Type type = Style.LABEL.at(s);
        float width = type.width(word) + 28 * s;
        float x = left + (wide - width) / 2;
        spot(name, x, bottom - 34 * s, width, 26 * s, action);
        above.round(x, bottom - 34 * s, width, 26 * s, 13 * s, 0xFFFFFFFF);
        above.text(type, word, x + 14 * s, bottom - 16.4F * s, 0xFF000000);
    }

    private static void rail(float top, float view, float content) {
        if (furthest < 1) return;
        float x = left + wide + 16 * s;
        float length = Math.max(30 * s, view * view / Math.max(view, content));
        float line = Math.max(1, Math.round(s));
        ink.rect(x, top, line, view, Colors.argb(0.13, Colors.WHITE));
        boolean hot = spot("rail", x - 8 * s, top, 17 * s, view - 40 * s, () -> railing = true) || railing;
        if (railing) scrollTo = Math.clamp((1 - (my - top - length / 2) / Math.max(1, view - length)) * furthest, 0, furthest);
        float thick = hot ? Math.max(3, 3 * s) : line;
        ink.rect(x - (thick - line) / 2, top + (view - length) * (1 - Math.min(1, scroll / furthest)), thick, length, Colors.argb(hot ? 1 : 0.8, Colors.WHITE));
    }

    /** O que dá para fazer com a mensagem embaixo do mouse, no canto dela. */
    private static void tools(float top, List<Placed> visible) {
        Placed p = visible.stream().filter(v -> v.entry == over).findFirst().orElseThrow();
        Type type = Style.LABEL.at(s);
        List<String> words = new ArrayList<>(List.of(clock(over)));
        words.add(System.currentTimeMillis() - copiedAt < 1200 ? t("Copiado", "Copied") : t("Copiar", "Copy"));
        boolean person = over.line.player() && !over.line.name().equals(Minecraft.getInstance().getUser().getName()) && KeyCommands.onHypixel();
        if (person) words.add(t("Privado", "Private"));
        boolean foreign = PaivaPack.config().translate && Translation.start(over.said()) == 0;
        if (foreign) words.add(over.asking ? t("Traduzindo", "Translating") : over.translated() != null ? t("Tirar tradução", "Hide translation") : t("Traduzir", "Translate"));
        float width = 14 * s;
        for (String each : words) width += type.width(each) + 14 * s;
        float x = left + wide + 8 * s - width;
        float y = Math.max(top, bottom - p.y + rise - 24 * s);
        above.round(x, y, width, 26 * s, 13 * s, 0xF21A1A1A);
        above.ring(x, y, width, 26 * s, 13 * s, Math.max(1, Math.round(s)), Colors.argb(0.16, Colors.WHITE));
        ChatEntry entry = over;
        toolsX = x;
        toolsY = y;
        toolsW = width;
        x += 14 * s;
        for (int i = 0; i < words.size(); i++) {
            float each = type.width(words.get(i));
            boolean copy = i == 1;
            boolean translate = foreign && i == words.size() - 1;
            boolean hot = i > 0 && spot(copy ? "copy" : translate ? "translate" : "reply", x - 7 * s, y, each + 14 * s, 26 * s, () -> {
                if (copy) copy(entry);
                else if (translate) translate(entry, false);
                else talk(entry.line.name());
            });
            above.text(type, words.get(i), x, y + 17.6F * s, Colors.argb(1, i > 0 && hot ? Colors.WHITE : i == 0 ? 0x8A8A8A : 0xC4C4C4));
            x += each + 14 * s;
        }
        if (inside(toolsX, toolsY, toolsW, 26 * s)) overPiece = null;
    }

    /** @param alone sem ninguém ter clicado: se não der, não incomoda */
    private static void translate(ChatEntry e, boolean alone) {
        if (e.asking) return;
        if (e.translated() != null) {
            e.translated(null, false);
            return;
        }
        e.asking = true;
        String said = e.said();
        Translator.incoming(said, alone, (made, unsure) -> {
            e.asking = false;
            if (made == null) return;
            if (!made.equalsIgnoreCase(said)) e.translated(made, unsure);
            else if (!alone) Alerts.show(t("Já está em português", "Already in English"), Colors.WHITE);
        });
    }

    /** O que está no campo vira inglês, ou volta ao que você escreveu. Quem manda a mensagem continua sendo você, com Enter. */
    private static void translate(EditBox box) {
        String now = box.getValue();
        if (translating) return;
        if (!became.isEmpty() && now.equals(became)) {
            box.setValue(wrote);
            became = "";
            return;
        }
        int at = Translation.start(now);
        if (at < 0) return;
        translating = true;
        String said = now.substring(at).strip();
        Translator.outgoing(said, (made, unsure) -> {
            translating = false;
            // Se você mudou o texto ou mandou enquanto isso, a resposta não serve mais
            if (made == null || !box.getValue().equals(now) || Minecraft.getInstance().gui.screen() instanceof ChatTyping open && open.paivapack$input() != box) return;
            box.setValue(now.substring(0, at) + made);
            wrote = now;
            String sending = became = box.getValue();
            check = null;
            // O campo corta o que passa do limite do jogo: nesse caso, falta um pedaço
            doubt = unsure || !box.getValue().endsWith(made.strip());
            Translator.check(said, made, (back, lost) -> {
                if (!became.equals(sending)) return;
                check = back == null ? "" : back;
                doubt |= lost;
            });
        });
    }

    private static void copy(ChatEntry e) {
        Minecraft.getInstance().keyboardHandler.setClipboard(e.copy());
        copiedAt = System.currentTimeMillis();
    }

    private static void talk(String name) {
        tab = Tab.PRIVATE;
        partner = name;
        refilter();
    }

    private static void nav(float top, float in) {
        float base = top - 22 * s;
        Type type = Style.BODY.at(s);
        boolean hypixel = KeyCommands.onHypixel();
        if (!hypixel) tab = Tab.ALL;
        float right = left + wide;
        if (search != null) {
            String text = search.text();
            String empty = t("Buscar no chat", "Search chat");
            ink.text(type, text.isEmpty() ? empty : type.fit(text, wide - 90 * s), left, base, Colors.argb(in, text.isEmpty() ? 0x7C7C7C : Colors.WHITE));
            if (System.currentTimeMillis() % 1000 < 550) ink.rect(left + (text.isEmpty() ? -3 * s : type.width(type.fit(text.substring(0, search.cursor()), wide - 90 * s)) + 1), base - 14 * s, Math.max(1, Math.round(s)), 18 * s, 0xFFFFFFFF);
            ink.rect(left, base + 11 * s, wide, Math.max(1, Math.round(s)), Colors.argb(0.6 * in, Colors.WHITE));
            String close = t("Fechar", "Close");
            word("search", close, right - type.width(close), base, false, in, () -> {
                search = null;
                refilter();
            });
            return;
        }
        String find = t("Buscar", "Search");
        word("search", find, right - type.width(find), base, false, in, ChatView::find);
        if (!hypixel) return;
        // Na tela pequena as abas ficam mais perto uma da outra, para caberem todas
        float words = 0;
        for (Tab each : Tab.values()) words += type.width(each.word()) + waiting(each);
        float gap = Math.clamp((right - type.width(find) - 20 * s - left - words) / (Tab.values().length - 1), 9 * s, 20 * s);
        float x = left;
        for (Tab each : Tab.values()) {
            int waiting = each.channel == null ? 0 : unread.getOrDefault(each.channel, 0);
            float next = x + type.width(each.word()) + waiting(each);
            if (next > right - type.width(find) - 8 * s) break;
            word("tab:" + each, each.word(), x, base, each == tab, in, () -> {
                tab = each;
                refilter();
            });
            if (waiting > 0) ink.text(Style.LABEL.at(s), count(waiting), x + type.width(each.word()) + 5 * s, base - 5 * s, Colors.argb(in, ChatEntry.color(each.channel)));
            if (each == tab) ink.rect(x, base + 9 * s, type.width(each.word()), Math.max(1, Math.round(s)), Colors.argb(0.9 * in, each.channel == null ? Colors.WHITE : ChatEntry.color(each.channel)));
            x = next + gap;
        }
        if (tab != Tab.PRIVATE) return;
        x = left;
        for (String name : partners()) {
            x = word("with:" + name, name, x, base - 32 * s, name.equals(partner), in, () -> talk(name)) + 20 * s;
            if (x > right) break;
        }
    }

    /** A largura do número de mensagens não lidas. */
    private static float waiting(Tab each) {
        int waiting = each.channel == null ? 0 : unread.getOrDefault(each.channel, 0);
        return waiting > 0 ? Style.LABEL.at(s).width(count(waiting)) + 5 * s : 0;
    }

    private static String count(int n) { return n > 99 ? "99" : "" + n; }

    private static void find() {
        search = new Input("", 60);
        refilter();
    }

    /** O canto que muda o tamanho do chat. */
    private static void corner(float top) {
        float x = left + wide + 16 * s;
        float y = top - 22 * s;
        boolean hot = spot("size", x - 8 * s, y - 14 * s, 26 * s, 26 * s, () -> sizing = true) || sizing;
        float line = Math.max(1, Math.round(s));
        ink.rect(x, y - 6 * s, 9 * s, line, Colors.argb(hot ? 1 : 0.45, Colors.WHITE));
        ink.rect(x + 9 * s - line, y - 6 * s, line, 9 * s, Colors.argb(hot ? 1 : 0.45, Colors.WHITE));
    }

    // ---- escrever

    private static void write(ChatTyping typing, float in) {
        EditBox box = typing.paivapack$input();
        EditBoxAccessor more = (EditBoxAccessor) box;
        Type type = Style.BODY.at(s);
        float base = bottom + 40 * s;
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        String text = box.getValue();
        boolean command = text.startsWith("/");
        String to = target();
        Type small = Style.LABEL.at(s);
        String where = command ? t("Comando", "Command") : to.isEmpty() ? "" : tab == Tab.PRIVATE ? t("Para ", "To ") + partner : tab.word();
        float x = left;
        if (!where.isEmpty()) {
            int rgb = command ? Colors.MOON : ChatEntry.color(tab.channel);
            float width = small.width(where) + 22 * s;
            ink.ring(x, base - 17 * s, width, 24 * s, 12 * s, Math.max(1, Math.round(s)), Colors.argb(0.7 * in, rgb));
            ink.text(small, where, x + 11 * s, base - 0.4F * s, Colors.argb(in, rgb));
            x += width + 12 * s;
        }
        float room = left + wide - x;
        boolean undo = !became.isEmpty() && text.equals(became);
        if (PaivaPack.config().translate && (undo || Translation.start(text) >= 0)) {
            String word = translating ? t("Traduzindo", "Translating") : undo ? t("Desfazer", "Undo") : t("Traduzir", "Translate");
            float width = small.width(word) + 22 * s;
            float from = left + wide - width;
            boolean hot = spot("translate:typed", from - 4 * s, base - 21 * s, width + 8 * s, 32 * s, () -> translate(box));
            // No fim da linha ficam os corações do jogo: sem isto, a palavra se mistura com eles
            ink.round(from, base - 17 * s, width, 24 * s, 12 * s, hot && !translating ? Colors.argb(in, Colors.WHITE) : Colors.argb(0.72 * in, Colors.BLACK));
            if (!hot || translating) ink.ring(from, base - 17 * s, width, 24 * s, 12 * s, Math.max(1, Math.round(s)), Colors.argb(0.45 * in, Colors.WHITE));
            ink.text(small, word, from + 11 * s, base - 0.4F * s, hot && !translating ? 0xFF000000 : Colors.argb(translating ? 0.6 * in : in, Colors.WHITE));
            room -= width + 14 * s;
        }
        typeX = x;
        // O jogo continua sabendo onde o campo está, para o teclado de outras línguas abrir no lugar certo
        box.setX((int) (x / gui));
        box.setY((int) ((base - 14 * s) / gui));
        box.setWidth(Math.max(20, (int) (room / gui)));
        int cursor = Math.clamp(box.getCursorPosition(), 0, text.length());
        int mark = Math.clamp(more.paivapack$mark(), 0, text.length());
        skip = Math.min(skip, cursor);
        while (type.width(text.substring(skip, cursor)) > room - 6 * s) skip++;
        while (skip > 0 && type.width(text.substring(skip - 1)) <= room - 6 * s) skip--;
        ink.rect(left, base + 12 * s, wide, Math.max(1, Math.round(s)), Colors.argb((text.isEmpty() ? 0.3 : 0.7) * in, Colors.WHITE));
        ink.clip(x - 2 * s, base - 30 * s, room + 4 * s, 50 * s);
        if (cursor != mark) {
            float a = type.width(text.substring(skip, Math.max(skip, Math.min(cursor, mark))));
            float b = type.width(text.substring(skip, Math.max(skip, Math.max(cursor, mark))));
            ink.rect(x + a, base - 15 * s, b - a, 21 * s, Colors.argb(0.28, Colors.WHITE));
        }
        if (text.isEmpty()) ink.text(type, alone() ? t("Passe o mouse em uma mensagem e clique em Privado", "Hover a message and click Private") : to.isEmpty() ? t("Escreva uma mensagem", "Write a message") : t("Escreva só para eles", "Write just to them"), x + 5 * s, base, Colors.argb(in, 0x7C7C7C));
        float end = ink.text(type, plain(text.substring(skip)), x, base, Colors.argb(in, Colors.WHITE));
        String ghost = more.paivapack$suggestion();
        if (ghost != null && cursor == text.length()) ink.text(type, plain(ghost), end, base, Colors.argb(in, 0x7C7C7C));
        if (search == null && System.currentTimeMillis() % 1000 < 550) ink.rect(x + type.width(plain(text.substring(skip, cursor))) + 1, base - 14 * s, Math.max(1, Math.round(s)), 19 * s, 0xFFFFFFFF);
        ink.noClip();
        if (text.length() > 200) {
            String left = text.length() + "/256";
            ink.text(small, left, ChatView.left + wide + 14 * s, base, Colors.argb(1, text.length() >= 256 ? Colors.DANGER : Colors.DIM));
        }
        if (undo) understood(base);
        else suggestions(typing, base, type);
    }

    /** Embaixo do campo, no seu idioma, o que quem receber vai entender: assim dá para ver se saiu errado antes de mandar. */
    private static void understood(float base) {
        Type small = Style.LABEL.at(s);
        String head = check == null ? t("Conferindo", "Checking") : check.isEmpty() ? t("Não deu para conferir", "Could not check it")
                : doubt ? t("Confira antes de mandar. Vão entender: ", "Check before sending. They will read: ") : t("Vão entender: ", "They will read: ");
        int rgb = doubt ? Colors.DANGER : 0xC4C4C4;
        List<String> lines = small.wrap(head + (check == null ? "" : check), wide);
        // Aqui embaixo ficam os itens do jogo: sem um fundo, a letra some em cima deles
        float width = lines.size() > 1 ? wide : small.width(lines.getFirst());
        back.round(left - 8 * s, base + 17 * s, width + 16 * s, (lines.size() > 1 ? 45 : 26) * s, 8 * s, Colors.argb(0.72, Colors.BLACK));
        float x = ink.text(small, head, left, base + 34 * s, Colors.argb(1, rgb));
        if (check == null || check.isEmpty()) return;
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            String line = i == 0 ? lines.getFirst().substring(Math.min(head.length(), lines.getFirst().length())) : i == 1 && lines.size() > 2 ? small.fit(lines.get(1) + " " + lines.get(2), wide) : lines.get(i);
            ink.text(small, line, i == 0 ? x : left, base + (34 + 19 * i) * s, Colors.argb(1, ChatEntry.WHITE));
        }
    }

    private static String plain(String text) { return text.replace('§', '&'); }

    private static void suggestions(ChatTyping typing, float base, Type type) {
        SuggestionsAccessor from = (SuggestionsAccessor) typing.paivapack$suggestions();
        var list = from.paivapack$list();
        if (list == null) {
            List<FormattedCharSequence> usage = from.paivapack$usage();
            if (usage.isEmpty()) return;
            StringBuilder line = new StringBuilder();
            usage.getFirst().accept((i, style, code) -> {
                line.appendCodePoint(code);
                return true;
            });
            String hint = type.fit(plain(line.toString()), wide);
            ink.text(type, hint, left, base + 34 * s, Colors.argb(0.9, Colors.DIM));
            return;
        }
        SuggestionListAccessor of = (SuggestionListAccessor) list;
        of.paivapack$rect().setWidth(0); // o mouse aqui é do chat novo
        var all = of.paivapack$all();
        int count = Math.min(10, all.size());
        int offset = Math.clamp(of.paivapack$offset(), 0, all.size() - count);
        float width = 0;
        for (int i = 0; i < count; i++) width = Math.max(width, type.width(all.get(offset + i).getText()));
        width += 28 * s;
        float row = 25 * s;
        int start = Math.clamp(all.getFirst().getRange().getStart(), 0, typing.paivapack$input().getValue().length());
        float x = Math.max(left, typeX - 14 * s + type.width(typing.paivapack$input().getValue().substring(Math.min(skip, start), start)));
        float y = base - 28 * s - count * row - 12 * s;
        above.round(x, y, width, count * row + 12 * s, 10 * s, 0xF7161616);
        above.ring(x, y, width, count * row + 12 * s, 10 * s, Math.max(1, Math.round(s)), Colors.argb(0.16, Colors.WHITE));
        for (int i = 0; i < count; i++) {
            int n = offset + i;
            float at = y + 6 * s + i * row;
            boolean hot = spot("suggestion:" + n, x, at, width, row, () -> {
                list.select(n);
                list.useSuggestion();
            });
            boolean chosen = n == of.paivapack$current();
            if (chosen || hot) above.round(x + 5 * s, at, width - 10 * s, row, 6 * s, Colors.argb(chosen ? 0.14 : 0.07, Colors.WHITE));
            above.text(type, all.get(n).getText(), x + 14 * s, at + 17.5F * s, Colors.argb(1, chosen || hot ? Colors.WHITE : 0xB4B4B4));
        }
    }

    // ---- mouse e teclado

    /** A letra embaixo do mouse no campo de escrever. */
    private static int letter(String text) {
        Type type = Style.BODY.at(s);
        int at = Math.min(skip, text.length());
        while (at < text.length() && typeX + type.width(text.substring(Math.min(skip, text.length()), at + 1)) - type.width(text.substring(at, at + 1)) / 2 < mx) at++;
        return at;
    }

    private static boolean click(ChatScreen screen, MouseButtonEvent event) {
        ChatTyping typing = (ChatTyping) screen;
        if (event.button() != 0) return false;
        for (Spot p : spots.reversed()) {
            if (!p.has(mx, my)) continue;
            p.action.run();
            return true;
        }
        if (inside(typeX - 4 * s, bottom + 14 * s, left + wide - typeX + 8 * s, 44 * s)) {
            typing.paivapack$input().moveCursorTo(letter(typing.paivapack$input().getValue()), Minecraft.getInstance().hasShiftDown());
            marking = true;
            return true;
        }
        if (pointed != null && PaivaPack.config().chatCopy && Minecraft.getInstance().hasControlDown()) {
            copy(pointed);
            return true;
        }
        if (overPiece != null && overPiece.style() != null && typing.paivapack$use(overPiece.style(), Minecraft.getInstance().hasShiftDown())) return true;
        ChatEntry at = pointed;
        chosen = at == chosen ? null : at;
        return at != null;
    }

    private static boolean drag(ChatScreen screen) {
        if (sizing) {
            measure();
            Config c = PaivaPack.config();
            c.chatWide = Math.clamp(Math.round((mx - left - 16 * s) / s), Config.CHAT_WIDE[0], Config.CHAT_WIDE[1]);
            c.chatTall = Math.clamp(Math.round((bottom - my - 22 * s) / s), Config.CHAT_TALL[0], Config.CHAT_TALL[1]);
            return true;
        }
        if (!marking) return false;
        EditBox box = ((ChatTyping) screen).paivapack$input();
        box.moveCursorTo(letter(box.getValue()), true);
        return true;
    }

    private static boolean wheel(ChatScreen screen, double by) {
        var list = ((SuggestionsAccessor) ((ChatTyping) screen).paivapack$suggestions()).paivapack$list();
        if (list != null && spots.stream().anyMatch(p -> p.name.startsWith("suggestion:") && p.has(mx, my))) {
            SuggestionListAccessor of = (SuggestionListAccessor) list;
            of.paivapack$offset(Math.clamp(of.paivapack$offset() - (int) Math.signum(by), 0, Math.max(0, of.paivapack$all().size() - 10)));
            return true;
        }
        if (Minecraft.getInstance().hasControlDown()) {
            Config c = PaivaPack.config();
            c.chatSize = Math.clamp(Math.round(c.chatSize * 10 + Math.signum(by)) / 10.0, 0.8, 2);
            c.save();
            return true;
        }
        scrollTo = Math.clamp(scrollTo + (float) by * (Minecraft.getInstance().hasShiftDown() ? 21 : 84) * s, 0, Math.max(0, furthest));
        return true;
    }

    private static boolean key(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_F && Minecraft.getInstance().hasControlDown()) {
            if (search == null) find();
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB && Minecraft.getInstance().hasControlDown() && KeyCommands.onHypixel()) {
            tab = Tab.values()[Math.floorMod(tab.ordinal() + (Minecraft.getInstance().hasShiftDown() ? -1 : 1), Tab.values().length)];
            refilter();
            return true;
        }
        if (key == GLFW.GLFW_KEY_T && Minecraft.getInstance().hasControlDown() && PaivaPack.config().translate && Minecraft.getInstance().gui.screen() instanceof ChatTyping typing) {
            translate(typing.paivapack$input());
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            float page = PaivaPack.config().chatTall * s * 0.85F;
            scrollTo = Math.clamp(scrollTo + (key == GLFW.GLFW_KEY_PAGE_UP ? page : -page), 0, Math.max(0, furthest));
            return true;
        }
        if (search == null) return false;
        String before = search.text();
        if (event.isSelectAll()) search.selectAll();
        else if (event.isPaste()) search.type(Minecraft.getInstance().keyboardHandler.getClipboard());
        else switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                search = null;
                refilter();
                return true;
            }
            case GLFW.GLFW_KEY_BACKSPACE -> search.erase(-1);
            case GLFW.GLFW_KEY_DELETE -> search.erase(1);
            case GLFW.GLFW_KEY_LEFT -> search.move(-1, event.hasShiftDown());
            case GLFW.GLFW_KEY_RIGHT -> search.move(1, event.hasShiftDown());
            default -> { }
        }
        if (!search.text().equals(before)) refilter();
        return true;
    }

    // ---- para os testes

    /** O meio de um botão do chat, nas medidas do jogo. Nulo se ele não está na tela. */
    public static double[] spot(String name) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        return spots.stream().filter(p -> p.name.equals(name)).findFirst().map(p -> new double[] {(p.x + p.w / 2) / gui, (p.y + p.h / 2) / gui}).orElse(null);
    }

    /** O meio da mensagem mais nova que tem esse texto. */
    public static double[] line(String text) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        float y = bottom + scroll;
        for (int i = 0; i < shown.size(); i++) {
            float height = shown.get(i).shape(head(shown, i), z, room()).height();
            y -= height;
            if (shown.get(i).text.contains(text)) return new double[] {(left + GUTTER * z + 12 * z) / gui, (y + height - 10 * z) / gui};
        }
        return null;
    }

    /** A tradução da mensagem mais nova que tem esse texto. */
    public static String checked() { return check; }

    public static boolean doubtful() { return doubt; }

    public static String translation(String text) { return entries.stream().filter(e -> e.text.contains(text)).findFirst().map(ChatEntry::translated).orElse(null); }

    /** O meio do trecho que tem esse texto e faz alguma coisa ao clicar. */
    public static double[] piece(String text) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        float y = bottom + scroll;
        for (int i = 0; i < shown.size(); i++) {
            ChatEntry.Shape shape = shown.get(i).shape(head(shown, i), z, room());
            y -= shape.height();
            for (ChatEntry.Row row : shape.rows()) {
                for (ChatEntry.Piece p : row.pieces()) {
                    if (p.from() < 0 || p.style() == null || p.style().getClickEvent() == null || !shown.get(i).text.substring(p.from(), p.to()).contains(text)) continue;
                    return new double[] {(left + GUTTER * z + shape.indent() + p.x() + p.w() / 2) / gui, (y + row.base() - 5 * z) / gui};
                }
            }
        }
        return null;
    }

    /** Verdadeiro se nesse ponto, nas medidas do jogo, não há nada que responda a clique. */
    public static boolean idle(double x, double y) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        double px = x * gui;
        double py = y * gui;
        if (spots.stream().anyMatch(p -> p.has(px, py))) return false;
        float at = bottom + scroll;
        for (int i = 0; i < shown.size(); i++) {
            ChatEntry.Shape shape = shown.get(i).shape(head(shown, i), z, room());
            at -= shape.height();
            for (ChatEntry.Row row : shape.rows()) {
                for (ChatEntry.Piece p : row.pieces()) {
                    float from = left + GUTTER * z + shape.indent() + p.x();
                    boolean here = px >= from - 4 && px < from + p.w() + 4 && Math.abs(py - (at + row.base() - 5 * z)) < 16 * z;
                    if (here && p.style() != null && p.style().getClickEvent() != null) return false;
                }
            }
        }
        return true;
    }

    public static List<String> visible() { return shown.stream().map(e -> e.text).toList(); }
}
