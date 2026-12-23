package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** As cobras de lápis da Living Cave: a cabeça cresce, o rabo é o que se quebra. */
public final class LapisSnake {
    public record Block(int x, int y, int z) {
        double away(Block b) { return Math.sqrt((x - b.x) * (x - b.x) + (y - b.y) * (y - b.y) + (z - b.z) * (z - b.z)); }
    }

    public static final class Snake {
        private final List<Block> blocks = new ArrayList<>();
        private long grew;
        private boolean cut;

        public Block head() { return blocks.getFirst(); }

        public Block tail() { return blocks.getLast(); }

        public int size() { return blocks.size(); }

        /** Parada: é a hora de quebrar. */
        public boolean calm(long now) { return cut && now - grew > 200; }
    }

    /** Um pouco mais que a diagonal de um cubo. */
    private static final double TOUCH = 1.74;
    private final List<Snake> snakes = new ArrayList<>();

    public List<Snake> all() { return snakes; }

    public void appeared(Block at, long now) {
        Snake near = null;
        for (Snake s : snakes) {
            if (s.blocks.contains(at)) return;
            if (s.head().away(at) < TOUCH && (near == null || s.head().away(at) < near.head().away(at))) near = s;
        }
        if (near == null) snakes.add(near = new Snake());
        near.blocks.addFirst(at);
        near.grew = now;
    }

    public void vanished(Block at) {
        for (Iterator<Snake> i = snakes.iterator(); i.hasNext();) {
            Snake s = i.next();
            if (!s.blocks.remove(at)) continue;
            s.cut = true;
            if (s.blocks.isEmpty()) i.remove();
        }
    }

    public void clear() { snakes.clear(); }
}
