package com.exemplo.paivapack.core;

/** Botão em volta do inventário. Sem comando, não aparece. */
public final class InventoryButton {
    public String icon = "";
    public String command = "";

    InventoryButton() { }

    public InventoryButton(String icon, String command) {
        this.icon = icon;
        this.command = command;
    }
}
