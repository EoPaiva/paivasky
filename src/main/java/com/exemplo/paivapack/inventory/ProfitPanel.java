package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BitsShop;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** À esquerda da Forge, da loja de Bits, dos minions e do Party Finder: o que rende mais ou quem está no grupo. A conta é refeita uma vez por segundo; o desenho só mostra. */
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
    private static final Ink ink = new Ink();

    private static ContainerScreen screen;
    private static Board board;
    /** Onde cada página começa. */
    private static final List<Integer> pages = new ArrayList<>();
    private static int page;
    private static int x;
    private static int y;
    private static int width;

    private ProfitPanel() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, opened, w, h) -> {
            if (!(opened instanceof ContainerScreen chest) || !KeyCommands.onHypixel()) return;
            Supplier<Board> source = source(chest, Texts.plain(chest.getTitle()));
            if (source == null) return;
            screen = chest;
            board = null;
            page = 0;
            int[] ticks = {0};
            int every = Texts.plain(chest.getTitle()).equals(PartyFinder.TITLE) ? PartyFinder.EVERY : EVERY;
            ScreenEvents.afterTick(opened).register(s -> { if (ticks[0]++ % every == 1) board = SkyBlock.active() ? source.get() : null; });
            ScreenEvents.afterForeground(opened).register((s, g, mx, my, delta) -> draw(g, chest, mx, my));
            ScreenEvents.remove(opened).register(s -> {
                if (screen != s) return; // outro menu já tomou o lugar
                screen = null;
                board = null;
            });
            Clicks.handle(opened, event -> {
                if (!inside(event.x(), event.y())) return false;
                if (event.button() == 0 && chest.getMenu().getCarried().isEmpty()) click(source, event.x(), event.y());
                return true;
            });
            ScreenMouseEvents.allowMouseScroll(opened).register((s, mx, my, across, turn) -> {
                if (!inside(mx, my)) return true;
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
        return new int[] {x + width / 2, top + tall(board.lines().get(from() + n)) / 2};
    }

    private static int tall(Line l) { return l.item() != null ? TALL : l.isHead() ? SECTION : SHORT; }

    private static int from() { return page < pages.size() ? pages.get(page) : 0; }

    private static int to() { return page + 1 < pages.size() ? pages.get(page + 1) : board.lines().size(); }

    private static int bottom() {
        int at = y + HEAD;
        for (int i = from(); i < to(); i++) at += tall(board.lines().get(i));
        return at;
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
        if (l != null && l.command() != null) {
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

    private static void place(ContainerScreen chest) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) chest;
        int room = at.paivapack$left() - 2 * EDGE;
        width = room < LEAST ? 0 : Math.min(WIDE, room);
        x = at.paivapack$left() - EDGE - width;
        y = Math.max(EDGE, Math.min(at.paivapack$top(), chest.height / 6));
        pages.clear();
        int limit = chest.height - EDGE - y - HEAD;
        int used = limit + 1;
        for (int i = 0; i < board.lines().size(); i++) {
            int tall = tall(board.lines().get(i));
            if (used + tall > limit) {
                pages.add(i);
                used = 0;
            }
            used += tall;
        }
        page = Math.clamp(page, 0, Math.max(0, pages.size() - 1));
    }

    private static void draw(GuiGraphicsExtractor g, ContainerScreen chest, int mx, int my) {
        if (chest != screen || board == null) return;
        place(chest);
        if (width == 0) return;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float s = Math.max(Ink.scale(), gui * 0.42F);
        Type name = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        Type small = Style.LABEL.at(s);
        Line over = line(mx, my);
        float left = (x + 7) * gui;
        float right = (x + width - 7) * gui;
        ink.start();
        ink.round(x * gui, y * gui, width * gui, (bottom() - y + 4) * gui, 7 * gui, Colors.argb(0.55, Colors.BLACK));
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
            if (l == over && l.item() != null) ink.round((x + 3) * gui, top * gui, (width - 6) * gui, tall * gui, 5 * gui, Colors.argb(0.1, Colors.WHITE));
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
                ink.text(name, name.fit(l.name(), right - worth - 6 * gui - left), left, (top + 10) * gui, Colors.argb(1, 0xD0D0D0));
                ink.text(value, l.value(), right - worth, (top + 10) * gui, Colors.argb(1, l.color()));
            }
            top += tall;
        }
        ink.show(g);
        top = y + HEAD;
        for (int i = from(); i < to(); i++) {
            Line l = board.lines().get(i);
            if (l.item() != null) g.item(l.item(), x + 7, top + 3);
            top += tall(l);
        }
        if (over != null && !over.more().isEmpty()) {
            String how = over.command() == null ? "" : over.command().startsWith("pv ") ? t("Clique: ver o perfil", "Click: see the profile") : over.command().startsWith("bz ") ? t("Clique: abrir no Bazar", "Click: open in the Bazaar") : t("Clique: procurar na AH", "Click: search the AH");
            HoverNote.draw(g, over.name(), over.tint(), over.sub(), over.more(), how.isEmpty() ? List.of() : List.of(how), mx * gui, my * gui, false);
        }
    }
}
