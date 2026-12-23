package com.exemplo.paivapack.core;

import java.util.List;

/** Decide qual atalho uma tecla apertada dispara. */
public final class Shortcuts {
    private Shortcuts() { }

    /**
     * O atalho com mais modificadores vence. Um atalho sem Shift vale mesmo com Shift apertado, porque no jogo
     * Shift e Ctrl também são agachar e correr.
     */
    public static Shortcut find(List<Shortcut> all, String key, boolean shift, boolean ctrl, boolean alt) {
        Shortcut best = null;
        for (Shortcut s : all) {
            if (s.key.isEmpty() || !s.key.equals(key) || command(s.command).isEmpty()) continue;
            if (s.shift && !shift || s.ctrl && !ctrl || s.alt && !alt) continue;
            if (best == null || s.modifiers() > best.modifiers()) best = s;
        }
        return best;
    }

    /** O comando sem a barra, do jeito que o jogo envia. */
    public static String command(String text) {
        if (text == null) return "";
        String clean = text.strip();
        while (clean.startsWith("/")) clean = clean.substring(1).strip();
        return clean;
    }

    public static boolean duplicated(List<Shortcut> all, Shortcut one) {
        return !one.key.isEmpty() && all.stream().anyMatch(s -> s != one && s.sameKeys(one));
    }
}
