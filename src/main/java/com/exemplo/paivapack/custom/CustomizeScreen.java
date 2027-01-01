package com.exemplo.paivapack.custom;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ItemLook;
import com.exemplo.paivapack.inventory.ItemLooks;
import com.exemplo.paivapack.inventory.ItemNames;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

// CustomizeScreen: do Skyblocker 6.11.0 (LGPL-3.0), com os textos, os ajustes e a lista de itens do PaivaSky.
public class CustomizeScreen extends Screen {
    static final Logger LOGGER = LogUtils.getLogger();
    static final Minecraft CLIENT = Minecraft.getInstance();

    private final @Nullable Screen previousScreen;
    private final Map<String, Before> previousConfigs = new Object2ObjectOpenHashMap<>();

    private final TabManager tabManager = new TabManager(this::addRenderableWidget, this::removeWidget);
    private final boolean item;
    private TabNavigationBar tabNavigation;

    private final LinearLayout footerLayout = LinearLayout.horizontal().spacing(5);
    private ArmorTab armorTab;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((_, screen, _, _) -> {
            if (!PaivaPack.config().customizeButton || !PaivaPack.config().renameItems || !SkyBlock.active() || !(screen instanceof InventoryScreen inventoryScreen)) return;
            Screens.getWidgets(inventoryScreen).add(new CustomizeButton((ContainerScreenAccessor) inventoryScreen));
        });
    }

    public CustomizeScreen(@Nullable Screen previousScreen, boolean item) {
        super((Math.random() < 0.01 ? Say.t("Dê um trato no seu equipamento", "Pimp Your Gear") : Say.t("Personalize seu equipamento", "Customize Your Gear")).withStyle(ChatFormatting.GRAY).withStyle(style -> style.withShadowColor(0)));
        this.previousScreen = previousScreen;
        this.item = item;
    }

    public void backupConfigs(ItemStack stack) {
        String uuid = ItemNames.id(stack);
        if (uuid.isEmpty() || previousConfigs.containsKey(uuid)) return;
        previousConfigs.put(uuid, new Before(ItemLooks.of(uuid).copy(), PaivaPack.config().itemNames.get(uuid)));
    }

    @Override
    public void tick() {
        armorTab.tick();
    }

    @Override
    protected void init() {
        super.init();

        armorTab = new ArmorTab(this);
        tabNavigation = MenuTabBar.builder(tabManager, width)
                .addTabs(armorTab, new ItemTab(this))
                .build();
        int i = tabNavigation.getRectangle().bottom();
        tabNavigation.arrangeElements(width);
        tabManager.setTabArea(new ScreenRectangle(0, i, width, height - i - 30));
        tabNavigation.selectTab(item ? 1 : 0, false);
        addRenderableWidget(tabNavigation);

        addRenderableWidget(footerLayout.addChild(Button.builder(Say.t("Cancelar", "Cancel"), _ -> cancel()).build()));
        addRenderableWidget(footerLayout.addChild(Button.builder(Say.t("Concluído", "Done"), _ -> onClose()).build()));
        footerLayout.arrangeElements();
        repositionElements();
    }

    @Override
    public void added() {
        super.added();
        if (armorTab != null) {
            armorTab.recreate();
        }
    }

    private void cancel() {
        previousConfigs.forEach((uuid, before) -> {
            ItemLooks.put(uuid, before.look);
            ItemNames.put(uuid, before.name);
        });
        onClose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        boolean b = super.mouseClicked(click, doubled);
        if (!b) setFocused(null);
        return b;
    }

    @Override
    protected void repositionElements() {
        int i = tabNavigation.getRectangle().bottom();
        tabNavigation.arrangeElements(width);
        footerLayout.setPosition((width - footerLayout.getWidth()) / 2, height - footerLayout.getHeight() - 5);
        tabManager.setTabArea(new ScreenRectangle(0, i, width, footerLayout.getY() - i - 2));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        armorTab.close();
        PaivaPack.config().save(); // aqui, e não no botão: o servidor também pode fechar a tela
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(previousScreen);
    }

    private record Before(ItemLook look, @Nullable String name) {}

    private static class CustomizeButton extends AbstractWidget {
        // thanks to @yuflow
        private static final Identifier TEXTURE = Say.id("armor_customization_screen/button");

        private final ContainerScreenAccessor inventory;

        private CustomizeButton(ContainerScreenAccessor inventory) {
            super(0, 0, 10, 10, Component.empty());
            this.inventory = inventory;
        }

        /** Segue o inventário, que anda para o lado quando o livro de receitas abre. */
        @Override
        public int getX() {
            return inventory.paivapack$left() + 63;
        }

        @Override
        public int getY() {
            return inventory.paivapack$top() + 10;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), getWidth(), getHeight(), isHovered() ? 0xFFFAFA96 : 0x80FFFFFF);
            this.handleCursor(graphics);
        }

        @Override
        public void onClick(MouseButtonEvent click, boolean doubled) {
            CLIENT.gui.setScreen(new CustomizeScreen(CLIENT.gui.screen(), false));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {}
    }
}
