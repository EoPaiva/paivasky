package com.exemplo.paivapack.core;

import java.util.List;

/** A aparência que a pessoa deu a um item: só o que ela mudou, o resto fica nulo. Os campos seguem os do Skyblocker (LGPL-3.0). */
public final class ItemLook {
    private static final int LONGEST = 200;
    /** O corante animado mais longo do jogo tem menos da metade disso. */
    private static final int MOST = 512;
    private static final float SHORTEST = 0.1F;
    private static final float SLOWEST = 10;
    private static final String ID = "([a-z0-9_.-]+:)?[a-z0-9_./-]+";

    /** Uma cor em um ponto do caminho, de 0 a 1. */
    public record Frame(int color, float time) { }

    /** @param delay em segundos @param duration em segundos */
    public record Dye(List<Frame> keyframes, boolean cycleBack, float delay, float duration) {
        public Dye frames(List<Frame> fresh) { return new Dye(fresh, cycleBack, delay, duration); }

        public Dye cycle(boolean back) { return new Dye(keyframes, back, delay, duration); }

        public Dye delay(float seconds) { return new Dye(keyframes, cycleBack, seconds, duration); }

        public Dye duration(float seconds) { return new Dye(keyframes, cycleBack, delay, seconds); }

        /** A cor neste instante. Todas as peças usam o mesmo relógio, e o atraso é que as separa. */
        public int at(double seconds) {
            double way = (seconds - delay) / duration;
            double p = way - Math.floor(way);
            if (cycleBack && (long) Math.floor(way) % 2 != 0) p = 1 - p;
            int i = 0;
            while (i < keyframes.size() - 2 && keyframes.get(i + 1).time < p) i++;
            Frame a = keyframes.get(i);
            Frame b = keyframes.get(i + 1);
            float gap = b.time - a.time;
            return OkLab.interpolate(a.color, b.color, gap <= 0 ? 1 : (float) Math.clamp((p - a.time) / gap, 0, 1));
        }

        private boolean sane() {
            return keyframes != null && keyframes.size() >= 2 && keyframes.size() <= MOST && keyframes.stream().allMatch(f -> f != null && f.time >= 0 && f.time <= 1)
                    && duration >= SHORTEST && duration <= SLOWEST && delay >= 0 && delay <= SLOWEST;
        }
    }

    /** O desenho do item, como "minecraft:diamond_sword". */
    public String model;
    /** O desenho da armadura no corpo, como "minecraft:diamond". */
    public String armor;
    public Boolean glint;
    public Integer color;
    public Dye dye;
    /** O código do desenho da cabeça. */
    public String head;
    /** O nome da cabeça animada. */
    public String live;
    public String trimMaterial;
    public String trimPattern;

    public ItemLook copy() {
        ItemLook c = new ItemLook();
        c.model = model;
        c.armor = armor;
        c.glint = glint;
        c.color = color;
        c.dye = dye;
        c.head = head;
        c.live = live;
        c.trimMaterial = trimMaterial;
        c.trimPattern = trimPattern;
        return c;
    }

    public boolean empty() {
        return model == null && armor == null && glint == null && color == null && dye == null && head == null && live == null && trimPattern == null;
    }

    /** Um arquivo mexido à mão não pode travar o desenho do item: o que não serve sai. */
    public ItemLook clean() {
        if (!id(model)) model = null;
        if (!id(armor)) armor = null;
        if (dye != null && !dye.sane()) dye = null;
        if (head != null && !head.matches("[0-9a-f]{30,64}")) head = null;
        if (live != null && !live.matches("[A-Za-z0-9_;:-]{1,100}")) live = null;
        if (!id(trimMaterial) || !id(trimPattern)) trimMaterial = trimPattern = null;
        return this;
    }

    private static boolean id(String text) { return text != null && text.length() <= LONGEST && text.matches(ID); }
}
