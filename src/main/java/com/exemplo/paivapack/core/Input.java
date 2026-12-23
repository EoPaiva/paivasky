package com.exemplo.paivapack.core;

/** O texto de um campo: cursor, seleção e limite. Não sabe desenhar. */
public final class Input {
    private final int limit;
    private String text;
    private int cursor;
    /** A outra ponta da seleção; igual ao cursor se não há nada escolhido. */
    private int anchor;

    public Input(String text, int limit) {
        this.limit = limit;
        this.text = text;
        cursor = anchor = text.length();
    }

    public String text() { return text; }

    public int cursor() { return cursor; }

    public int from() { return Math.min(cursor, anchor); }

    public int to() { return Math.max(cursor, anchor); }

    public String selected() { return text.substring(from(), to()); }

    public void selectAll() {
        anchor = 0;
        cursor = text.length();
    }

    public void type(String added) {
        StringBuilder clean = new StringBuilder();
        for (char c : added.toCharArray()) if (c >= ' ' && c != '§' && c != 127) clean.append(c);
        int room = limit - (text.length() - selected().length());
        if (clean.length() > room) clean.setLength(Math.max(0, room));
        int at = from();
        text = text.substring(0, at) + clean + text.substring(to());
        cursor = anchor = at + clean.length();
    }

    /** Apaga o escolhido, ou uma letra para trás (-1) ou para a frente (1). */
    public void erase(int side) {
        if (from() == to()) move(side, true);
        type("");
    }

    public void move(int by, boolean select) { put(cursor + by, select); }

    public void home(boolean select) { put(0, select); }

    public void end(boolean select) { put(text.length(), select); }

    public void put(int at, boolean select) {
        cursor = Math.clamp(at, 0, text.length());
        if (!select) anchor = cursor;
    }
}
