package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Calculator;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Barra de pesquisa nos baús e no inventário: destaca os itens pelo nome e escurece o resto. */
public final class ItemSearch {
    private static final int WIDTH = 130;
    private static final int MIN_WIDTH = 90;
    static final int HEIGHT = 16;
    static final int GAP = 4;

    /** Continua valendo ao trocar de baú, para procurar o mesmo item em vários. */
    private static String query = "";
    /** O que está escrito na caixa. Uma conta fica nela, mas não procura nada. */
    private static String written = "";
    /** Comparar nomes a cada quadro pesaria à toa; o resultado vale por um tick. */
    private static final Map<ItemStack, Boolean> matches = new IdentityHashMap<>();

    private ItemSearch() { }

    static String query() { return query; }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            // Estas duas telas já têm um campo de texto próprio
            if (!PaivaPack.config().search || !(screen instanceof AbstractContainerScreen<?> container)
                    || screen instanceof CreativeModeInventoryScreen || screen instanceof AnvilScreen || Untouched.is(screen)) return;
            attach(mc, container);
        });
    }

    private static void attach(Minecraft mc, AbstractContainerScreen<?> screen) {
        SearchBox box = new SearchBox(WIDTH - 2 * SearchBox.PAD_X);
        box.setValue(written);
        box.setResponder(text -> {
            written = text;
            query = PaivaPack.config().searchSum && Calculator.started(text) ? "" : text;
            matches.clear();
        });
        place(screen, box);
        Screens.getWidgets(screen).add(box);

        ScreenEvents.afterTick(screen).register(s -> {
            matches.clear();
            place(screen, box); // o livro de receitas empurra o inventário
        });
        ScreenEvents.remove(screen).register(s -> matches.clear());
        Clicks.handle(screen, event -> {
            boolean over = box.visible && event.x() >= box.getX() - SearchBox.PAD_X && event.x() < box.getX() + box.getWidth() + SearchBox.PAD_X
                    && event.y() >= box.getY() - SearchBox.PAD_Y && event.y() < box.getY() - SearchBox.PAD_Y + HEIGHT;
            if (over) {
                if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) box.setValue("");
                else box.onClick(event, false);
                screen.setFocused(box);
            } else if (box.isFocused()) {
                screen.setFocused(null);
            }
            return over; // clicar na barra com um item na mão não pode jogar o item fora
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
            if (!box.isFocused() || event.key() == GLFW.GLFW_KEY_ESCAPE) return true;
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                String sum = box.sum();
                if (sum != null) {
                    mc.keyboardHandler.setClipboard(sum.replace(",", ""));
                    Alerts.quiet(t("Copiado: ", "Copied: ") + sum);
                } else screen.setFocused(null);
            }
            else box.keyPressed(event);
            return false; // senão E fecharia o baú e Q jogaria o item fora
        });
    }

    /** Embaixo da lista de itens. Sem ela, embaixo do baú; se não couber, no canto direito da tela. Sem espaço nem ali, some até o livro fechar. */
    private static void place(AbstractContainerScreen<?> screen, EditBox box) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        int bottom = at.paivapack$top() + at.paivapack$height() + InventoryExtras.heightBelow(screen);
        int right = at.paivapack$left() + at.paivapack$width() + InventoryExtras.widthRight(screen);
        int x;
        int y;
        int width = WIDTH;
        int[] list = ItemList.below(screen);
        if (list != null) {
            x = list[0];
            y = list[1];
            width = list[2];
        } else if (screen.height - bottom >= HEIGHT + GAP) {
            x = at.paivapack$left() + (at.paivapack$width() - WIDTH) / 2;
            y = bottom + Math.min(GAP, (screen.height - bottom - HEIGHT) / 2);
        } else {
            width = Math.min(screen.width - right - 2 * GAP, WIDTH);
            x = screen.width - GAP - width;
            y = screen.height - GAP - HEIGHT;
        }
        box.visible = width >= (list == null ? MIN_WIDTH : 0);
        if (!box.visible) {
            if (box.isFocused()) screen.setFocused(null);
            return;
        }
        box.setX(x + SearchBox.PAD_X);
        box.setY(y + SearchBox.PAD_Y);
        box.setWidth(width - 2 * SearchBox.PAD_X);
    }

    /** Chamado com a origem no canto do baú. */
    public static void highlight(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!PaivaPack.config().search || Search.isEmpty(query)
                || screen instanceof CreativeModeInventoryScreen || screen instanceof AnvilScreen || Untouched.is(screen)) return;
        MarkStyle right = PaivaPack.config().mark(Kind.FOUND_SLOT), rest = PaivaPack.config().mark(Kind.REST_SLOT);
        int fill = Colors.argb(right.fill, right.color(Colors.WHITE)), line = Colors.argb(right.line, right.color(Colors.WHITE)), dark = Colors.argb(rest.fill, rest.color(Colors.BLACK));
        int thick = Math.max(1, (int) Math.round(right.width));
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive()) continue;
            if (slot.hasItem() && found(slot.getItem())) {
                g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, fill);
                for (int i = 0; i < thick; i++) g.outline(slot.x - 1 + i, slot.y - 1 + i, 18 - 2 * i, 18 - 2 * i, line);
            } else {
                g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, dark);
            }
        }
    }

    public static boolean found(ItemStack item) {
        return matches.computeIfAbsent(item, i -> Search.matches(ItemNames.words(i), query));
    }
}
