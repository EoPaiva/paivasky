package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BitsShop;
import com.exemplo.paivapack.core.TradeWatch;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.ShardKeeper;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** À esquerda da Forge, da loja de Bits, dos minions, dos acessórios e do Party Finder: o que rende mais, o que falta ou quem está no grupo. A conta é refeita uma vez por segundo; o desenho só mostra. */
public final class ProfitPanel {
    /** Medidas da interface do jogo. */
    private static final int EDGE = 8;
    private static final int WIDE = 178;
    private static final int LEAST = 96;
    private static final int HEAD = 28;
    private static final int TALL = 22;
    private static final int SHORT = 14;
    private static final int SECTION = 19;
    private static final int EVERY = 20;
    /** Em uma troca o golpe leva menos de um segundo. */
    private static final int QUICK = 3;
    private static final int FOOT = 4;
    /** A altura de um baú grande: ao lado dele cabe uma página boa. */
    private static final int BIG_CHEST = 200;
    private static final Ink ink = new Ink();

    /** Quanto a lista está maior que o normal: as medidas daqui são as dela, e não as da tela. */
    private static float size = 1;
    private static AbstractContainerScreen<?> screen;
    private static Board board;
    /** Onde cada página começa. */
    private static final List<Integer> pages = new ArrayList<>();
    private static int page;
    private static int x;
    private static int y;
    private static int end;
    private static int width;

    private ProfitPanel() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, opened, w, h) -> {
            if (!(opened instanceof ContainerScreen || opened instanceof InventoryScreen) || !KeyCommands.onHypixel()) return;
            AbstractContainerScreen<?> chest = (AbstractContainerScreen<?>) opened;
            String named = Texts.plain(chest.getTitle());
            Supplier<Board> menu = chest instanceof ContainerScreen c ? source(c, named) : null;
            boolean orders = menu == null && PaivaPack.config().visitorList;
            Supplier<Board> source = orders ? () -> Visitors.orders(chest, named) : menu;
            if (source == null) return;
            screen = chest;
            board = null;
            page = 0;
            int[] ticks = {0};
            int every = orders ? QUICK : named.equals(PartyFinder.TITLE) ? PartyFinder.EVERY : TradeWatch.partner(named) != null || ReforgeGuard.is(named) || ShardKeeper.menu(named) ? QUICK : EVERY;
            ScreenEvents.afterTick(opened).register(s -> { if (ticks[0]++ % every == 1) board = SkyBlock.active() ? source.get() : null; });
            ScreenEvents.afterForeground(opened).register((s, g, mx, my, delta) -> draw(g, chest, mx / size, my / size));
            ScreenEvents.remove(opened).register(s -> {
                if (screen != s) return; // outro menu já tomou o lugar
                screen = null;
                board = null;
            });
            Clicks.handle(opened, event -> {
                double ex = event.x() / size;
                double ey = event.y() / size;
                if (!inside(ex, ey)) return false;
                if (!chest.getMenu().getCarried().isEmpty()) return true;
                if (event.button() == 0) click(source, ex, ey);
                Line l = event.button() == 1 ? line(ex, ey) : null;
                if (l != null && l.other() != null) {
                    sound();
                    KeyCommands.send(l.other());
                }
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(opened).register((s, mx, my, across, turn) -> {
                if (!inside(mx / size, my / size)) return true;
                page = Math.clamp(page - (int) Math.signum(turn), 0, Math.max(0, pages.size() - 1));
                return false;
            });
        });
    }

    private static Supplier<Board> source(ContainerScreen chest, String title) {
        Config c = PaivaPack.config();
        if (c.forgeProfit && Rankings.forge(title)) return Rankings::forge;
        if (c.bitsProfit && BitsShop.is(title)) return () -> Rankings.bits(chest.getMenu().slots);
        if (c.partyFinderStats && title.equals(PartyFinder.TITLE)) return PartyFinder.board(chest);
        if (c.askPrice && title.equals(SellHelp.TITLE)) return SellHelp.board(chest);
        if (c.accessories && title.contains("Accessory Bag")) return AccessoryList::board;
        Supplier<Board> trade = c.tradeGuard ? TradeGuard.board(chest, title) : null;
        if (trade != null) return trade;
        if (c.dryStreak && TableLog.is(title)) return TableLog::board;
        Supplier<Board> fusion = c.fusionPlan && ShardKeeper.menu(title) ? FusionBoard.of(chest) : null;
        if (title.endsWith("Hunting Box") && (c.boxValue || c.shardSale)) return ShardBoard.of(fusion);
        if (fusion != null) return fusion;
        if (c.composterPlan && title.equals(Composters.MENU)) return Composters::board;
        if (c.reforgeHelp && ReforgeGuard.is(title)) return ReforgeGuard.board(chest, title);
        return c.minionProfit ? MinionMemory.board(chest, title) : null;
    }

    /** Ele está na tela, no lugar dos painéis da esquerda. */
    public static boolean showing() { return screen != null && board != null && width > 0 && Minecraft.getInstance().gui.screen() == screen; }

    /** Para os testes: cada linha como "nome | detalhe | valor". */
    public static List<String> shown() { return board == null ? List.of() : board.lines().stream().map(l -> l.name() + " | " + l.sub() + " | " + l.value()).toList(); }

    /** Para os testes: o meio da linha {@code n} da página, em medidas da interface. */
    public static int[] at(int n) {
        int top = y + HEAD;
        for (int i = from(); i < from() + n; i++) top += tall(board.lines().get(i));
        return new int[] {Math.round((x + width / 2F) * size), Math.round((top + tall(board.lines().get(from() + n)) / 2F) * size)};
    }

    private static int tall(Line l) { return l.item() != null ? TALL : l.isHead() ? SECTION : SHORT; }

    private static int from() { return page < pages.size() ? pages.get(page) : 0; }

    private static int to() { return page + 1 < pages.size() ? pages.get(page + 1) : board.lines().size(); }

    private static int bottom() {
        int at = y + HEAD;
        for (int i = from(); i < to(); i++) at += tall(board.lines().get(i));
        return pages.size() > 1 ? end : at + FOOT; // com páginas, a altura é sempre a mesma
    }

    private static boolean inside(double mx, double my) { return showing() && mx >= x && mx < x + width && my >= y && my < bottom(); }

    private static Line line(double mx, double my) {
        if (!inside(mx, my)) return null;
        int top = y + HEAD;
        for (int i = from(); i < to(); i++) {
            Line l = board.lines().get(i);
            if (my >= top && my < top + tall(l)) return l;
            top += tall(l);
        }
        return null;
    }

    private static void click(Supplier<Board> source, double mx, double my) {
        Line l = line(mx, my);
        if (l != null && l.pick() != null) {
            l.pick().run();
            board = source.get();
            sound();
        } else if (l != null && l.command() != null) {
            sound();
            KeyCommands.send(l.command());
        } else if (my < y + HEAD) {
            if (mx >= x + width - 46 && my < y + 14 && pages.size() > 1) page = (page + 1) % pages.size();
            else if (board.flip() != null) {
                board.flip().run();
                board = source.get();
                page = 0;
            } else return;
            sound();
        }
    }

    private static void sound() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }

    private static String means(String command) {
        return switch (command.substring(0, command.indexOf(' '))) {
            case "pv" -> t("ver o perfil", "see the profile");
            case "bz" -> t("abrir no Bazar", "open in the Bazaar");
            case "gfs" -> t("pegar dos sacks", "take from your sacks");
            case "viewrecipe" -> t("abrir a receita", "open the recipe");
            default -> t("procurar na AH", "search the AH");
        };
    }

    private static void place(AbstractContainerScreen<?> chest) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) chest;
        size = (float) PaivaPack.config().size(Size.BOARDS);
        int edge = Math.round((at.paivapack$left() - InventoryExtras.widthLeft(chest)) / size);
        int up = Math.round(at.paivapack$top() / size);
        int high = Math.round(at.paivapack$height() / size);
        int screenH = Math.round(chest.height / size);
        if (size > 1 && edge - 2 * EDGE < LEAST) { // não cabe no tamanho pedido: o maior que cabe
            size = Math.max(1, (at.paivapack$left() - InventoryExtras.widthLeft(chest) - 1F) / (LEAST + 2 * EDGE));
            edge = Math.round((at.paivapack$left() - InventoryExtras.widthLeft(chest)) / size);
            up = Math.round(at.paivapack$top() / size);
            high = Math.round(at.paivapack$height() / size);
            screenH = Math.round(chest.height / size);
        }
        int room = edge - 2 * EDGE;
        width = room < LEAST || InventoryExtras.book(chest) ? 0 : Math.min(WIDE, room);
        x = edge - EDGE - width;
        int whole = HEAD + FOOT;
        for (Line l : board.lines()) whole += tall(l);
        boolean beside = at.paivapack$height() >= BIG_CHEST || whole <= high; // cabe ao lado do baú: começa e acaba com ele
        y = beside ? up : Math.max(EDGE, Math.min(up, screenH / 6));
        end = beside ? up + high : screenH - EDGE;
        pages.clear();
        int limit = end - y - HEAD - FOOT;
        int used = limit + 1;
        for (int i = 0; i < board.lines().size(); i++) {
            Line line = board.lines().get(i);
            int tall = tall(line);
            // Um título não fica sozinho no fim da página
            int with = line.isHead() && i + 1 < board.lines().size() ? tall + tall(board.lines().get(i + 1)) : tall;
            if (used + with > limit) {
                pages.add(i);
                used = 0;
            }
            used += tall;
        }
        page = Math.clamp(page, 0, Math.max(0, pages.size() - 1));
    }

    private static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> chest, float mx, float my) {
        if (chest != screen || board == null) return;
        place(chest);
        if (width == 0) return;
        float gui = Minecraft.getInstance().getWindow().getGuiScale() * size;
        float s = Math.max(Ink.scale() * size, gui * 0.42F);
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type small = Style.LABEL.at(s);
        Line over = line(mx, my);
        float left = (x + 7) * gui;
        float right = (x + width - 7) * gui;
        ink.start(Size.BOARDS);
        Kit.sheet(ink, x * gui, y * gui, width * gui, (bottom() - y) * gui, 7 * gui, 0.55);
        ink.text(Style.ROW.at(s), board.title(), left, (y + 12) * gui, 0xFFFFFFFF);
        boolean flips = board.flip() != null && mx >= x && mx < x + width && my >= y + 14 && my < y + HEAD;
        ink.text(small, small.fit(board.note(), right - left), left, (y + 22) * gui, Colors.argb(1, flips ? Colors.WHITE : Colors.DIM));
        if (pages.size() > 1) {
            String at = page + 1 + " / " + pages.size() + "  ›";
            ink.text(small, at, right - small.width(at), (y + 12) * gui, Colors.argb(1, Colors.DIM));
        }
        int top = y + HEAD;
        for (int i = from(); i < to(); i++) {
            Line l = board.lines().get(i);
            int tall = tall(l);
            if (l == over && (l.item() != null || l.pick() != null)) ink.round((x + 3) * gui, top * gui, (width - 6) * gui, tall * gui, 5 * gui, Colors.argb(0.1, Colors.WHITE));
            float worth = value.width(l.value());
            if (l.item() != null) {
                float text = left + 20 * gui;
                float base = (top + (l.sub().isEmpty() ? 14 : 9.5F)) * gui;
                ink.text(name, name.fit(l.name(), right - worth - 6 * gui - text), text, base, Colors.argb(1, l.tint()));
                ink.text(small, small.fit(l.sub(), right - text), text, (top + 18.5F) * gui, Colors.argb(1, Colors.DIM));
                ink.text(value, l.value(), right - worth, base, Colors.argb(1, l.color()));
            } else if (l.isHead()) {
                ink.text(small, l.name(), left, (top + 14) * gui, Colors.argb(1, Colors.DIM));
            } else {
                ink.text(name, name.fit(l.name(), right - worth - 6 * gui - left), left, (top + 10) * gui, Colors.argb(1, l.tint() == 0 ? 0xD0D0D0 : l.tint()));
                ink.text(value, l.value(), right - worth, (top + 10) * gui, Colors.argb(1, l.color()));
            }
            top += tall;
        }
        ink.show(g);
        g.pose().pushMatrix();
        g.pose().scale(size);
        top = y + HEAD;
        for (int i = from(); i < to(); i++) {
            Line l = board.lines().get(i);
            if (l.item() != null) g.item(l.item(), x + 7, top + 3);
            top += tall(l);
        }
        g.pose().popMatrix();
        if (over != null && !over.more().isEmpty()) {
            List<String> how = new ArrayList<>();
            if (over.command() != null) how.add(t("Clique: ", "Click: ") + means(over.command()));
            if (over.other() != null) how.add(t("Botão direito: ", "Right click: ") + means(over.other()));
            HoverNote.draw(g, over.name(), over.tint(), over.sub(), over.more(), how, mx * gui, my * gui, false);
        }
    }
}
