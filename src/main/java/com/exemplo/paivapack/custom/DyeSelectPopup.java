package com.exemplo.paivapack.custom;

import com.exemplo.paivapack.core.HeadList;
import com.exemplo.paivapack.core.ItemLook;
import com.exemplo.paivapack.core.OkLab;
import com.exemplo.paivapack.inventory.ItemDrawer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

// DyeSelectPopup: do Skyblocker 6.11.0 (LGPL-3.0), com os textos, os ajustes e a lista de itens do PaivaSky.
public class DyeSelectPopup extends AbstractPopupScreen {

    private ScrollableLayout scrollableLayout;
    private StringWidget titleWidget;
    private Button closeButton;

    private final BiConsumer<Button, Integer> updateStatic;
    private final AnimatedDyeConsumer updateAnimated;

    protected DyeSelectPopup(Screen backgroundScreen, BiConsumer<Button, Integer> updateStatic, AnimatedDyeConsumer updateAnimated) {
        super(Say.t("Corantes", "Pick Dye"), backgroundScreen);
        this.updateStatic = updateStatic;
        this.updateAnimated = updateAnimated;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        extractPopupBackground(graphics, scrollableLayout.getX(), scrollableLayout.getY(), scrollableLayout.getWidth(), scrollableLayout.getHeight());
    }

    @Override
    protected void repositionElements() {
        super.repositionElements();
        // large GUI scales make designing screens annoying :(
        scrollableLayout.setMaxHeight(Math.min(300, (int) (height * 0.68)));
        scrollableLayout.arrangeElements();
        scrollableLayout.setPosition((width - scrollableLayout.getWidth()) / 2, (height - scrollableLayout.getHeight()) / 2);

        closeButton.setPosition((width - closeButton.getWidth()) / 2, scrollableLayout.getY() + scrollableLayout.getHeight() + 20);
        titleWidget.setPosition((width - titleWidget.getWidth()) / 2, scrollableLayout.getY() - 30);
    }

    @Override
    protected void init() {
        LinearLayout layout = LinearLayout.vertical();
        layout.defaultCellSetting().alignHorizontallyCenter();

        LayoutSettings headerLayout = layout.defaultCellSetting().copy().paddingBottom(6);
        layout.addChild(new StringWidget(Say.t("-- Corantes %s --", "-- %s Dyes --", Say.t("parados", "Static")), font), headerLayout);
        HeadList.dyes().forEach((name, colors) -> {
            if (colors.size() > 1) return;
            int hex = colors.getFirst();
            layout.addChild(new StaticDyeButton(name, hex, button -> this.selectStaticDye(button, hex)));
        });
        layout.addChild(SpacerElement.height(15));
        layout.addChild(new StringWidget(Say.t("-- Corantes %s --", "-- %s Dyes --", Say.t("animados", "Animated")), font), headerLayout);
        HeadList.dyes().forEach((name, colors) -> {
            if (colors.size() < 2 || name.startsWith("FAIRY")) return;
            layout.addChild(new AnimatedDyeColor(
                    name, colors, button -> this.selectAnimatedDye(button, colors)
            ));
        });

        scrollableLayout = new ScrollableLayout(minecraft, layout, 0);
        scrollableLayout.visitWidgets(this::addRenderableWidget);

        titleWidget = new StringWidget(Say.t("Escolha um corante", "Choose a Dye"), font);
        closeButton = Button.builder(Say.t("Cancelar", "Cancel"), _ -> onClose()).width(75).build();
        addRenderableWidget(titleWidget);
        addRenderableWidget(closeButton);

        super.init();
        repositionElements();
    }

    private void selectStaticDye(Button button, int dyeColor) {
        this.onClose();
        this.updateStatic.accept(button, dyeColor);
    }

    private void selectAnimatedDye(Button button, List<Integer> colors) {
        boolean cycleBack = colors.size() % 2 == 0;
        int max = cycleBack ? colors.size() / 2 : colors.size();
        List<ItemLook.Frame> keyFrames = new ArrayList<>(colors.size());

        // Leave the previous method as an option in case the optimized isn't faithful enough
        // Not gonna mention it though, I don't think most people are gonna notice
        if (Minecraft.getInstance().hasShiftDown()) {
            int i = 0;
            for (int color : colors) {
                keyFrames.add(new ItemLook.Frame(color, (float) i / max));
                i += 1;
                if (cycleBack && i >= max) break;
            }
        } else {
            // Optimize the keyframes by looking at the direction of the gradient in the OkLab color space
            keyFrames.add(new ItemLook.Frame(colors.getFirst(), 0));
            Vec3 next = lab(
                            ARGB.redFloat(colors.get(1)),
                            ARGB.greenFloat(colors.get(1)),
                            ARGB.blueFloat(colors.get(1)));
            Vec3 current = lab(
                            ARGB.redFloat(colors.getFirst()),
                            ARGB.greenFloat(colors.getFirst()),
                            ARGB.blueFloat(colors.getFirst()));
            Vec3 direction = next.subtract(current).normalize();
            //double speed = current.distanceToSqr(next);
            for (int i = 1; i < max - 1; i++) {
                current = next;
                next = lab(
                        ARGB.redFloat(colors.get(i + 1)),
                        ARGB.greenFloat(colors.get(i + 1)),
                        ARGB.blueFloat(colors.get(i + 1)));
                Vec3 newDirection = next.subtract(current).normalize();
                // Didn't really work that well, commenting out for now
                //double newSpeed = current.distanceToSqr(next);
                //double speedRatio = speed == 0 ? Double.MAX_VALUE : (newSpeed / speed);
                if (newDirection.dot(direction) < 0.75 /*|| speedRatio < 0.5 || speedRatio > 2*/) {
                    keyFrames.add(new ItemLook.Frame(colors.get(i), (float) i / max));
                    direction = newDirection;
                    //speed = newSpeed;
                }
            }
            keyFrames.add(new ItemLook.Frame(colors.get(max - 1), 1));
        }

        this.onClose();
        this.updateAnimated.accept(button, keyFrames, cycleBack);
    }

    private static Vec3 lab(float r, float g, float b) {
        OkLab.Lab lab = OkLab.linearSRGB2OkLab(r, g, b);
        return new Vec3(lab.l(), lab.a(), lab.b());
    }

    private static class StaticDyeButton extends Button.Plain {
        private static final int TEXT_OFFSET = 10;

        String name;
        final ItemStack dyeStack;

        protected StaticDyeButton(String dyeId, int color, OnPress onPress) {
            super(0, 0, 150, 20, Component.empty(), onPress, _ -> Component.empty());
            name = ItemDrawer.name(dyeId);
            dyeStack = ItemDrawer.of(dyeId);
            Component component = Component.literal(name).withColor(color);
            this.setMessage(component);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            this.extractDefaultSprite(graphics);
            graphics.item(dyeStack, this.getX() + TEXT_OFFSET, this.getY() + 1);
            extractName(graphics, a);
        }

        protected void extractName(GuiGraphicsExtractor graphics, float a) {
            graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE).acceptScrollingWithDefaultCenter(
                    getMessage(), getX() + TEXT_MARGIN + TEXT_OFFSET + 16,
                    getRight() - TEXT_MARGIN, getY() + TEXT_MARGIN, getBottom() - TEXT_MARGIN
            );
        }
    }

    private static class AnimatedDyeColor extends StaticDyeButton {
        List<Component> animatedNames = new ArrayList<>();
        int index = 0;
        float lastChange = 0;

        protected AnimatedDyeColor(String dyeId, List<Integer> colors, OnPress onPress) {
            super(dyeId, colors.getFirst(), onPress);
            for (int color : colors) {
                animatedNames.add(Component.literal(name).withColor(color));
            }
        }

        @Override
        protected void extractName(GuiGraphicsExtractor graphics, float a) {
            lastChange += a;
            if (lastChange > 2) {
                lastChange = 0;
                index = Math.min(index + 1, animatedNames.size() - 1);
                setMessage(animatedNames.get(index));
                if (index == animatedNames.size() - 1) index = 0;
            }
            super.extractName(graphics, a);
        }
    }

    public interface AnimatedDyeConsumer {
        void accept(Button button, List<ItemLook.Frame> keyframes, boolean cycleBack);
    }
}
