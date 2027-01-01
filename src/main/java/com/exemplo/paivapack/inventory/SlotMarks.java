package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.core.Terminal.Cell;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Marcas em cima dos espaços de um menu. Cada fonte diz o que marcar, vinte vezes por segundo; nada aqui clica. */
public final class SlotMarks {
    /**
     * @param text  no meio do item, ou vazio
     * @param below embaixo do item, ou vazio
     * @param strength força da cor, de 0 (só o texto) a 1
     * @param item  desenhado no lugar do que está ali, ou nulo
     * @param badge o desenho no canto de cima, ou nulo
     */
    public record Mark(int slot, String text, String below, int color, double strength, ItemStack item, Kind badge) {
        public Mark(int slot, String text, String below, int color, double strength, ItemStack item) { this(slot, text, below, color, strength, item, null); }

        static Mark of(int slot, int color, double strength) { return new Mark(slot, "", "", color, strength, null); }

        static Mark text(int slot, String text, int color, double strength) { return new Mark(slot, text, "", color, strength, null); }
    }

    /** O que marcar enquanto um menu está aberto. */
    public interface Source {
        List<Mark> look(List<Slot> slots);

        default void clicked(int slot) { }
    }

    private static final List<Function<String, Source>> makers = new ArrayList<>();
    private static final Ink ink = new Ink();
    private static AbstractContainerScreen<?> screen;
    private static List<Source> sources = List.of();
    private static List<Mark> marks = List.of();

    private SlotMarks() { }

    /** @param maker recebe o título do menu e devolve quem marca, ou nulo */
    public static void add(Function<String, Source> maker) { makers.add(maker); }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, opened, width, height) -> {
            if (!(opened instanceof ContainerScreen chest)) return;
            if (screen != chest) { // mudar o tamanho da janela não pode apagar a memória
                String title = Texts.plain(chest.getTitle()).strip();
                screen = chest;
                marks = List.of();
                sources = makers.stream().map(m -> m.apply(title)).filter(s -> s != null).toList();
            }
            if (sources.isEmpty()) return;
            look();
            ScreenEvents.afterTick(opened).register(s -> look());
            ScreenEvents.remove(opened).register(s -> {
                if (Minecraft.getInstance().gui.screen() != s) close();
            });
        });
    }

    private static void close() {
        screen = null;
        sources = List.of();
        marks = List.of();
    }

    private static void look() {
        if (screen == null) return;
        List<Slot> slots = screen.getMenu().slots;
        if (sources.size() == 1) {
            marks = sources.getFirst().look(slots);
            return;
        }
        List<Mark> all = new ArrayList<>();
        for (Source s : sources) all.addAll(s.look(slots));
        marks = all;
    }

    public static void clicked(AbstractContainerScreen<?> on, Slot slot) {
        if (on == screen && slot != null) for (Source s : sources) s.clicked(slot.index);
    }

    /** O que está marcado agora. */
    public static List<Mark> marks() { return marks; }

    /** Chamado com a origem no canto do baú, depois dos itens. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> on) {
        if (on != screen || marks.isEmpty()) return;
        List<Slot> slots = on.getMenu().slots;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float u = Ink.scale(Size.SLOTS);
        Type type = Style.VALUE.at(u);
        Type small = Style.LABEL.at(u);
        ink.start(Size.SLOTS);
        for (Mark m : marks) {
            if (m.slot >= slots.size()) continue;
            Slot slot = slots.get(m.slot);
            int x = slot.x * gui;
            int y = slot.y * gui;
            int size = 16 * gui;
            if (m.item != null) {
                g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xFF1B1B1F);
                g.item(m.item, slot.x, slot.y);
                g.itemDecorations(Minecraft.getInstance().font, m.item, slot.x, slot.y);
            }
            if (m.strength > 0) {
                MarkStyle look = PaivaPack.config().mark(Kind.HELP_SLOT);
                ink.round(x, y, size, size, 3 * gui, Colors.argb((m.item == null ? 1 : 0.49) * look.fill * m.strength, look.color(m.color)));
                ink.ring(x, y, size, size, 3 * gui, Math.max(1, Math.round(gui / 2 * (float) look.width)), Colors.argb(look.line * m.strength, look.color(m.color)));
            }
            if (m.badge != null) {
                MarkStyle look = PaivaPack.config().mark(m.badge);
                int block = Math.max(1, (int) Math.round(gui * look.letters));
                Kit.badge(ink, m.badge == Kind.OFFER_BADGE ? Kit.Glyph.STAR : Kit.Glyph.BOLT, x + size + gui, y - gui, block, Colors.argb(look.line, look.color(m.badge.sample)));
            }
            if (!m.text.isEmpty()) {
                Type fit = type.width(m.text) <= size ? type : small;
                ink.shaded(fit, m.text, x + (size - fit.width(m.text)) / 2, y + size - 3 * gui, Colors.argb(1, m.strength > 0 ? Colors.WHITE : m.color));
            }
            if (!m.below.isEmpty()) {
                Type fit = type.width(m.below) <= size * 1.15F ? type : small;
                ink.shaded(fit, m.below, x + (size - fit.width(m.below)) / 2, y + size + 7 * gui, Colors.argb(1, m.color));
            }
        }
        ink.show(g);
    }

    /** Só a parte de cima, sem o inventário do jogador, no formato que as regras entendem. */
    static List<Cell> cells(List<Slot> slots, boolean lore) {
        List<Cell> cells = new ArrayList<>();
        for (Slot slot : slots) {
            if (slot.container instanceof Inventory) continue;
            ItemStack item = slot.getItem();
            String name = Texts.plain(item.getHoverName());
            cells.add(new Cell(slot.index, BuiltInRegistries.ITEM.getKey(item.getItem()).getPath(),
                    lore ? name + "\n" + String.join("\n", SkyBlockItem.lore(item)) : name, item.getCount(), item.hasFoil()));
        }
        return cells;
    }
}
