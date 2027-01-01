package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Apart;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.ProfitPanel;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;

/** Todos os painéis da tela, em um desenho só. Ele fica pronto e é repetido até algum painel mudar. */
public final class Hud {
    /** A camada dos painéis; os nomes no mundo ficam embaixo dela. */
    static final Identifier PANELS = Identifier.fromNamespaceAndPath("paivapack", "panels");
    private static final int EVERY = 5;
    private static final float EDGE = 8;
    private static final float GAP = 2;
    /** Entre dois quadros de vidro. */
    private static final float APART = 6;
    private static final float[] SIZES = {1, 0.9F, 0.8F};
    private static final float[] SMALLER = {0.8F, 0.7F, 0.6F, 0.5F};
    private static final Stack.Side[] SIDES = {Stack.Side.TOP, Stack.Side.LEFT, Stack.Side.CORNER, Stack.Side.RIGHT}; // cada lado foge dos que vêm antes
    private static final List<Panel> panels = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static List<Panel> shown = List.of();
    private static float busy;
    private static int drawnWith = -1;
    private static int drawnWidth;
    private static int drawnHeight;
    private static boolean changed = true;
    private static int covered = Integer.MAX_VALUE;
    private static float[] taken;
    private static float[] tab;
    private static int ticks;

    private Hud() { }

    public static void add(Panel panel) { panels.add(panel); }

    /** O nome de um painel na lista, ou vazio se ele não existe nesta edição. */
    public static String named(String id) { return panels.stream().filter(p -> p.id.equals(id)).map(Panel::name).findFirst().orElse(""); }

    /** Daqui para a direita, em pontos da tela, há outra coisa: os painéis que encostam nela esperam. */
    public static void cover(int from) {
        changed |= from != covered;
        covered = from;
    }

    /** Um pedaço da tela, em pontos (esquerda, topo, direita, fim), de que outra coisa precisa: os painéis que passam por ele esperam. Nulo devolve. */
    public static void make(float[] room) {
        changed |= !java.util.Arrays.equals(room, taken);
        taken = room;
    }

    /** O quadro do Tab está aberto aqui: o que ficaria por baixo dele some enquanto isso. Nulo quando ele fecha. */
    static void behind(float[] room) {
        changed |= !java.util.Arrays.equals(room, tab);
        tab = room;
    }

    /** O lugar pedido desce até onde o chat escreve: os dois textos ficariam um sobre o outro. */
    private static boolean low() {
        var mc = Minecraft.getInstance();
        return taken != null && mc.gui.screen() instanceof AbstractContainerScreen<?> && taken[3] > mc.getWindow().getHeight() * 0.55F;
    }

    /** Para os testes: quantos painéis com conteúdo estão esperando o lugar deles voltar. */
    public static long waiting() { return shown.stream().filter(p -> !p.empty() && under(p)).count(); }

    private static boolean waits(Panel p) {
        return p.left() + p.width() > covered || under(p) || crosses(p, tab);
    }

    private static boolean under(Panel p) {
        return crosses(p, taken);
    }

    private static boolean crosses(Panel p, float[] room) {
        return room != null && p.left() < room[2] && p.left() + p.width() > room[0] && p.top() < room[3] && p.top() + p.height() > room[1];
    }

    /** Alguma opção mudou: remonta no próximo quadro. */
    public static void touch() { changed = true; }

    /** Todos os que existem nesta edição, ligados ou não. */
    static List<Panel> registered() { return List.copyOf(panels); }

    /** Os nomes de linha que o próprio mod escreve, por painel: os do exemplo. */
    public static java.util.Map<String, java.util.Set<String>> fixedRows() {
        java.util.Map<String, java.util.Set<String>> all = new java.util.HashMap<>();
        for (Panel p : panels) all.put(p.id, p.sampled());
        return all;
    }

    /** Um painel foi oculto ou voltou: vale já no próximo quadro, sem esperar a contagem. */
    static void visibility() {
        shown = drawn(enabled());
        changed = true;
    }

    private static List<Panel> drawn(List<Panel> on) {
        return PaivaPack.config().hiddenPanels.isEmpty() ? on : on.stream().filter(p -> !hidden(p)).toList();
    }

    static boolean hidden(Panel p) { return PaivaPack.config().hiddenPanels.contains(p.id); }

    /** Para os testes: os painéis que estão sendo desenhados no jogo. */
    public static List<String> seen() { return shown.stream().filter(p -> !p.empty() && !waits(p)).map(p -> p.id).toList(); }

    /** Os que têm a função ligada, até os ocultos. */
    static List<Panel> enabled() {
        List<Panel> on = new ArrayList<>(panels.size());
        for (Panel p : panels) if (p.on.getAsBoolean()) on.add(p);
        return on;
    }

    /** Põe cada painel no seu lugar. Se não couberem todos, em uma tela pequena, eles diminuem juntos até caber. @return se couberam */
    static boolean layout(List<Panel> list, int width, int height) {
        Occupied.follow(width, height);
        for (float size : SIZES) if (arrange(list, width, height, size, true)) return true;
        for (float size : SMALLER) if (arrange(list, width, height, size, false)) return true; // o chat some sozinho: em último caso, ficam por cima dele
        return false;
    }

    /** No jogo, ninguém cobre ninguém. O editor mostra o lugar escolhido de verdade, e lá quem propõe é o Arrumar. */
    private static void separate() {
        List<Panel> all = shown.stream().filter(p -> !p.empty()).toList();
        float s = Ink.scale();
        List<Apart.Box> got = Apart.of(all.stream().map(p -> new Apart.Box(p.left(), p.top(), p.width(), p.height(), !p.placed() ? Apart.AUTO : p.locked() ? Apart.LOCKED : Apart.PLACED)).toList(),
                drawnWidth, drawnHeight, Math.round((Kit.themed() ? APART : GAP) * s), Math.max(1, Math.round(4 * s)));
        for (int i = 0; i < all.size(); i++) all.get(i).put(got.get(i).x(), got.get(i).y());
    }

    /** A ordem em que foram criados é a ordem na pilha. @return se todos couberam */
    private static boolean arrange(List<Panel> list, int width, int height, float size, boolean chat) {
        Panel.fit(size);
        float s = Ink.scale();
        boolean fits = true;
        int[] board = Occupied.board();
        for (Panel p : list) if (p.resting()) {
            p.rest(width, height, Math.round(EDGE * s));
            board = new int[] {p.top(), p.top() + p.height(), width - p.left()};
        }
        int[] talk = chat ? Occupied.chat() : null;
        List<Panel> done = new ArrayList<>();
        for (Stack.Side side : SIDES) {
            Stack stack = new Stack(side, width, height, Math.round(EDGE * s), Math.round((Kit.themed() ? APART : GAP) * s));
            if (board != null) stack.avoid(width - board[2], board[0], width, board[1], true);
            if (talk != null) stack.avoid(0, talk[0], talk[2], talk[1], true);
            for (Panel p : done) stack.avoid(p.left(), p.top(), p.left() + p.width(), p.top() + p.height(), p.side != Stack.Side.TOP || side == Stack.Side.CORNER);
            int shared = 0;
            for (Panel p : list) if (p.side == side) shared = Math.max(shared, p.asks());
            for (Panel p : list) {
                if (p.side != side || p.resting()) continue;
                p.settle(stack, shared, width, height);
                if (p.stacked()) done.add(p);
            }
            fits &= !stack.crowded();
        }
        return fits;
    }

    /** Até onde os painéis ocupam o meio do topo da tela. */
    static float busy() { return busy; }

    /** O que o painel mostra agora. */
    public static List<Row> rows(String id) {
        return panels.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow().rows();
    }

    /** Para os testes: esquerda, alto, largura e altura de um painel na tela, em pontos reais. */
    public static int[] bounds(String id) {
        Panel p = panels.stream().filter(k -> k.id.equals(id)).findFirst().orElseThrow();
        return new int[] {p.left(), p.top(), p.width(), p.height()};
    }

    /** Para os testes: o título que está à vista. */
    public static String title(String id) { return panels.stream().filter(k -> k.id.equals(id)).findFirst().orElseThrow().title(); }

    /** Para os testes: os itens que um painel desenhou, com o lugar de cada um. */
    public static List<PanelOwners.Mark> marks(String id) { return panels.stream().filter(k -> k.id.equals(id)).findFirst().orElseThrow().marks(); }

    /** Para os testes: o placar do jogo, como {@link Occupied#board()}. */
    public static int[] board() {
        int[] ours = bounds(BoardPanel.ID);
        return BoardPanel.replaces() ? new int[] {ours[1], ours[1] + ours[3], Minecraft.getInstance().getWindow().getWidth() - ours[0]} : Occupied.board();
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>)) { // a tela que pediu o lugar fechou
            make(null);
            cover(Integer.MAX_VALUE); // o editor desenha o baú atrás dele, e a lista de itens pede o lugar de novo
        }
        var window = Minecraft.getInstance().getWindow();
        if (changed || drawnWith != Atlas.generation() || drawnWidth != window.getWidth() || drawnHeight != window.getHeight()) {
            changed = false;
            ink.start();
            drawnWith = Atlas.generation();
            drawnWidth = window.getWidth();
            drawnHeight = window.getHeight();
            layout(shown, drawnWidth, drawnHeight);
            if (PaivaPack.config().panelsApart) separate();
            busy = 0;
            for (Panel p : shown) {
                if (waits(p)) continue;
                p.draw(ink, 1);
                busy = Math.max(busy, p.centerEnd(drawnWidth, drawnHeight));
            }
        }
        ink.show(g);
        float gui = window.getGuiScale();
        for (Panel p : shown) {
            if (p.empty() || waits(p)) continue;
            p.icons(g, gui);
            p.over(g);
        }
    }

    /** Verdadeiro se a interface está à vista: o F1 esconde a do jogo e a nossa. */
    public static boolean visible() {
        return !Minecraft.getInstance().gui.hud.isHidden() && !(Minecraft.getInstance().gui.screen() instanceof Curtain c && c.closed()) && !DebugPanel.alone();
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
            List<Panel> on = enabled();
            List<Panel> now = drawn(on);
            changed |= !now.equals(shown);
            shown = now;
            changed |= Occupied.update();
            boolean editing = mc.gui.screen() instanceof HudEditor;
            for (Panel p : on) { // o oculto segue contando: ele volta com tudo o que aconteceu
                changed |= p.update();
                if (editing) p.showSample();
            }
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, PANELS,
                (g, delta) -> {
                    if (SkyBlock.active() && visible() && !ChestValue.listing() && !ProfitPanel.showing()
                            && !(Minecraft.getInstance().gui.screen() instanceof HudEditor)) draw(g);
                });
        for (Identifier id : VANILLA) {
            HudElementRegistry.replaceElement(id, before -> (g, delta) -> {
                if (Minecraft.getInstance().gui.screen() instanceof Curtain) return;
                if ((id == VanillaHudElements.BOSS_BAR || id == VanillaHudElements.SCOREBOARD || id == VanillaHudElements.MOB_EFFECTS) && DebugPanel.alone()) return;
                if (id == VanillaHudElements.SCOREBOARD && BoardPanel.replaces()) return;
                if (id == VanillaHudElements.CHAT && low()) return;
                if (id == VanillaHudElements.BOSS_BAR && PaivaPack.config().hideBossBar && SkyBlock.active()) return;
                if ((id == VanillaHudElements.HEALTH_BAR || id == VanillaHudElements.FOOD_BAR || id == VanillaHudElements.ARMOR_BAR)
                        && VitalBars.showing()) return;
                before.extractRenderState(g, delta);
            });
        }
        DarkMode.register();
        DebugPanel.register();
        Labels.register();
        Alerts.register();
        Countdown.register();
        DropReel.register();
        DropShow.register();
        ScreenExtras.register();
        BeforeLeaving.register();
        VitalBars.register();
        TabPanel.register();
        BoardPanel.register(PaivaPack.config());
        Notices.register();
    }
}
