package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Hypixel;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TitleList;
import com.exemplo.paivapack.core.TitleList.Place;
import com.exemplo.paivapack.mixin.WidgetAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Updates;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.performance.Startup;
import com.exemplo.paivapack.world.Clocks;
import com.exemplo.paivapack.world.Clocks.Wait;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.LoggerFactory;

/**
 * A abertura do jogo e o menu principal, uma cena só: as ilhas chegam enquanto o jogo carrega e ficam no lugar quando os botões aparecem.
 * Os botões são os do próprio jogo, com os que outros mods puseram. O mod muda onde ficam e como aparecem; clique, teclado e narração são deles.
 */
public final class Opening {
    private static final boolean MENU_TAKEN = TitleList.taken(FabricLoader.getInstance()::isModLoaded);
    private static final boolean LOADING_TAKEN = TitleList.loadingTaken(FabricLoader.getInstance()::isModLoaded);
    private static final String ADDRESS = "mc.hypixel.net";
    /** Depois de tanto tempo sem aparecer, o menu entra de novo. */
    private static final long AWAY = 300_000_000L;
    private static final int LISTED = 3;
    /** Nas outras telas o céu fica mais escuro, para as opções aparecerem. */
    private static final int DIM = 0x94090416;
    private static final int REST = 0xCC0F0722;
    /** Em pontos de uma tela de 1080 de altura. */
    private static final int WIDE = 360;
    private static final int ROUND = 8;
    private static final int OVER = 0xD93A2077;

    /** @param first o botão do mod, que entra direto no Hypixel */
    private record Entry(AbstractWidget widget, Place place, String text, boolean first) { }

    /** Ao sumir, a abertura e o menu saem no mesmo quadro: cada um tem o seu desenho. */
    private static final Ink start = new Ink();
    private static final Ink ink = new Ink();
    private static final Map<AbstractWidget, Float> heat = new WeakHashMap<>();
    private static final List<Entry> entries = new ArrayList<>();
    private static Button join;
    /** O aviso de versão nova. A resposta pode chegar com o menu já aberto. */
    private static Button newer;
    private static boolean showing;
    /** O quadro começou e o menu ainda não foi desenhado. */
    private static boolean pending;
    /** Outro mod interrompe o menu no meio: o do jogo volta e fica até o jogo fechar. */
    private static boolean broken;
    private static long last;
    private static long entered;
    private static List<Wait> soon = List.of();
    private static long soonAt;

    private static float s;
    private static float w;
    private static float h;
    /** Quanto o título encolhe nas janelas baixas. */
    private static float k;

    private Opening() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (mc.level != null && mc.gui.screen() == null && mc.gui.overlay() == null) Sky.drop(); });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!mine(screen)) return;
            newer = Button.builder(Component.empty(), b -> { if (Updates.news() != null && com.exemplo.paivapack.world.Updater.cannot() == null) mc.gui.setScreen(new UpdateScreen(mc.gui.screen())); else if (Updates.news() != null) ConfirmLinkScreen.confirmLinkNow(screen, Updates.news().page()); }).bounds(0, 0, 98, 20).build();
            newer.visible = false;
            Screens.getWidgets(screen).add(newer);
            if (!Startup.config().titleJoin) return;
            join = Button.builder(Component.literal(t("Entrar no Hypixel", "Join Hypixel")), b -> join(mc, screen)).bounds(0, 0, 200, 20).build();
            join.active = mc.allowsMultiplayer();
            join.visible = false; // só aparece quando o menu do mod o põe no lugar
            Screens.getWidgets(screen).addFirst(join);
        });
    }

    private static boolean mine(Screen screen) { return Startup.config().ownTitle && !MENU_TAKEN && !broken && screen.getClass() == TitleScreen.class && !Minecraft.getInstance().isDemo(); }

    /** Entra como se fosse pela lista: com o endereço e as escolhas que o jogador já tem lá. */
    private static void join(Minecraft mc, Screen from) {
        if (!mc.options.skipMultiplayerWarning) {
            mc.gui.setScreen(new SafetyScreen(from));
            return;
        }
        ServerData server = server(mc);
        ConnectScreen.startConnecting(from, mc, ServerAddress.parseString(server.ip), server, false, null);
    }

    private static ServerData server(Minecraft mc) {
        ServerList list = new ServerList(mc);
        list.load();
        for (int i = 0; i < list.size(); i++) if (Hypixel.isAddress(list.get(i).ip)) return list.get(i);
        return new ServerData("Hypixel", ADDRESS, ServerData.Type.OTHER);
    }

    // ---- a cena

    private static void measure() {
        var window = Minecraft.getInstance().getWindow();
        s = Ink.screens();
        w = window.getWidth();
        h = window.getHeight();
        k = Math.clamp(h / s / 1080, 0.6F, 1);
    }

    private static float left() { return Math.max(48 * s, w * 0.075F); }

    private static float base() { return h * 0.31F; }

    private static float name(Ink to, float alpha) {
        Type type = Style.GIANT.at(s * k);
        to.text(type, "PaivaSky", left() - 5 * s * k, base(), Kit.faded(Kit.TEXT, alpha));
        return type.width("PaivaSky") - 10 * s * k;
    }

    // ---- a abertura

    public static boolean loading() { return Startup.config().ownLoading && !LOADING_TAKEN; }

    /** @param progress quanto já carregou, de 0 a 1; @param alpha menor que 1 quando a tela aparece ou some */
    public static void load(GuiGraphicsExtractor g, float progress, float alpha) {
        measure();
        Sky.draw(g, Math.min(progress, 0.995F), alpha, true);
        start.start();
        start.fade(alpha);
        float wide = name(start, 1);
        float y = base() + 46 * s * k;
        float tall = Math.max(3, Math.round(5 * s));
        start.round(left(), y, wide, tall, tall / 2, Kit.CONTROL_HOVER);
        if (progress > 0) start.round(left(), y, Math.max(tall, wide * Math.min(1, progress)), tall, tall / 2, Kit.VIOLET);
        start.show(g);
    }

    // ---- o fundo das outras telas

    /** @return falso se a paisagem do jogo é que deve aparecer */
    public static boolean back(Screen screen, GuiGraphicsExtractor g, int width, int height) {
        if (!Startup.config().ownTitle || MENU_TAKEN || screen instanceof TitleScreen && !showing) return false;
        boolean menu = screen instanceof TitleScreen;
        Sky.draw(g, 1, 1, menu);
        if (!menu) g.fill(0, 0, width, height, DIM);
        return true;
    }

    // ---- o menu

    /** No começo de cada quadro: decide se o menu é do mod e o que cada botão é. */
    public static void begin(TitleScreen screen) {
        if (pending) {
            for (Entry e : entries) e.widget.visible = true;
            broken = true;
            Minecraft.getInstance().schedule(() -> screen.resize(screen.width, screen.height)); // os botões voltam ao lugar do jogo
            LoggerFactory.getLogger("PaivaPack").info("Outro mod desenha o menu principal; o do PaivaSky fica desligado");
        }
        entries.clear();
        if (join != null) join.visible = true; // para entrar na conta
        var news = Updates.news();
        if (newer != null) {
            newer.visible = news != null;
            if (news != null) newer.setMessage(Component.literal(t("Baixar a versão " + news.version(), "Download version " + news.version())));
        }
        showing = pending = mine(screen) && plan(screen);
        if (join != null) join.visible = showing;
        if (newer != null) newer.visible &= showing;
    }

    /** @return falso se este menu não é para o mod desenhar */
    private static boolean plan(TitleScreen screen) {
        Set<String> keys = new HashSet<>();
        Type type = Style.BODY.at(Ink.screens());
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractButton b) || !b.visible) continue;
            String key = b.getMessage().getContents() instanceof TranslatableContents c ? c.getKey() : "";
            String text = TitleList.label(b.getMessage().getString());
            Place place = b == newer ? Place.NEWS : TitleList.place(key, text, b == join ? 200 : wide(b));
            keys.add(key);
            if (place == Place.LEAVE) continue;
            if (!text.codePoints().allMatch(type::knows)) return false; // um idioma que a letra do mod não escreve
            entries.add(new Entry(b, place, text, b == join));
        }
        return TitleList.plain(keys);
    }

    /** A largura que o botão tinha antes de o mod mexer nele. */
    private static final Map<AbstractWidget, Integer> wides = new WeakHashMap<>();

    private static int wide(AbstractWidget b) { return wides.computeIfAbsent(b, AbstractWidget::getWidth); }

    public static boolean showing() { return showing; }

    /** Os botões que o mod desenha somem só enquanto o jogo desenha o resto da tela. */
    public static void hide() { if (showing) for (Entry e : entries) e.widget.visible = false; }

    public static void title(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (!showing) return;
        pending = false;
        for (Entry e : entries) e.widget.visible = true;
        long now = System.nanoTime();
        if (now - last > AWAY || Minecraft.getInstance().gui.overlay() != null) entered = now;
        float seconds = Math.min(0.1F, (now - last) / 1e9F);
        last = now;
        measure();
        ink.start();
        name(ink, 1);
        lines(g, mouseX, mouseY, seconds);
        if (Startup.config().titleSoon) soon();
        ink.show(g);
    }

    private static float arrive(int order) { return Ease.expoOut(((System.nanoTime() - entered) / 1e9F - 0.05F - order * 0.045F) / 0.6F); }

    private static void lines(GuiGraphicsExtractor g, int mouseX, int mouseY, float seconds) {
        float x = left();
        float y = base() + 48 * s * k;
        int order = 0;
        List<Entry> main = new ArrayList<>(entries.stream().filter(e -> e.place == Place.MAIN && !e.first).toList());
        List<Entry> small = new ArrayList<>(entries.stream().filter(e -> e.place == Place.SMALL).toList());
        float squeeze = Math.max(k, 0.74F);
        float gap = 10 * s * squeeze;
        float tall = 46 * s * squeeze;
        float wide = WIDE * s;
        for (Entry e : entries) if (e.place == Place.MAIN) wide = Math.max(wide, Style.ROW.at(s).width(e.text) + 76 * s);
        for (Entry e : entries) {
            if (!e.first) continue;
            float high = 54 * s * squeeze;
            float in = arrive(order++);
            float hot = touch(g, e, x, y, wide, high, mouseX, mouseY, seconds);
            ink.fade(in * (e.widget.active ? 1 : 0.4F));
            ink.round(x, y, wide, high, ROUND * s, Kit.mix(Kit.VIOLET, 0xFF9A75F7, hot));
            ink.text(Style.ROW.at(s), e.text, x + 20 * s, y + high / 2 + 6.5F * s, 0xFFFFFFFF);
            arrow(x + wide - 24 * s + 3 * s * hot, y + high / 2, 0xFFFFFFFF);
            y += high + gap;
        }
        List<List<Entry>> rows = rows(small, w - 2 * x);
        float foot = h - 92 * s - (rows.size() - 1) * 40 * s;
        int fits = TitleList.fits(main.size(), foot - 14 * s - y, tall + gap);
        if (main.size() > fits) {
            while (main.size() > fits) small.addFirst(main.removeLast());
            rows = rows(small, w - 2 * x);
            foot = h - 92 * s - (rows.size() - 1) * 40 * s;
        }
        for (Entry e : main) {
            float hot = touch(g, e, x, y, wide, tall, mouseX, mouseY, seconds);
            button(e, x, y, wide, tall, hot, arrive(order++));
            ink.text(Style.ROW.at(s), e.text, x + 20 * s, y + tall / 2 + 6.5F * s, Kit.TEXT);
            if (hot > 0) arrow(x + wide - 24 * s + 3 * s * hot, y + tall / 2, Kit.faded(Kit.ACCENT, hot));
            y += tall + gap;
        }
        Type body = Style.BODY.at(s);
        float in = arrive(order);
        for (List<Entry> row : rows) {
            float at = x;
            for (Entry e : row) {
                float size = body.width(e.text) + 24 * s;
                float hot = touch(g, e, at, foot, size, 32 * s, mouseX, mouseY, seconds);
                button(e, at, foot, size, 32 * s, hot, in);
                ink.text(body, e.text, at + 12 * s, foot + 21.5F * s, Kit.mix(Kit.SOFT, Kit.TEXT, hot));
                at += size + 8 * s;
            }
            foot += 40 * s;
        }
        ink.fade(1);
        Type fine = Style.LABEL.at(s);
        String versions = "Minecraft " + SharedConstants.getCurrentVersion().name() + "   PaivaSky " + version();
        ink.text(fine, versions, x, h - 30 * s, Kit.faded(Kit.SOFT, in * 0.75F));
        for (Entry e : entries) {
            if (e.place == Place.NEWS) {
                float from = x + fine.width(versions) + 20 * s;
                float hot = touch(g, e, from - 6 * s, h - 48 * s, fine.width(e.text) + 12 * s, 26 * s, mouseX, mouseY, seconds);
                ink.text(fine, e.text, from, h - 30 * s, Kit.faded(Kit.GOLD, in * (0.85F + 0.15F * hot)));
            }
            if (e.place != Place.CREDIT) continue;
            float size = fine.width(e.text);
            float hot = touch(g, e, w - left() - size - 6 * s, h - 48 * s, size + 12 * s, 26 * s, mouseX, mouseY, seconds);
            ink.text(fine, e.text, w - left() - size, h - 30 * s, Kit.faded(Kit.mix(Kit.SOFT, Kit.TEXT, hot), in * (0.75F + 0.25F * hot)));
        }
    }

    /** Os botões pequenos em linhas que cabem na tela: cada mod pode trazer mais um. */
    private static List<List<Entry>> rows(List<Entry> small, float room) {
        List<List<Entry>> out = new ArrayList<>(List.of(new ArrayList<>()));
        Type body = Style.BODY.at(s);
        float used = 0;
        for (int i : TitleList.order(small.stream().map(e -> key(e.widget)).toList())) {
            float size = body.width(small.get(i).text) + 32 * s;
            if (used > 0 && used + size > room) {
                out.add(new ArrayList<>());
                used = 0;
            }
            out.getLast().add(small.get(i));
            used += size;
        }
        return out;
    }

    private static void button(Entry e, float x, float y, float wide, float tall, float hot, float in) {
        ink.fade(in * (e.widget.active ? 1 : 0.4F));
        ink.round(x, y, wide, tall, ROUND * s, Kit.mix(REST, OVER, hot));
        ink.ring(x, y, wide, tall, ROUND * s, Math.max(1, Math.round(s)), Kit.mix(Kit.EDGE, Kit.ACCENT, hot));
    }

    private static void arrow(float x, float y, int argb) {
        Kit kit = new Kit(ink);
        kit.size(2 * s);
        kit.glyph(Kit.Glyph.RIGHT, x / (2 * s), y / (2 * s), argb);
    }

    private static String key(AbstractWidget b) { return b.getMessage().getContents() instanceof TranslatableContents c ? c.getKey() : ""; }

    private static String version() { return FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getMetadata().getVersion().getFriendlyString().replace("-", " ")).orElse(""); }

    /** Leva o botão para onde ele foi desenhado, e faz por ele o que o jogo faria ao desenhar. @return quanto está aceso, de 0 a 1 */
    private static float touch(GuiGraphicsExtractor g, Entry e, float x, float y, float wide, float tall, int mouseX, int mouseY, float seconds) {
        AbstractWidget b = e.widget;
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        int bx = (int) Math.floor(x / gui);
        int by = (int) Math.floor(y / gui);
        b.setRectangle((int) Math.ceil(wide / gui), (int) Math.ceil(tall / gui), bx, by);
        WidgetAccessor own = (WidgetAccessor) b;
        own.paivapack$hovered(mouseX >= bx && mouseX < b.getRight() && mouseY >= by && mouseY < b.getBottom());
        own.paivapack$tooltip(g, mouseX, mouseY);
        own.paivapack$cursor(g);
        float hot = Ease.follow(heat.getOrDefault(b, 0F), b.active && b.isHoveredOrFocused() ? 1 : 0, seconds, 16);
        heat.put(b, hot);
        return hot;
    }

    /** O que já dá para pegar e o que vem a seguir, no canto de baixo. */
    private static void soon() {
        long now = System.currentTimeMillis();
        if (now - soonAt > 1000) {
            soon = Clocks.front(now, LISTED);
            soonAt = now;
        }
        if (soon.isEmpty()) return;
        Type body = Style.BODY.at(s);
        float row = 28 * s;
        float pad = 18 * s;
        float wide = 340 * s;
        float tall = 2 * pad + 20 * s + soon.size() * row;
        float left = w - left() - wide;
        float y = h - 104 * s - tall;
        float in = arrive(4);
        ink.fade(in);
        ink.round(left, y, wide, tall, 12 * s, 0xD90F0722);
        ink.ring(left, y, wide, tall, 12 * s, Math.max(1, Math.round(s)), Kit.faded(Kit.RIM, 0.8F));
        ink.text(Style.HEAD.at(s), t("A seguir", "Coming up"), left + pad, y + pad + 11 * s, Kit.ACCENT);
        y += pad + 20 * s;
        for (Wait next : soon) {
            String when = next.ready(now) ? t("pronto", "ready") : SkyTime.clock(next.at() - now);
            float size = body.width(when);
            ink.text(body, when, left + wide - pad - size, y + 19 * s, next.ready(now) ? Colors.argb(1, Colors.READY) : Kit.TEXT);
            ink.text(body, body.fit(next.name(), wide - 2 * pad - size - 14 * s), left + pad, y + 19 * s, Kit.SOFT);
            y += row;
        }
        ink.fade(1);
    }

    /** Para os testes: os botões que o mod está desenhando. */
    public static List<String> shown() { return showing ? entries.stream().map(e -> e.place + " " + e.text).toList() : List.of(); }

    /** Para os testes: o botão com este nome. */
    public static AbstractWidget button(String text) { return entries.stream().filter(e -> e.text.equals(text)).map(Entry::widget).findFirst().orElse(null); }

    public static List<Wait> waiting() { return soon; }

    public static int pictures() { return Sky.kept(); }
}
