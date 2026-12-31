package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.Texts;
import java.util.Objects;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Os baús, os menus do SkyBlock e o inventário com a cara do mod no lugar da textura. Só o desenho muda: os espaços ficam onde estavam. */
public final class ChestLook {
    /** Quanto do espaço de 18 o quadrado ocupa. */
    private static final float CELL = 17;
    private static final float CORNER = 3;
    private static final float ROUND = 7;
    /** Onde o jogador aparece no inventário. */
    private static final int[] BODY = {26, 8, 49, 70};

    private static final Ink shape = new Ink();
    private static final Ink letters = new Ink();
    private static int drawn;
    private static Screen seen;
    private static boolean plain;

    private ChestLook() { }

    /** Um título com desenhos no lugar de letras é o próprio menu do servidor, e fica como veio. */
    public static boolean on(Screen screen) {
        if (!PaivaPack.config().ownChests || !(screen instanceof ContainerScreen || screen instanceof InventoryScreen) || Untouched.is(screen)) return false;
        if (screen != seen) {
            seen = screen;
            plain = screen.getTitle().getString().codePoints().noneMatch(c -> c >= 0xE000 && c <= 0xF8FF || c >= 0xF0000);
            drawn = 0;
        }
        return plain;
    }

    /** O vidro preto sem nome, que só enche o menu. O colorido às vezes quer dizer algo, e fica. */
    public static boolean filler(Screen screen, Slot slot) {
        return PaivaPack.config().ownChestsGlass && on(screen) && filler(slot.getItem());
    }

    private static boolean filler(ItemStack item) { return item.is(Items.STAINED_GLASS_PANE.black()) && Texts.plain(item.getHoverName()).isBlank(); }

    /** @param first a textura do baú vem em duas partes, e a primeira já desenha tudo; @return falso se vale a do jogo */
    public static boolean paint(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, boolean first) {
        if (StorageBoard.on(screen)) {
            if (first) StorageBoard.paint(g);
            return true;
        }
        if (!on(screen)) return false;
        if (!first) return true;
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        // O livro de receitas do Minecraft não serve no SkyBlock, e o botão traz um quadrado claro. Com o livro aberto ele fica, para dar para fechar
        if (screen instanceof InventoryScreen && at.paivapack$left() == (screen.width - at.paivapack$width()) / 2) for (var b : Screens.getWidgets(screen)) {
            if (b instanceof ImageButton && b.getX() == at.paivapack$left() + 104 && b.getY() == screen.height / 2 - 22) b.visible = false;
        }
        Config c = PaivaPack.config();
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        int state = Objects.hash(at.paivapack$left(), at.paivapack$top(), at.paivapack$height(), gui, c.chestDark, c.chestLines, c.chestColor, Kit.back(), c.ownChestsGlass, Atlas.generation());
        for (Slot s : screen.getMenu().slots) state = 31 * state + (s.isActive() ? filler(screen, s) ? 1 : 2 : 0);
        if (state != drawn) { // o mesmo desenho serve até algo mudar
            drawn = state;
            build(screen, at, c, gui);
        }
        shape.show(g);
        return true;
    }

    private static void build(AbstractContainerScreen<?> screen, ContainerScreenAccessor at, Config c, float gui) {
        float left = at.paivapack$left() * gui, top = at.paivapack$top() * gui, wide = at.paivapack$width() * gui, tall = at.paivapack$height() * gui;
        int thin = Math.max(1, Math.round(gui / 3));
        shape.start();
        shape.round(left, top, wide, tall, ROUND * gui, Colors.argb(c.chestDark, c.chestColor < 0 ? Kit.back() : c.chestColor));
        shape.ring(left, top, wide, tall, ROUND * gui, thin, Colors.argb(0.2 * c.chestLines * 2, Colors.WHITE));
        if (screen instanceof InventoryScreen) shape.round(left + BODY[0] * gui, top + BODY[1] * gui, BODY[2] * gui, BODY[3] * gui, CORNER * gui, Colors.argb(0.06, Colors.WHITE));
        float gap = (18 - CELL) / 2;
        for (Slot s : screen.getMenu().slots) {
            if (!s.isActive() || filler(screen, s)) continue;
            float x = left + (s.x - 1 + gap) * gui, y = top + (s.y - 1 + gap) * gui;
            shape.round(x, y, CELL * gui, CELL * gui, CORNER * gui, Colors.argb(0.055, Colors.WHITE));
            if (c.chestLines > 0) shape.ring(x, y, CELL * gui, CELL * gui, CORNER * gui, thin, Colors.argb(0.26 * c.chestLines, Colors.WHITE));
        }
    }

    /** O nome do baú na letra do mod. @return falso se ela não tem algum dos sinais, e aí o jogo escreve, em claro */
    public static boolean label(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen, Component text, int x, int y, boolean first) {
        String said = Texts.plain(text);
        float gui = Minecraft.getInstance().getWindow().getGuiScale();
        Type type = Style.VALUE.at(gui * 0.58F);
        // Os dois nomes saem no mesmo desenho, para nenhum apagar o outro
        if (first) letters.start();
        if (!said.codePoints().allMatch(type::knows)) return false;
        ContainerScreenAccessor at = (ContainerScreenAccessor) screen;
        letters.text(type, type.fit(said, (at.paivapack$width() - x - 7) * gui), x * gui, (y + 7.5F) * gui, Colors.argb(first ? 0.95 : 0.6, Colors.WHITE));
        return true;
    }

    /** Escreve o que {@link #label} juntou. */
    public static void labels(GuiGraphicsExtractor g) {
        if (!letters.isEmpty()) letters.show(g); // o desenho sai depois: apagar aqui apagaria os nomes
    }

    /** A cor do que o mod escreve por cima da janela. */
    static int ink(Screen screen) { return StorageBoard.on(screen) || on(screen) ? Colors.argb(0.92, Colors.WHITE) : 0xFF2B2B2B; }
}
