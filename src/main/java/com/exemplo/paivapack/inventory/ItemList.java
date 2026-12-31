package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.ui.ItemScreen;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Todos os itens do SkyBlock ao lado do inventário, em páginas. A barra de pesquisa fica embaixo dela e filtra a lista. Um clique abre o item no
 * Bazar ou na casa de leilões, e o botão direito abre a página dele aqui no mod. Só a página à vista é desenhada.
 */
public final class ItemList {
    /** Medidas da interface do jogo. */
    private static final int CELL = 18;
    private static final int MOST = 9;
    private static final int LEAST = 3;
    private static final int EDGE = 6;
    private static final int HEAD = 20;
    /** O botão de cada seta, no alto da lista. */
    private static final int ARROW = 16;
    private static final Ink back = new Ink();

    private static List<Catalog.Entry> found = List.of();
    private static Catalog foundIn;
    private static String foundFor;
    private static int page;
    /** A área da grade; {@code columns} zero quando não há espaço. */
    private static int x;
    private static int y;
    private static int columns;
    private static int rows;

    /** Quanto o fundo passa dos itens; a barra de pesquisa tem as mesmas bordas. */
    private static final int PAD = 3;

    /** Quanto a lista está maior que o normal: as medidas daqui são as dela, e não as da tela. */
    private static float size = 1;

    private ItemList() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            columns = 0;
            if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen || Untouched.is(screen)) return;
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> draw(g, container, mx / size, my / size));
            ScreenEvents.remove(screen).register(s -> {
                columns = 0;
                Hud.cover(Integer.MAX_VALUE);
            });
            Clicks.handle(screen, event -> {
                double ex = event.x() / size;
                double ey = event.y() / size;
                if (!inside(ex, ey)) return false;
                int turn = arrow(ex, ey);
                if (turn != 0) {
                    if (turn(turn)) click(mc);
                    return true;
                }
                Catalog.Entry e = at(ex, ey);
                // Com um item na mão, o clique não faz nada, e também não joga o item fora
                if (e == null || !container.getMenu().getCarried().isEmpty()) return true;
                String command = event.button() == 0 ? market(e) : null;
                if (command != null) {
                    click(mc);
                    KeyCommands.send(command);
                } else if (event.button() <= 1 && Cofl.known(e.id())) {
                    click(mc);
                    mc.gui.setScreen(new ItemScreen(screen, e.id(), ItemStack.EMPTY));
                }
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, across, turn) -> {
                if (!inside(mx / size, my / size)) return true;
                turn(-(int) Math.signum(turn));
                return false;
            });
        });
    }

    private static void click(Minecraft mc) { mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }

    private static boolean turn(int by) {
        int next = Math.clamp(page + by, 0, last());
        if (next == page) return false;
        page = next;
        return true;
    }

    /** Onde o item é vendido: o comando do Bazar ou da casa de leilões; nulo se ele não é vendido ou a opção está desligada. */
    private static String market(Catalog.Entry e) {
        Prices prices = Market.prices();
        if (!PaivaPack.config().itemListMarket || prices == null || !prices.bazaar(e.id()) && prices.of(e.id()) <= 0) return null;
        return Improve.market(prices, e.id(), e.name());
    }

    /** Verdadeiro enquanto a lista está na tela. */
    public static boolean showing() { return columns > 0; }

    /** Para os testes: quantos itens há na lista e o meio do primeiro, em medidas da interface. */
    public static int[] first() { return new int[] {found.size(), Math.round((x + CELL / 2F) * size), Math.round((y + CELL / 2F) * size)}; }

    /** Para os testes: a página à vista, a contar do zero, e o meio da seta de avançar. */
    public static int page() { return page; }

    public static int[] next() { return new int[] {Math.round((x + columns * CELL - ARROW / 2F) * size), Math.round((y - HEAD + ARROW / 2F) * size)}; }

    /** A última página, a contar do zero. */
    private static int last() { return columns == 0 ? 0 : Math.max(0, (found.size() - 1) / (columns * rows)); }

    private static boolean inside(double mx, double my) { return columns > 0 && mx >= x - EDGE && my >= y - HEAD && my < y + rows * CELL + 2; }

    /** @return -1 na seta de voltar, 1 na de avançar, 0 fora delas */
    private static int arrow(double mx, double my) {
        if (columns == 0 || last() == 0 || my < y - HEAD || my >= y - HEAD + ARROW) return 0;
        int right = x + columns * CELL;
        return mx >= right - ARROW && mx < right ? 1 : mx >= right - ARROW - wide() - ARROW && mx < right - ARROW - wide() ? -1 : 0;
    }

    /** O espaço do "12 / 34" entre as setas. */
    private static int wide() { return last() >= 99 ? 44 : 34; }

    private static Catalog.Entry at(double mx, double my) {
        int column = (int) Math.floor((mx - x) / CELL);
        int line = (int) Math.floor((my - y) / CELL);
        if (columns == 0 || column < 0 || column >= columns || line < 0 || line >= rows) return null;
        int i = (page * rows + line) * columns + column;
        return i < found.size() ? found.get(i) : null;
    }

    /** Do baú até a beirada direita da tela, acima da barra de pesquisa quando ela está nesse canto. */
    private static void place(AbstractContainerScreen<?> screen) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        size = (float) PaivaPack.config().size(Size.ITEMS);
        int free = screen.width - at.paivapack$left() - at.paivapack$width() - InventoryExtras.widthRight(screen);
        size = Math.min(size, Math.max(1, free / (float) (LEAST * CELL + 3 * EDGE))); // não some por ser grande demais
        int screenW = Math.round(screen.width / size);
        int screenH = Math.round(screen.height / size);
        int wide = Math.min(MOST, ((int) (free / size) - 3 * EDGE) / CELL);
        columns = PaivaPack.config().itemList && SkyBlock.active() && wide >= LEAST ? wide : 0;
        if (columns == 0) return;
        x = screenW - EDGE - columns * CELL;
        y = EDGE + HEAD - 2;
        rows = Math.max(1, (screenH - y - EDGE - (PaivaPack.config().search ? Math.round((ItemSearch.HEIGHT + ItemSearch.GAP) / size) + PAD : 0)) / CELL);
    }

    /** Onde a barra de pesquisa cabe, logo embaixo da lista: esquerda, alto e largura; nulo sem a lista na tela. */
    static int[] below(AbstractContainerScreen<?> screen) {
        if (screen instanceof CreativeModeInventoryScreen) return null;
        place(screen);
        return columns == 0 ? null : new int[] {Math.round((x - PAD) * size), Math.round((y + rows * CELL + PAD) * size) + ItemSearch.GAP, Math.round((columns * CELL + 2 * PAD) * size)};
    }

    private static void look(Catalog all) {
        String query = ItemSearch.query();
        if (all == foundIn && query.equals(foundFor)) return;
        if (!query.equals(foundFor)) page = 0;
        foundIn = all;
        foundFor = query;
        List<Catalog.Entry> next = new ArrayList<>(query.isBlank() ? all.entries() : all.find(query));
        if (query.isBlank()) next.sort(Comparator.comparing(Catalog.Entry::name));
        found = next;
    }

    private static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, float mx, float my) {
        place(screen);
        float gui = Minecraft.getInstance().getWindow().getGuiScale() * size;
        Hud.cover(columns == 0 ? Integer.MAX_VALUE : Math.round((x - EDGE) * gui));
        Catalog all = columns == 0 ? null : ItemDrawer.catalog();
        if (all == null) return;
        look(all);
        page = Math.min(page, last());
        Catalog.Entry over = at(mx, my);
        float s = Ink.scale(Size.ITEMS);
        back.start();
        head(gui, s, arrow(mx, my));
        int i = page * rows * columns;
        int end = Math.min(found.size(), i + rows * columns);
        int lines = (end - i + columns - 1) / columns;
        if (lines > 0) Kit.sheet(back, (x - PAD) * gui, (y - PAD) * gui, (columns * CELL + 2 * PAD) * gui, (lines * CELL + 2 * PAD) * gui, 7 * gui, 0.55);
        for (int k = i; k < end; k++) {
            Catalog.Entry e = found.get(k);
            float left = (x + (k - i) % columns * CELL + 0.5F) * gui;
            float top = (y + (k - i) / columns * CELL + 0.5F) * gui;
            int tint = Rarity.soft(e.tier().isEmpty() ? "COMMON" : e.tier());
            back.round(left, top, (CELL - 1) * gui, (CELL - 1) * gui, 4 * gui, Colors.argb(e == over ? 0.42 : 0.13, tint));
            if (e == over) back.ring(left, top, (CELL - 1) * gui, (CELL - 1) * gui, 4 * gui, Math.max(1, Math.round(s)), Colors.argb(0.9, tint));
        }
        back.show(g);
        g.pose().pushMatrix();
        g.pose().scale(size);
        for (int k = i; k < end; k++) g.item(ItemDrawer.of(found.get(k).id()), x + (k - i) % columns * CELL + 1, y + (k - i) / columns * CELL + 1);
        g.pose().popMatrix();
        if (over != null) describe(g, over, mx * gui, my * gui);
    }

    /** Quantos itens há e, à direita, as setas com a página no meio. */
    private static void head(float gui, float s, int over) {
        Type small = Style.LABEL.at(Math.max(s, gui * 0.42F));
        float base = (y - HEAD + ARROW / 2F) * gui + small.width("0") * 0.6F;
        String many = found.isEmpty() ? t("Nada encontrado", "Nothing found") : found.size() == 1 ? t("1 item", "1 item") : thousands(found.size()) + t(" itens", " items");
        float right = (x + columns * CELL) * gui;
        float room = right - (last() == 0 ? 0 : (2 * ARROW + wide() + 2) * gui) - (x + 0.5F) * gui;
        if (small.width(many) > room) many = thousands(found.size()); // com a lista grande em tela pequena, só o número, ou nada
        if (small.width(many) <= room) back.shaded(small, many, (x + 0.5F) * gui, base, Colors.argb(1, 0xBDBDBD));
        if (last() == 0) return;
        String at = page + 1 + " / " + (last() + 1);
        back.shaded(small, at, right - (ARROW + wide() / 2F) * gui - small.width(at) / 2, base, 0xFFFFFFFF);
        Type sign = Style.VALUE.at(Math.max(s, gui * 0.42F) * 1.25F);
        for (int side = -1; side <= 1; side += 2) {
            float left = side > 0 ? right - ARROW * gui : right - (2 * ARROW + wide()) * gui;
            boolean on = side > 0 ? page < last() : page > 0;
            back.round(left, (y - HEAD) * gui, ARROW * gui, (ARROW - 1) * gui, 5 * gui, Colors.argb(on && over == side ? 0.3 : 0.12, Colors.WHITE));
            String mark = side > 0 ? "›" : "‹";
            back.text(sign, mark, left + (ARROW * gui - sign.width(mark)) / 2, base + 0.5F * gui, Colors.argb(on ? 1 : 0.3, Colors.WHITE));
        }
    }

    private static String thousands(int n) { return String.format(java.util.Locale.ROOT, "%,d", n).replace(',', t(".", ",").charAt(0)); }

    /** O nome, o tipo e quanto custa, ao lado do mouse. */
    private static void describe(GuiGraphicsExtractor g, Catalog.Entry e, float mx, float my) {
        List<Row> lines = new ArrayList<>();
        Prices prices = Market.prices();
        double sell = prices == null ? 0 : prices.of(e.id());
        if (prices != null && prices.bazaar(e.id())) {
            lines.add(Row.of(t("Comprar", "Buy"), Prices.format(prices.buy(e.id()))));
            lines.add(Row.of(t("Vender", "Sell"), Prices.format(sell)));
        } else if (sell > 0) {
            lines.add(Row.of(t("Menor leilão", "Lowest BIN"), Prices.format(sell)));
        }
        if (e.npc() > 0) lines.add(Row.of("NPC", Prices.format(e.npc())));
        String sold = market(e);
        String how = sold == null ? "" : sold.startsWith("bz ") ? t("Clique: abrir no Bazar", "Click: open in the Bazaar") : t("Clique: procurar na AH", "Click: search the AH");
        String more = !Cofl.known(e.id()) ? "" : sold == null ? t("Clique: preços e gráfico", "Click: prices and chart") : t("Botão direito: preços e gráfico", "Right click: prices and chart");
        List<String> hints = java.util.stream.Stream.of(how, more).filter(h -> !h.isEmpty()).toList();
        String tier = e.tier().isEmpty() ? "COMMON" : e.tier();
        String kind = ItemNames.of(tier) + (e.category().isEmpty() ? "" : " " + ItemNames.of(e.category()));
        HoverNote.draw(g, e.name(), Rarity.soft(tier), kind, lines, hints, mx, my, true); // a lista está na beirada direita: a nota abre para o lado do baú
    }
}
