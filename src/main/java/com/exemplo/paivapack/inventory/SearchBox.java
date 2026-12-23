package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** O campo de texto do jogo, com o desenho do pacote. */
final class SearchBox extends EditBox {
    /** Quanto a pílula passa do texto, em pontos da interface. */
    static final int PAD_X = 8;
    static final int PAD_Y = 4;

    private final Ink ink = new Ink();

    SearchBox(int width) {
        super(Minecraft.getInstance().font, 0, 0, width, 8, Component.literal(t("Pesquisar item", "Search item")));
        setBordered(false);
        setMaxLength(60);
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float s = Ink.scale();
        float x = getX() * gui;
        float y = getY() * gui;
        float w = getWidth() * gui;
        float h = getHeight() * gui;
        Type type = Style.BODY.at(s);
        float base = y + h / 2 + type.width("0") * 0.6F;
        float outX = x - PAD_X * gui;
        float outY = y - PAD_Y * gui;
        float outW = w + 2 * PAD_X * gui;
        float outH = h + 2 * PAD_Y * gui;
        boolean on = isFocused() || !getValue().isEmpty();
        ink.start();
        ink.round(outX, outY, outW, outH, outH / 2, Colors.argb(0.78, Colors.BLACK));
        ink.ring(outX, outY, outW, outH, outH / 2, Math.max(1, Math.round(s)), Colors.argb(on ? 1 : isMouseOver(mouseX, mouseY) ? 0.6 : 0.3, Colors.WHITE));
        String text = getValue();
        if (text.isEmpty() && !isFocused()) {
            ink.text(type, getMessage().getString(), x, base, Colors.argb(1, 0xB4B4B4));
        } else {
            int skip = 0;
            while (type.width(text.substring(skip, Math.max(skip, getCursorPosition()))) > w - 4) skip++;
            if (!getHighlighted().isEmpty()) ink.rect(x, base - 15 * s, Math.min(w, type.width(text.substring(skip))), 20 * s, Colors.argb(0.28, Colors.WHITE));
            String shown = text.substring(skip);
            while (type.width(shown) > w) shown = shown.substring(0, shown.length() - 1);
            ink.text(type, shown, x, base, 0xFFFFFFFF);
            if (isFocused() && System.currentTimeMillis() % 1000 < 550) {
                ink.rect(x + type.width(text.substring(skip, getCursorPosition())) + 1, base - 14 * s, Math.max(1, Math.round(s)), 18 * s, 0xFFFFFFFF);
            }
        }
        ink.show(g);
    }
}
