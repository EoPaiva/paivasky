package com.exemplo.paivapack.custom;

import com.exemplo.paivapack.core.HeadList;
import com.exemplo.paivapack.inventory.ItemLooks;
import com.exemplo.paivapack.inventory.ItemNames;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

// HeadSelectionWidget: do Skyblocker 6.11.0 (LGPL-3.0), com os textos, os ajustes e a lista de itens do PaivaSky.
public class HeadSelectionWidget extends SearchableGridWidget {
    private static final Identifier INNER_SPACE_TEXTURE = Say.id("menu_inner_space");

    private final List<HeadButton> allButtons = new ArrayList<>();
    private final HeadButton noneButton;

    private @Nullable ItemStack currentItem;
    /**
     * Null if a custom (animated or not) head wasn't selected.
     */
    private HeadButton selectedButton;

    public HeadSelectionWidget(int x, int y, int width, int height) {
        super(x + 2, y + 2, width - 4, height - 4, Component.nullToEmpty("HeadSelection"), 20, true);

        this.noneButton = new HeadButton("", this::onClick);
        this.selectedButton = this.noneButton;
        this.allButtons.add(this.noneButton);

        for (HeadList.Head h : HeadList.still()) this.allButtons.add(new HeadButton(h.name(), h.texture(), this::onClick));
        for (String id : HeadList.live().keySet()) this.allButtons.add(new AnimatedHeadButton(id, this::onClick));

        setSearch("");
    }

    @Override
    public void setX(int x) {
        super.setX(x + 2);
    }

    @Override
    public void setY(int y) {
        super.setY(y + 2);
    }

    @Override
    public void setWidth(int width) {
        super.setWidth(width - 4);
    }

    @Override
    public void setHeight(int height) {
        super.setHeight(height - 4);
    }

    private void onClick(HeadButton button) {
        selectedButton = button;
        updateConfig();
        updateButtons();
    }

    private void updateConfig() {
        if (this.currentItem == null) return;
        String uuid = ItemNames.id(this.currentItem);

        ItemLooks.edit(uuid, l -> {
            l.live = this.selectedButton instanceof AnimatedHeadButton live ? live.id : null;
            l.head = l.live == null ? this.selectedButton.texture : null;
        });
    }

    private void updateButtons() {
        // Check all buttons, whether one is selected depends on if it matches the selectedButton
        // noneButton is included
        for (HeadButton b : this.allButtons) {
            b.selected = b.equals(this.selectedButton);
        }
    }

    @Override
    protected Collection<? extends AbstractWidget> filterWidgets(String search) {
        setScrollAmount(0);
        updateButtons();
        String s = search.toLowerCase(Locale.ENGLISH);
        return allButtons.stream().filter(b -> b == noneButton || b.name.toLowerCase(Locale.ENGLISH).contains(s)).toList();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, INNER_SPACE_TEXTURE, getX() - 2, getY() - 2, getWidth() + 4, getHeight() + 4);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
    }

    public void setCurrentItem(ItemStack item) {
        this.currentItem = item;
        String uuid = ItemNames.id(item);

        String animatedHeadId = ItemLooks.of(uuid).live;
        String customHeadTexture = ItemLooks.of(uuid).head;
        // The head button that should be selected (if any)
        HeadButton intendedSelected;

        // Search for the right button to select, defaulting to null if a suitable one cannot be found (e.g. texture changed, animated head removed)
        if (animatedHeadId != null) {
            intendedSelected = this.allButtons.stream()
                    .filter(AnimatedHeadButton.class::isInstance)
                    .map(AnimatedHeadButton.class::cast)
                    .filter(animatedHead -> animatedHead.id.equals(animatedHeadId))
                    .findFirst()
                    .map(HeadButton.class::cast)
                    .orElse(noneButton);
        } else if (customHeadTexture != null) {
            intendedSelected = this.allButtons.stream()
                    .filter(Predicate.not(AnimatedHeadButton.class::isInstance))
                    .filter(head -> head.texture != null && head.texture.equals(customHeadTexture))
                    .findFirst()
                    .orElse(noneButton);
        } else {
            intendedSelected = noneButton;
        }

        this.selectedButton = intendedSelected;

        updateButtons();
    }

    private static class HeadButton extends AbstractWidget {
        private final String name;
        /**
         * Only null if this is an animated head.
         */
        private final @Nullable String texture;
        /**
         * Only null if this is an animated head.
         */
        private @Nullable ItemStack head;
        private final Consumer<HeadButton> onPress;
        private boolean selected = false;

        private HeadButton(String name, Consumer<HeadButton> onPress) {
            this(name, null, onPress);
        }

        private HeadButton(String name, @Nullable String texture, Consumer<HeadButton> onPress) {
            super(0, 0, 20, 20, Component.empty());
            this.name = name;
            this.texture = texture;
            this.onPress = onPress;

            if (!name.isEmpty()) {
                setTooltip(Tooltip.create(Component.nullToEmpty(name)));
            }
        }

        /**
         * Retrieves the underlying {@link ItemStack} for displaying the head, required for animated heads.
         */
        protected ItemStack getHead() {
            if (this.head == null) this.head = this.texture == null ? new ItemStack(Items.BARRIER) : ItemLooks.skull(this.texture); // são milhares: cada uma nasce quando aparece
            return this.head;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            graphics.item(this.getHead(), getX() + 2, getY() + 2);
            if (this.selected) {
                graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x3000FF00);
            }
            if (this.isHovered()) {
                graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x20FFFFFF);
            }
            this.handleCursor(graphics);
        }

        @Override
        public void onClick(MouseButtonEvent click, boolean doubled) {
            this.onPress.accept(this);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput builder) {}
    }

    private static class AnimatedHeadButton extends HeadButton {
        private final String id;

        private AnimatedHeadButton(String id, Consumer<HeadButton> onPress) {
            super(HeadList.title(id), onPress);
            this.id = id;
        }

        /**
         * Creates the item stack dynamically for each entry as the underlying stack will need to change.
         */
        @Override
        protected ItemStack getHead() {
            return ItemLooks.skull(ItemLooks.live(this.id));
        }
    }
}
