package com.exemplo.paivapack.core;

import java.util.List;

/** Conta os bosses de slayer do jogador e mede o tempo de cada um. */
public final class SlayerLog {
    private final Rate rate = new Rate(600_000);
    private boolean fighting;
    private long spawned;
    private long spent;
    private long last;
    private long best = Long.MAX_VALUE;

    /** Lê o placar. Verdadeiro no momento em que o boss nasce. */
    public boolean board(List<String> lines, long now) {
        boolean boss = lines.stream().anyMatch(l -> l.contains("Slay the boss!"));
        boolean born = boss && !fighting;
        fighting = boss;
        if (born) spawned = now;
        return born;
    }

    public void message(String text, long now) {
        if (!text.strip().equals("NICE! SLAYER BOSS SLAIN!")) return;
        rate.add(1, now);
        if (spawned == 0) return; // já estava lutando quando o mod começou a olhar
        last = now - spawned;
        spent += last;
        best = Math.min(best, last);
    }

    public int count() { return (int) rate.total(); }

    public Rate rate() { return rate; }

    public long last() { return last; }

    public long best() { return best == Long.MAX_VALUE ? 0 : best; }

    public long average() { return count() == 0 ? 0 : spent / count(); }

    public boolean fighting() { return fighting; }

    public long fightTime(long now) { return now - spawned; }
}
