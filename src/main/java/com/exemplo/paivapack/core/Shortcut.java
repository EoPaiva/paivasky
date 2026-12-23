package com.exemplo.paivapack.core;

/** Uma tecla, com ou sem Shift/Ctrl/Alt, e o comando que ela manda. */
public final class Shortcut {
    /** Nome da tecla no Minecraft, como key.keyboard.g. Vazio enquanto não for escolhida. */
    public String key = "";
    public boolean shift;
    public boolean ctrl;
    public boolean alt;
    public String command = "";

    Shortcut() { }

    public Shortcut(String key, boolean shift, boolean ctrl, boolean alt, String command) {
        this.key = key;
        this.shift = shift;
        this.ctrl = ctrl;
        this.alt = alt;
        this.command = command;
    }

    int modifiers() { return (shift ? 1 : 0) + (ctrl ? 1 : 0) + (alt ? 1 : 0); }

    boolean sameKeys(Shortcut o) {
        return key.equals(o.key) && shift == o.shift && ctrl == o.ctrl && alt == o.alt;
    }
}
