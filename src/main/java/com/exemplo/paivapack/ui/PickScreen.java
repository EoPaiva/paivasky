package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.hud.PanelOwners;
import com.exemplo.paivapack.paint.Kit;
import net.minecraft.client.gui.screens.Screen;

/** "O que é isto?": o jogo fica à vista, e clicar em um painel abre a função dele no menu. */
final class PickScreen extends KitScreen {
    PickScreen(Screen parent) { super("PaivaSky", parent); }

    /** Os painéis precisam aparecer. */
    @Override
    public boolean closed() { return false; }

    @Override
    protected void paint() {
        float u = k.unit();
        PanelOwners.Seen over = PanelOwners.at(mx * u, my * u);
        String option = over == null ? null : PanelOwners.option(over.id());
        k.box(0, 0, w, h, 0x2607050C);
        String line = over == null ? t("Aponte para um painel do PaivaSky. Esc volta ao menu.", "Point at a PaivaSky panel. Esc goes back to the menu.")
                : option == null ? over.name() : over.name() + t(": clique para abrir a função", ": click to open its feature");
        if (over != null) {
            int[] b = over.bounds();
            k.border(b[0] / u - 2, b[1] / u - 2, b[2] / u + 4, b[3] / u + 4, Kit.ACCENT);
            if (option != null) hit("pick:" + over.id(), b[0] / u, b[1] / u, b[2] / u, b[3] / u, null, () -> minecraft.gui.setScreen(MenuScreen.on(option)));
        }
        float wide = k.width(line, 9, false) + 24;
        float y = h - 84;
        if (over != null && over.bounds()[1] / u + over.bounds()[3] / u > y - 6) y = 20;
        k.window((w - wide) / 2, y, wide, 24, Kit.GLASS, 1);
        k.text(line, (w - wide) / 2 + 12, y + 7.5F, Kit.TEXT, 9, false);
    }
}
