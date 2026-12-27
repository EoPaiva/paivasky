package com.exemplo.paivapack.core;

/** Botão em volta do inventário. Sem comando, não aparece. Os 14 primeiros têm lugar fixo; os outros são os que o jogador criou. */
public final class InventoryButton {
    public String icon = "";
    public String command = "";

    InventoryButton() { }

    public InventoryButton(String icon, String command) {
        this.icon = icon;
        this.command = command;
    }
}
