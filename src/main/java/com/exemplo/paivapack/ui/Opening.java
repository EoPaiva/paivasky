package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Figures;
import com.exemplo.paivapack.core.Hypixel;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.TitleList;
import com.exemplo.paivapack.core.TitleList.Place;
import com.exemplo.paivapack.mixin.WidgetAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Updates;
import com.exemplo.paivapack.paint.Ink;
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
 * A abertura do jogo e o menu principal, uma cena só: a ilha se monta enquanto o jogo carrega e fica no lugar quando os botões chegam.
 * Os botões são os do próprio jogo, com os que outros mods puseram. O mod muda onde ficam e como aparecem; clique, teclado e narração são deles.
 */
public final class Opening {
    private static final boolean MENU_TAKEN = TitleList.taken(FabricLoader.getInstance()::isModLoaded);
    private static final boolean LOADING_TAKEN = TitleList.loadingTaken(FabricLoader.getInstance()::isModLoaded);
    private static final String ADDRESS = "mc.hypixel.net";
    /** Depois de tanto tempo sem aparecer, o menu entra de novo. */
    private static final long AWAY = 300_000_000L;
    private static final int LISTED = 3;
    /** Quanto da ilha se monta por segundo quando o carregamento já acabou. */
    private static final float REST = 0.9F;

    /** @param first o botão do mod, que entra direto no Hypixel */
    private record Entry(AbstractWidget widget, Place place, String text, boolean first) { }

    private static final Ink scene = new Ink();
    /** Ao sumir, a abertura e o menu saem no mesmo quadro: cada um tem o seu desenho. */
    private static final Ink start = new Ink();
    private static final Ink ink = new Ink();
    private static final Cloud cloud = new Cloud(Startup.config().lightVideo);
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
    private static float built;
    private static long last;
    private static long entered;
    private static long sceneLast;
    private static List<Wait> soon = List.of();
    private static long soonAt;

    private static float s;
    private static float w;
    private static float h;
    /** Quanto o título encolhe nas janelas baixas. */
    private static float k;

    private Opening() { }

    public static void register() {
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

    private static void island(Ink to, float part, float alpha) {
        long now = System.nanoTime();
        float seconds = Math.min(0.1F, (now - sceneLast) / 1e9F);
        sceneLast = now;
        // Se o jogo terminou de carregar antes, a ilha acaba de se montar já no menu
        float next = part < 1 ? part : Math.min(1, built + seconds * REST);
        if (built < 1 || next < 1) cloud.build(Figures.Kind.ISLAND, next);
        built = next;
        to.fade(alpha);
        cloud.draw(to, w * 0.7F, h * 0.46F, Math.min(h * 0.29F, w * 0.19F), s, seconds);
        to.fade(1);
    }

    private static float name(Ink to, float alpha) {
        Type type = Style.GIANT.at(s * k);
        to.text(type, "PaivaSky", left() - 5 * s * k, base(), Colors.argb(alpha, Colors.WHITE));
        return type.width("PaivaSky") - 10 * s * k;
    }

    // ---- a abertura

    public static boolean loading() { return Startup.config().ownLoading && !LOADING_TAKEN; }

    /** @param progress quanto já carregou, de 0 a 1; @param alpha menor que 1 quando a tela aparece ou some */
    public static void load(GuiGraphicsExtractor g, float progress, float alpha) {
        measure();
        start.start();
        island(start, Math.min(progress, 0.995F), alpha);
        float wide = name(start, alpha);
        float y = base() + 46 * s * k;
        start.rect(left(), y, wide, Math.max(1, 2 * s), Colors.argb(0.16 * alpha, Colors.WHITE));
        start.rect(left(), y, wide * Math.clamp(progress, 0, 1), Math.max(1, 2 * s), Colors.argb(alpha, Colors.WHITE));
        start.show(g);
    }

    // ---- o fundo das outras telas

    /** @return falso se a paisagem do jogo é que deve aparecer */
    public static boolean back(Screen screen, GuiGraphicsExtractor g, int width, int height) {
        if (!Startup.config().ownTitle || MENU_TAKEN || screen instanceof TitleScreen && !showing) return false;
        g.fill(0, 0, width, height, 0xFF000000);
        measure();
        scene.start();
        island(scene, 1, screen instanceof TitleScreen ? 1 : 0.3F);
        scene.show(g);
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
        float y = base() + 46 * s * k;
        int order = 0;
        List<Entry> main = new ArrayList<>(entries.stream().filter(e -> e.place == Place.MAIN && !e.first).toList());
        List<Entry> small = new ArrayList<>(entries.stream().filter(e -> e.place == Place.SMALL).toList());
        float step = 54 * s * Math.max(k, 0.74F);
        for (Entry e : entries) {
            if (!e.first) continue;
            Type type = Style.ROW.at(s);
            float wide = type.width(e.text) + 56 * s;
            float tall = 50 * s;
            float in = arrive(order++);
            float hot = touch(g, e, x, y, wide, tall, mouseX, mouseY, seconds);
            double shown = in * (e.widget.active ? 1 : 0.35);
            ink.round(x, y, wide, tall, tall / 2, Colors.argb(shown * (0.93 + 0.07 * hot), Colors.WHITE));
            ink.text(type, e.text, x + 28 * s, y + tall / 2 + 6.4F * s, Colors.argb(shown, Colors.BLACK));
            y += tall + 26 * s * k;
        }
        float foot = h - 72 * s;
        int fits = TitleList.fits(main.size(), foot - 34 * s - y, step);
        while (main.size() > fits) small.addFirst(main.removeLast());
        for (Entry e : main) {
            Type type = Style.HERO.at(s * Math.max(k, 0.74F));
            float in = arrive(order++);
            float hot = touch(g, e, x, y, type.width(e.text) + 30 * s, step, mouseX, mouseY, seconds);
            ink.rect(x, y + step / 2, 20 * s * hot, Math.max(1, s), Colors.argb(in * hot, Colors.WHITE));
            ink.text(type, e.text, x + 32 * s * hot, y + step * 0.68F, Colors.argb(in * (e.widget.active ? 0.72 + 0.28 * hot : 0.3), Colors.WHITE));
            y += step;
        }
        Type body = Style.BODY.at(s);
        float at = x;
        float in = arrive(order);
        for (int i : TitleList.order(small.stream().map(e -> key(e.widget)).toList())) {
            Entry e = small.get(i);
            float wide = body.width(e.text);
            float hot = touch(g, e, at - 6 * s, foot - 20 * s, wide + 12 * s, 30 * s, mouseX, mouseY, seconds);
            ink.text(body, e.text, at, foot, Colors.argb(in * (e.widget.active ? 0.62 + 0.38 * hot : 0.3), Colors.WHITE));
            at += wide + 28 * s;
        }
        Type fine = Style.LABEL.at(s);
        String versions = "Minecraft " + SharedConstants.getCurrentVersion().name() + "   PaivaSky " + version();
        ink.text(fine, versions, x, h - 30 * s, Colors.argb(in * 0.42, Colors.WHITE));
        for (Entry e : entries) {
            if (e.place == Place.NEWS) {
                float from = x + fine.width(versions) + 20 * s;
                float hot = touch(g, e, from - 6 * s, h - 48 * s, fine.width(e.text) + 12 * s, 26 * s, mouseX, mouseY, seconds);
                ink.text(fine, e.text, from, h - 30 * s, Colors.argb(in * (0.8 + 0.2 * hot), Colors.READY));
            }
            if (e.place != Place.CREDIT) continue;
            float wide = fine.width(e.text);
            float hot = touch(g, e, w - left() - wide - 6 * s, h - 48 * s, wide + 12 * s, 26 * s, mouseX, mouseY, seconds);
            ink.text(fine, e.text, w - left() - wide, h - 30 * s, Colors.argb(in * (0.42 + 0.58 * hot), Colors.WHITE));
        }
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

    /** O que já dá para pegar e o que vem a seguir, embaixo da ilha. */
    private static void soon() {
        long now = System.currentTimeMillis();
        if (now - soonAt > 1000) {
            soon = Clocks.front(now, LISTED);
            soonAt = now;
        }
        Type body = Style.BODY.at(s);
        float right = w - left();
        float y = h - 72 * s - (soon.size() - 1) * 27 * s;
        for (int i = 0; i < soon.size(); i++, y += 27 * s) {
            Wait next = soon.get(i);
            float in = arrive(4 + i);
            String when = next.ready(now) ? t("pronto", "ready") : SkyTime.clock(next.at() - now);
            float wide = Math.max(74 * s, body.width(when));
            ink.text(body, when, right - body.width(when), y, Colors.argb(in, next.ready(now) ? Colors.READY : Colors.WHITE));
            String name = body.fit(next.name(), 260 * s);
            ink.text(body, name, right - wide - 16 * s - body.width(name), y, Colors.argb(in * 0.55, Colors.WHITE));
        }
    }

    /** Para os testes: os botões que o mod está desenhando. */
    public static List<String> shown() { return showing ? entries.stream().map(e -> e.place + " " + e.text).toList() : List.of(); }

    /** Para os testes: o botão com este nome. */
    public static AbstractWidget button(String text) { return entries.stream().filter(e -> e.text.equals(text)).map(Entry::widget).findFirst().orElse(null); }

    public static List<Wait> waiting() { return soon; }
}
