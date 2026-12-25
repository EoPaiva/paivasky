package com.exemplo.paivapack.core;

import java.util.Set;

/**
 * Quando a primeira leva do Watcher pode morrer, em ticks do servidor. Conta da primeira fala dele, e não da porta; quando ele fala da
 * segunda leva dá para saber a hora certa: ele se move de três em três segundos. A regra é a do SkyHanni (LGPL-2.1).
 */
public final class WatcherClock {
    private static final String WHO = "[BOSS] The Watcher: ";
    private static final Set<String> OPEN = Set.of("Congratulations, you made it through the Entrance.", "Ah, you've finally arrived.", "Ah, we meet again...",
            "Ah, we meet again. As I foresaw...", "So you made it this far... interesting.", "You've managed to scratch and claw your way here, eh?",
            "I'm starting to get tired of seeing you around here...", "Oh.. hello?", "Things feel a little more roomy now, eh?");
    private static final String SECOND = "Let's see how you can handle this.";
    private static final String DONE = "You have proven yourself. You may pass.";
    /** Média até a primeira leva poder morrer: entrada e andares de 1 a 7, medida pelo NoammAddons (GPL-3.0). */
    private static final int[] USUAL = {480, 580, 500, 500, 500, 470, 470, 420};
    private static final int LEAST = 24;
    private static final int SECONDS = 20;
    /** A fala chega um pouco depois, e o aviso sai um pouco antes. */
    private static final int LATE = 2;
    private static final int EARLY = 5;

    private long opened = -1;
    private long kill = -1;
    private boolean second;
    private boolean done;

    public void clear() {
        opened = kill = -1;
        second = done = false;
    }

    /** @param line do chat, sem cores @param floor como "E", "F7" ou "M3" */
    public void hear(String line, String floor, long now) {
        if (!line.startsWith(WHO)) return;
        String said = line.substring(WHO.length()).strip();
        if (OPEN.contains(said) && opened < 0) {
            opened = now;
            kill = now + Math.max(usual(floor), LEAST * SECONDS - EARLY);
        } else if (said.equals(SECOND) && !second) {
            second = true;
            if (opened >= 0) kill = opened + turn(now - opened + LATE) * SECONDS - EARLY;
        } else if (said.equals(DONE)) {
            done = true;
        }
    }

    /** Em que segundo ele se move, pelo momento em que falou da segunda leva. */
    static long turn(long ticks) { return Math.max(LEAST, (ticks / SECONDS - 1) / 3 * 3 + 6); }

    static int usual(String floor) {
        int n = floor.length() < 2 ? 0 : floor.charAt(1) - '0';
        return n < 0 || n >= USUAL.length ? USUAL[0] : USUAL[n];
    }

    public boolean open() { return opened >= 0 && !done; }

    public boolean done() { return done; }

    /** Se o que for jogado agora ainda é da primeira leva. */
    public boolean first() { return !second; }

    /** Se a hora já é a certa, e não a média do andar. */
    public boolean sure() { return second && opened >= 0; }

    /** Quantos ticks faltam para matar; zero quando passou ou não se sabe. */
    public long left(long now) { return kill < 0 || done ? 0 : Math.max(0, kill - now); }
}
