package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.InventoryButton;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.Shortcuts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;

/** Botões em volta do inventário e a coluna com equipamentos e pet. */
public final class InventoryExtras {
    private static final int ROW = Config.BUTTONS / 2;
    private static final int TAB_STEP = 25;
    private static final int TAB_VISIBLE = 28;
    /** Quantos dos criados cabem em cada coluna da direita, e onde ela começa para ficar no meio do inventário. */
    private static final int OWN_ROWS = 6;
    private static final int OWN_TOP = 9;
    /** Lado do quadradinho de cada botão. */
    private static final int TILE = 23;
    private static final int RADIUS = 7;
    private static final int COLUMN_WIDTH = 26;
    private static final int COLUMN_HEIGHT = 4 * TAB_STEP + 5 + TILE;
    private static final int PET = 4;
    private static final Ink ink = new Ink();

    private InventoryExtras() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory) || !onSkyBlock()) return;
            boolean rift = inRift();
            ScreenEvents.afterBackground(screen).register((s, g, mx, my, delta) -> draw(inventory, g, mx, my, rift));
            Clicks.handle(screen, event -> event.button() == 0 && click(inventory, event.x(), event.y(), rift));
        });
    }

    /** Espaço que os botões ocupam embaixo desta tela. */
    static int heightBelow(Screen screen) {
        return screen instanceof InventoryScreen && PaivaPack.config().buttons && onSkyBlock() ? TAB_VISIBLE : 0;
    }

    /** O mesmo, do lado esquerdo. */
    static int widthLeft(Screen screen) { return screen instanceof InventoryScreen && PaivaPack.config().equipment && onSkyBlock() ? COLUMN_WIDTH : 0; }

    /** Do lado direito: a lista de itens começa depois dos botões que o jogador criou. */
    public static int widthRight(Screen screen) {
        if (!(screen instanceof InventoryScreen) || !PaivaPack.config().buttons || !onSkyBlock()) return 0;
        List<InventoryButton> all = PaivaPack.config().inventory;
        for (int i = all.size() - 1; i >= Config.BUTTONS; i--) if (!all.get(i).command.isBlank()) return 3 + ((i - Config.BUTTONS) / OWN_ROWS + 1) * TAB_STEP;
        return 0;
    }

    private static void draw(InventoryScreen screen, GuiGraphicsExtractor g, int mx, int my, boolean rift) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        int left = at.paivapack$left();
        int top = at.paivapack$top();
        boolean column = showsColumn(screen, at, rift);
        int hovered = PaivaPack.config().buttons ? buttonAt(screen, at, mx, my) : -1;
        int gear = column ? gearAt(left - COLUMN_WIDTH, top, mx, my) : -1;
        List<InventoryButton> buttons = PaivaPack.config().inventory;
        ink.start(); // todos os quadradinhos em um desenho só; os itens vêm por cima
        if (PaivaPack.config().buttons) {
            for (int i = 0; i < buttons.size(); i++) if (shows(screen, at, i)) tile(buttonX(at, i), buttonY(at, i), i == hovered);
        }
        if (column) for (int i = 0; i <= PET; i++) tile(left - COLUMN_WIDTH, top + gearY(i), i == gear);
        ink.show(g);
        if (PaivaPack.config().buttons) {
            for (int i = 0; i < buttons.size(); i++) if (shows(screen, at, i)) g.item(Icons.get(buttons.get(i).icon), buttonX(at, i) + (TILE - 16) / 2, buttonY(at, i) + (TILE - 16) / 2);
            if (hovered >= 0) g.setTooltipForNextFrame(Component.literal("/" + Shortcuts.command(buttons.get(hovered).command)), mx, my);
        }
        if (column) drawGear(g, left - COLUMN_WIDTH, top, gear, mx, my);
    }

    private static void tile(int x, int y, boolean over) {
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        ink.round(x * gui, y * gui, TILE * gui, TILE * gui, RADIUS * gui, Colors.argb(over ? 0.8 : 0.58, Kit.back()));
        ink.ring(x * gui, y * gui, TILE * gui, TILE * gui, RADIUS * gui, Math.max(1, Math.round(Ink.scale())), Colors.argb(over ? 0.95 : 0.16, Kit.themed() ? Colors.MOON : Colors.WHITE));
    }

    private static int buttonY(ContainerScreenAccessor at, int i) {
        if (i >= Config.BUTTONS) return at.paivapack$top() + OWN_TOP + (i - Config.BUTTONS) % OWN_ROWS * TAB_STEP;
        return i < ROW ? at.paivapack$top() - TILE - 3 : at.paivapack$top() + at.paivapack$height() + 3;
    }

    private static int buttonX(ContainerScreenAccessor at, int i) {
        if (i >= Config.BUTTONS) return at.paivapack$left() + at.paivapack$width() + 3 + (i - Config.BUTTONS) / OWN_ROWS * TAB_STEP;
        return at.paivapack$left() + i % ROW * TAB_STEP + 1;
    }

    /** Com o livro de receitas aberto em tela pequena, a segunda coluna pode não caber. */
    private static boolean shows(Screen screen, ContainerScreenAccessor at, int i) {
        return !PaivaPack.config().inventory.get(i).command.isBlank() && buttonX(at, i) + TILE <= screen.width;
    }

    private static void drawGear(GuiGraphicsExtractor g, int x, int y, int hovered, int mx, int my) {
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i <= PET; i++) {
            ItemStack item = gear(i);
            int itemX = x + (TILE - 16) / 2;
            int itemY = y + gearY(i) + (TILE - 16) / 2;
            if (!item.isEmpty()) {
                g.item(item, itemX, itemY);
                String level = i == PET ? Menus.petLevel(Texts.plain(item.getHoverName())) : null;
                if (level != null) g.itemDecorations(font, item, itemX, itemY, level);
            }
            if (i != hovered) continue;
            if (item.isEmpty()) {
                g.setTooltipForNextFrame(Component.literal(gearName(i) + t(": abra ", ": open ") + command(i) + t(" para mostrar aqui", " to show it here")), mx, my);
            } else {
                g.setTooltipForNextFrame(font, item, mx, my);
            }
        }
    }

    private static String gearName(int i) {
        return switch (i) {
            case 0 -> t("Colar", "Necklace");
            case 1 -> t("Capa", "Cloak");
            case 2 -> t("Cinto", "Belt");
            case 3 -> t("Luva", "Gloves");
            default -> "Pet";
        };
    }

    /** Verdadeiro se o clique foi em algo do mod. Com um item na mão não manda nada, mas também não o joga fora. */
    private static boolean click(InventoryScreen screen, double x, double y, boolean rift) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        String command = null;
        int button = PaivaPack.config().buttons ? buttonAt(screen, at, x, y) : -1;
        if (button >= 0) {
            command = PaivaPack.config().inventory.get(button).command;
        } else if (showsColumn(screen, at, rift)) {
            int columnX = at.paivapack$left() - COLUMN_WIDTH;
            int gear = gearAt(columnX, at.paivapack$top(), x, y);
            if (gear >= 0) command = command(gear);
            else if (!inside(x, y, columnX, at.paivapack$top(), COLUMN_WIDTH, COLUMN_HEIGHT)) return false;
        } else {
            return false;
        }
        if (command != null && screen.getMenu().getCarried().isEmpty()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            KeyCommands.send(command);
        }
        return true;
    }

    private static int buttonAt(Screen screen, ContainerScreenAccessor at, double x, double y) {
        for (int i = 0; i < PaivaPack.config().inventory.size(); i++) {
            if (!shows(screen, at, i)) continue;
            if (i >= Config.BUTTONS) {
                if (inside(x, y, buttonX(at, i), buttonY(at, i), TILE, TILE)) return i;
                continue;
            }
            int tabY = i < ROW ? at.paivapack$top() - TAB_VISIBLE : at.paivapack$top() + at.paivapack$height();
            if (inside(x, y, at.paivapack$left() + i % ROW * TAB_STEP, tabY, TAB_STEP, TAB_VISIBLE)) return i;
        }
        return -1;
    }

    /** O livro de receitas aberto empurra o inventário e ocupa o lugar da coluna. */
    /** Com o livro de receitas aberto, a esquerda do inventário é dele. */
    static boolean book(Screen screen) { return screen instanceof InventoryScreen && ((ContainerScreenAccessor) screen).paivapack$left() != (screen.width - ((ContainerScreenAccessor) screen).paivapack$width()) / 2; }

    private static boolean showsColumn(InventoryScreen screen, ContainerScreenAccessor at, boolean rift) {
        return PaivaPack.config().equipment && !rift && at.paivapack$left() == (screen.width - at.paivapack$width()) / 2;
    }

    private static int gearY(int index) { return index * TAB_STEP + (index == PET ? 5 : 0); }

    private static int gearAt(int columnX, int columnY, double x, double y) {
        for (int i = 0; i <= PET; i++) if (inside(x, y, columnX, columnY + gearY(i), TILE, TILE)) return i;
        return -1;
    }

    private static ItemStack gear(int index) { return index == PET ? Gear.pet() : Gear.equipment(index); }

    private static String command(int gear) { return gear == PET ? "/pets" : "/equipment"; }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private static boolean onSkyBlock() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !KeyCommands.onHypixel()) return false;
        Objective side = mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return side != null && Texts.plain(side.getDisplayName()).contains("SKYBLOCK");
    }

    /** No Rift o equipamento é outro. A linha do lugar no placar usa este símbolo só lá. */
    static boolean inRift() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        for (PlayerTeam team : mc.level.getScoreboard().getPlayerTeams()) {
            if (Texts.plain(team.getPlayerPrefix()).contains("ф")) return true;
        }
        return false;
    }
}
