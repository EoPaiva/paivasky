package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.core.StorageGrid;
import com.exemplo.paivapack.core.StorageGrid.Place;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.mixin.SlotAccessor;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Todas as páginas do Ender Chest e todas as mochilas na mesma tela. A que o servidor abriu é o baú de sempre, só que em outro lugar da
 * tela: arrastar, Shift, teclas e proteções continuam iguais. As outras são o que o jogador viu nelas da última vez, e um clique abre.
 */
public final class StorageBoard {
    private static final int EDGE = 8;
    /** Do fim das páginas até o inventário: a linha do nome dele. */
    private static final int BOTTOM = 97;
    /** Um espaço que não aparece vai para fora da tela. */
    private static final int AWAY = -10_000;
    private static final int UNSEEN_ROWS = 2;
    private static final int WHEEL = 40;
    private static final long FLASH = 1400;
    private static final String KNOWN = "paginas.";

    private static final Ink under = new Ink();
    private static final Ink over = new Ink();

    /** Quadros sem a textura do baú passar por aqui antes de desistir: outro mod cuida dela. */
    private static final int BLIND = 3;

    private static ContainerScreen screen;
    /** Onde o jogo punha tudo, para devolver a tela como era. */
    private static int[] home;
    private static int blind;
    private static ContainerScreen refused;
    private static String open;
    private static StorageGrid grid;
    private static final Map<String, List<ItemStack>> seen = new LinkedHashMap<>();
    private static final List<Integer> rows = new ArrayList<>();
    private static int version = -1;
    private static int view;
    private static double scroll;
    private static double target;
    private static long last;
    private static int drawn;
    private static boolean more;
    private static Place hovered;
    private static int hoveredSlot;
    /** O item clicado em uma página fechada: ele pisca quando ela abre. */
    private static String wanted = "";
    private static int wantedSlot;
    private static long flash;

    private StorageBoard() { }

    /** Antes dos outros painéis de baú, que se ajeitam em volta do lugar que esta tela ocupa. */
    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, now, width, height) -> {
            if (!(now instanceof ContainerScreen chest)) return;
            String title = Texts.plain(chest.getTitle());
            if (title.equals("Storage")) ScreenEvents.remove(now).register(s -> learn(chest));
            String page = PaivaPack.config().storageBoard && KeyCommands.onHypixel() ? Storage.page(title) : null;
            if (page == null || chest == refused) return;
            boolean first = screen != chest;
            screen = chest;
            if (first) {
                home = home(chest);
                blind = 0;
            }
            open = page;
            unlocked(page, Storage.enderPages(title));
            version = -1;
            if (first) flash = page.equals(wanted) ? System.currentTimeMillis() : 0;
            wanted = "";
            arrange();
            if (first) scroll = target = grid.showing(open, target, view);
            slots();
            fit();
            ScreenEvents.remove(now).register(s -> {
                if (refused == chest) refused = null;
                if (screen != chest) return;
                screen = null;
                if (mc.getWindow().getGuiScale() != normal(mc)) mc.getWindow().setGuiScale(normal(mc));
            });
            // O conteúdo chega um pouco depois da tela, e com ele a seta que diz se há outra página
            ScreenEvents.afterTick(now).register(s -> { if (screen == chest && next() != more) {
                arrange();
                fit();
            } });
            ScreenEvents.afterForeground(now).register((s, g, mx, my, delta) -> { if (screen == chest && ++blind > BLIND) giveUp(chest); });
            ScreenMouseEvents.allowMouseScroll(now).register((s, mx, my, across, turn) -> {
                // Ao lado pode haver a lista de itens de outro mod
                if (screen != chest || my >= top() + view || mx < left() || mx >= left() + at().paivapack$width()) return true;
                target = grid.clamp(target - turn * WHEEL, view);
                return false;
            });
            Clicks.handle(now, event -> click(event.button()));
        });
    }

    private static int[] home(ContainerScreen chest) {
        var slots = chest.getMenu().slots;
        int[] all = new int[2 + 2 * slots.size()];
        all[0] = ((ContainerScreenAccessor) chest).paivapack$width();
        all[1] = ((ContainerScreenAccessor) chest).paivapack$height();
        for (int i = 0; i < slots.size(); i++) {
            all[2 + 2 * i] = slots.get(i).x;
            all[3 + 2 * i] = slots.get(i).y;
        }
        return all;
    }

    /** Outro mod desenha este baú: tudo volta ao lugar do jogo, porque espaço que não se vê não pode receber clique. */
    private static void giveUp(ContainerScreen chest) {
        refused = chest;
        ContainerScreenAccessor at = at();
        screen = null;
        at.paivapack$width(home[0]);
        at.paivapack$height(home[1]);
        var slots = chest.getMenu().slots;
        for (int i = 0; i < slots.size() && 3 + 2 * i < home.length; i++) {
            ((SlotAccessor) slots.get(i)).paivapack$x(home[2 + 2 * i]);
            ((SlotAccessor) slots.get(i)).paivapack$y(home[3 + 2 * i]);
        }
        Minecraft mc = Minecraft.getInstance();
        mc.schedule(() -> {
            if (mc.gui.screen() != chest) return;
            if (mc.getWindow().getGuiScale() != normal(mc)) mc.getWindow().setGuiScale(normal(mc));
            chest.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        });
    }

    public static boolean on(Screen now) { return now != null && now == screen; }

    /** Quantas páginas aparecem, para o teste. */
    public static List<String> pages() { return grid == null ? List.of() : grid.places.stream().map(Place::page).toList(); }

    /** O meio de um espaço de uma página, em pontos da tela, para o teste. */
    public static double[] middle(String page, int slot) {
        Place p = grid.find(page);
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        return new double[] {(left() + p.x() + slot % 9 * StorageGrid.SLOT + 9) * gui, (top() + p.y() + StorageGrid.HEAD + slot / 9 * StorageGrid.SLOT + 9 - scroll) * gui};
    }

    /** O menu Storage diz quais páginas existem; as que faltam ou foram tiradas de lá deixam de aparecer. */
    private static void learn(ContainerScreen menu) {
        String profile = Profile.id();
        List<String> there = new ArrayList<>();
        for (Slot s : menu.getMenu().slots) {
            if (s.container instanceof Inventory || !s.hasItem() || s.getItem().is(Items.STAINED_GLASS_PANE.red())) continue;
            String page = Storage.button(Texts.plain(s.getItem().getHoverName()));
            if (page != null) there.add(page);
        }
        if (profile == null || there.isEmpty()) return; // fechou antes de o conteúdo chegar
        Notebook notes = Notes.book();
        for (int i = 1; i <= 27; i++) {
            String page = i <= 9 ? "Ender Chest " + i : "Backpack " + (i - 9);
            int exists = there.contains(page) ? 1 : -1;
            if (notes.get(key(profile, page)) != exists) notes.set(key(profile, page), exists);
        }
        version = -1;
    }

    /** A página aberta existe, e o título dela conta as do Ender Chest. Vale mais que o menu Storage, que pode ter sido visto antes de liberar outra. */
    private static void unlocked(String page, int ender) {
        String profile = Profile.id();
        if (profile == null) return;
        Notebook notes = Notes.book();
        if (notes.get(key(profile, page)) != 1) notes.set(key(profile, page), 1);
        for (int i = 1; i <= Math.min(9, ender); i++) {
            String one = key(profile, "Ender Chest " + i);
            if (notes.get(one) != 1) notes.set(one, 1);
        }
    }

    private static String key(String profile, String page) { return KNOWN + profile + "." + page; }

    private static int left() { return at().paivapack$left(); }

    private static int top() { return at().paivapack$top(); }

    private static ContainerScreenAccessor at() { return (ContainerScreenAccessor) screen; }

    /** A página aberta tem uma linha de botões do jogo antes do que está guardado. */
    private static int openRows() {
        int count = 0;
        for (Slot s : screen.getMenu().slots) if (!(s.container instanceof Inventory)) count++;
        return Math.max(1, count / 9 - 1);
    }

    private static boolean next() {
        for (Slot s : screen.getMenu().slots) {
            if (!(s.container instanceof Inventory) && s.index < 9 && Texts.plain(s.getItem().getHoverName()).strip().equals("Next Page")) return true;
        }
        return false;
    }

    /** A escala que o jogador escolheu nas opções do jogo. */
    private static int normal(Minecraft mc) { return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()); }

    /** Diminui a interface só enquanto esta tela está aberta, para o Ender Chest inteiro caber. A tela se refaz fora deste evento, antes do próximo quadro. */
    private static void fit() {
        Minecraft mc = Minecraft.getInstance();
        ContainerScreen chest = screen;
        int scale = scale(mc);
        if (scale == mc.getWindow().getGuiScale()) return;
        mc.schedule(() -> {
            if (screen != chest || mc.gui.screen() != chest || scale(mc) == mc.getWindow().getGuiScale()) return;
            mc.getWindow().setGuiScale(scale(mc));
            chest.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        });
    }

    private static int scale(Minecraft mc) {
        if (!PaivaPack.config().storageBoardFit) return normal(mc);
        return StorageGrid.scale(List.copyOf(seen.keySet()), rows, mc.getWindow().getWidth(), mc.getWindow().getHeight(), normal(mc), EDGE, EDGE + below() + BOTTOM);
    }

    private static int below() { return PaivaPack.config().search ? ItemSearch.HEIGHT + 2 * ItemSearch.GAP : EDGE; }

    /** Quais páginas existem e onde fica cada uma. O tamanho da janela do jogo muda junto, para os outros painéis se afastarem. */
    private static void arrange() {
        version = StoragePreview.version();
        seen.clear();
        Map<String, List<ItemStack>> all = StoragePreview.all();
        more = next();
        String after = open.startsWith("Ender") && more ? "Ender Chest " + (Integer.parseInt(open.substring(12)) + 1) : "";
        int free = Storage.enderPages(Texts.plain(screen.getTitle())); // mesmo sem saber o perfil
        rows.clear();
        for (int i = 1; i <= 27; i++) {
            String page = i <= 9 ? "Ender Chest " + i : "Backpack " + (i - 9);
            long known = Profile.id() == null ? 0 : Notes.book().get(key(Profile.id(), page));
            List<ItemStack> items = all.get(page);
            boolean mine = page.equals(open);
            if (!mine && i > free && !page.equals(after) && (known < 0 || items == null && known == 0)) continue;
            seen.put(page, items == null ? List.of() : items);
            rows.add(mine ? openRows() : items == null ? UNSEEN_ROWS : (items.size() + 8) / 9);
        }
        grid = StorageGrid.of(List.copyOf(seen.keySet()), rows, screen.width - 2 * EDGE);
        int most = screen.height - EDGE - below() - BOTTOM;
        view = Math.min(most, grid.height);
        int wide = Math.max(176, grid.width);
        int tall = view + BOTTOM;
        at().paivapack$width(wide);
        at().paivapack$height(tall);
        at().paivapack$left((screen.width - wide) / 2);
        at().paivapack$top(EDGE + (most - view) / 2);
        target = grid.clamp(target, view);
        drawn = 0;
    }

    private static void slots() {
        Place mine = grid.find(open);
        int side = (at().paivapack$width() - StorageGrid.WIDE) / 2;
        int bottom = at().paivapack$height();
        for (Slot s : screen.getMenu().slots) {
            int x;
            int y;
            if (s.container instanceof Inventory) {
                int i = s.getContainerSlot();
                x = side + i % 9 * StorageGrid.SLOT + 1;
                y = i < 9 ? bottom - 24 : bottom - 82 + (i / 9 - 1) * StorageGrid.SLOT;
            } else {
                int i = s.index - 9;
                double line = mine.y() + StorageGrid.HEAD + Math.floorDiv(i, 9) * StorageGrid.SLOT - scroll;
                boolean shown = i >= 0 && StorageGrid.inside(line, StorageGrid.SLOT, view);
                x = shown ? mine.x() + i % 9 * StorageGrid.SLOT + 1 : AWAY;
                y = shown ? (int) Math.round(line) + 1 : AWAY;
            }
            if (s.x != x) ((SlotAccessor) s).paivapack$x(x);
            if (s.y != y) ((SlotAccessor) s).paivapack$y(y);
        }
    }

    /** No lugar da textura do baú, antes de o jogo ver em cima de qual espaço o mouse está. */
    static void paint(GuiGraphicsExtractor g) {
        blind = 0;
        if (version != StoragePreview.version()) arrange();
        long now = System.currentTimeMillis();
        double step = 1 - Math.exp(-(Math.min(100, now - last)) / 55.0);
        last = now;
        scroll = Math.abs(target - scroll) < 0.4 ? target : scroll + (target - scroll) * step;
        slots();
        point();
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        String query = PaivaPack.config().search ? ItemSearch.query() : "";
        boolean looking = !Search.isEmpty(query);
        int state = Objects.hash(scroll, hovered, gui, screen.width, screen.height, Atlas.generation(), query, version, PaivaPack.config().menuDark);
        boolean flashing = now - flash < FLASH;
        if (state != drawn || flashing) {
            drawn = flashing ? 0 : state;
            build(gui, looking, flashing ? 1 - (now - flash) / (double) FLASH : 0);
        }
        under.show(g);
        items(g);
        over.show(g);
        if (hovered != null && hoveredSlot >= 0 && Minecraft.getInstance().player.containerMenu.getCarried().isEmpty()) {
            List<ItemStack> items = seen.get(hovered.page());
            ItemStack item = hoveredSlot < items.size() ? items.get(hoveredSlot) : ItemStack.EMPTY;
            if (!item.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, item, (int) mouse(true), (int) mouse(false));
        }
    }

    private static double mouse(boolean across) {
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        return across ? mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth() : mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
    }

    /** Em cima de qual página fechada o mouse está. */
    private static void point() {
        double x = mouse(true) - left();
        double y = mouse(false) - top();
        hovered = y < 0 || y >= view ? null : grid.at(x, y + scroll);
        if (hovered != null && hovered.page().equals(open)) hovered = null;
        hoveredSlot = hovered == null ? -1 : StorageGrid.slot(hovered, x, y + scroll);
        if (hoveredSlot >= 0 && !StorageGrid.inside(hovered.y() + StorageGrid.HEAD + hoveredSlot / 9 * StorageGrid.SLOT - scroll, StorageGrid.SLOT, view)) hoveredSlot = -1;
    }

    private static void build(int gui, boolean looking, double flash) {
        float x0 = left() * gui;
        float y0 = top() * gui;
        int thin = Math.max(1, Math.round(gui / 3F));
        Type name = Style.VALUE.at(gui * 0.56F);
        Type small = Style.DETAIL.at(gui * 0.5F);
        under.start();
        over.start();
        var window = Minecraft.getInstance().getWindow();
        under.rect(0, 0, window.getWidth(), window.getHeight(), Colors.argb(PaivaPack.config().menuDark, Colors.BLACK));
        for (Place p : grid.places) {
            boolean mine = p.page().equals(open);
            boolean lit = mine || p == hovered;
            List<ItemStack> items = seen.get(p.page());
            float x = x0 + p.x() * gui;
            double head = p.y() - scroll;
            if (StorageGrid.inside(head, StorageGrid.HEAD, view)) {
                float base = y0 + (float) (head + 8.5) * gui;
                int count = mine ? stored() : (int) items.stream().filter(i -> !i.isEmpty()).count();
                String full = mine || !items.isEmpty() ? count + "/" + p.rows() * 9 : "";
                float side = small.width(full);
                under.text(name, name.fit(StoragePreview.label(p.page()), StorageGrid.WIDE * gui - side - 8 * gui), x, base, Colors.argb(lit ? 1 : 0.62, Colors.WHITE));
                under.text(small, full, x + StorageGrid.WIDE * gui - side - gui, base, Colors.argb(lit ? 0.75 : 0.42, Colors.WHITE));
                if (mine) under.rect(x, y0 + (float) (head + StorageGrid.HEAD - 1.5) * gui, StorageGrid.WIDE * gui - gui, thin, Colors.argb(0.85, Colors.WHITE));
            }
            for (int row = 0; row < p.rows(); row++) {
                double line = p.y() + StorageGrid.HEAD + row * StorageGrid.SLOT - scroll;
                if (!StorageGrid.inside(line, StorageGrid.SLOT, view)) continue;
                float y = y0 + Math.round(line) * gui;
                for (int i = 0; i < 9; i++) cell(x + i * StorageGrid.SLOT * gui, y, gui, thin, mine ? 0.3 : p == hovered ? 0.2 : 0);
                if (mine) {
                    if (flash > 0 && wantedSlot / 9 == row) {
                        float grow = (float) (3 * flash) * gui;
                        over.ring(x + wantedSlot % 9 * StorageGrid.SLOT * gui - grow, y - grow, StorageGrid.SLOT * gui + 2 * grow, StorageGrid.SLOT * gui + 2 * grow, 4 * gui, 2 * thin, Colors.argb(flash, Colors.READY));
                    }
                    continue;
                }
                // As fechadas ficam mais apagadas, a não ser a que está embaixo do mouse; na pesquisa, só o que foi achado acende
                for (int i = 0; i < 9; i++) {
                    int n = row * 9 + i;
                    ItemStack item = n < items.size() ? items.get(n) : ItemStack.EMPTY;
                    if (item.isEmpty()) continue;
                    float cx = x + i * StorageGrid.SLOT * gui;
                    boolean found = looking && ItemSearch.found(item);
                    if (found) over.ring(cx, y, StorageGrid.SLOT * gui, StorageGrid.SLOT * gui, 3 * gui, thin, Colors.argb(1, Colors.WHITE));
                    else if (looking || p != hovered) over.rect(cx + gui, y + gui, 16 * gui, 16 * gui, Colors.argb(looking ? 0.72 : 0.34, Colors.BLACK));
                }
            }
            double middle = p.y() + StorageGrid.HEAD + p.rows() * StorageGrid.SLOT / 2.0 - scroll;
            if (!mine && items.isEmpty() && StorageGrid.inside(middle - 9, 18, view)) {
                String say = t("Clique para ver", "Click to look");
                under.text(small, say, x + (StorageGrid.WIDE * gui - small.width(say)) / 2, y0 + (float) (middle + 2.5) * gui, Colors.argb(p == hovered ? 0.9 : 0.5, Colors.WHITE));
            }
        }
        inventory(gui, thin, name, x0, y0);
    }

    private static void inventory(int gui, int thin, Type name, float x0, float y0) {
        float side = x0 + (at().paivapack$width() - StorageGrid.WIDE) / 2F * gui;
        float bottom = y0 + at().paivapack$height() * gui;
        under.text(name, t("Inventário", "Inventory"), side, bottom - 87.5F * gui, Colors.argb(0.62, Colors.WHITE));
        for (int row = 0; row < 4; row++) {
            for (int i = 0; i < 9; i++) cell(side + i * StorageGrid.SLOT * gui, bottom - (row == 3 ? 25 : 83 - row * StorageGrid.SLOT) * gui, gui, thin, 0.18);
        }
        if (grid.height <= view) return;
        // A barra de rolagem é uma linha fina, à direita
        float x = x0 + (at().paivapack$width() + 4) * gui;
        float room = view * gui;
        float tall = room * view / grid.height;
        under.rect(x, y0, thin, room, Colors.argb(0.14, Colors.WHITE));
        under.rect(x, y0 + (room - tall) * (float) (scroll / (grid.height - view)), thin, tall, Colors.argb(0.85, Colors.WHITE));
    }

    private static void cell(float x, float y, int gui, int thin, double line) {
        float inset = gui / 2F;
        float size = StorageGrid.SLOT * gui - 2 * inset;
        under.round(x + inset, y + inset, size, size, 3 * gui, Colors.argb(0.06, Colors.WHITE));
        if (line > 0) under.ring(x + inset, y + inset, size, size, 3 * gui, thin, Colors.argb(line, Colors.WHITE));
    }

    private static int stored() {
        int count = 0;
        for (Slot s : screen.getMenu().slots) if (!(s.container instanceof Inventory) && s.index >= 9 && s.hasItem()) count++;
        return count;
    }

    private static void items(GuiGraphicsExtractor g) {
        var font = Minecraft.getInstance().font;
        for (Place p : grid.places) {
            if (p.page().equals(open)) continue;
            List<ItemStack> items = seen.get(p.page());
            for (int i = 0; i < items.size(); i++) {
                ItemStack item = items.get(i);
                if (item.isEmpty()) continue;
                double line = p.y() + StorageGrid.HEAD + i / 9 * StorageGrid.SLOT - scroll;
                if (!StorageGrid.inside(line, StorageGrid.SLOT, view)) continue;
                int x = left() + p.x() + i % 9 * StorageGrid.SLOT + 1;
                int y = top() + (int) Math.round(line) + 1;
                RarityBack.draw(g, item, x, y);
                g.item(item, x, y);
                g.itemDecorations(font, item, x, y);
            }
        }
    }

    /** Um clique em uma página fechada abre só ela, com o mesmo comando que o jogador escreveria. */
    private static boolean click(int button) {
        point();
        if (hovered == null) return false;
        if (button != 0) return true;
        if (!screen.getMenu().getCarried().isEmpty()) {
            Alerts.quiet(t("Guarde o item da mão antes de trocar de página", "Put the held item away before changing pages"));
            return true;
        }
        wanted = hovered.page();
        wantedSlot = Math.max(0, hoveredSlot);
        List<ItemStack> items = seen.get(wanted);
        if (hoveredSlot < 0 || hoveredSlot >= items.size() || items.get(hoveredSlot).isEmpty()) wantedSlot = -1;
        KeyCommands.send(Storage.command(hovered.page()));
        return true;
    }
}
