package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Os sons que o jogador troca por um que ele escolheu. */
public enum OwnSound {
    ARROW("minecraft:block.note_block.harp", "entity.arrow.hit_player", 0),
    ETHERWARP("minecraft:entity.experience_orb.pickup", "entity.ender_dragon.hurt", 0.53968257F),
    SECRET("minecraft:block.note_block.pling", "", 0),
    CAP("paivasky:whistle", "", 0),
    RNG("paivasky:win", "", 0),
    DOUBLE("paivasky:coin", "", 0),
    MEDAL("paivasky:win", "", 0);

    /** O que um som escolhido tem de seu. */
    public static final class Pick {
        public String sound = "";
        public double volume = 1;
        public double pitch = 1;

        public Pick fix(OwnSound of) {
            if (sound == null || !ID.matcher(sound).matches() && !ReadySounds.file(sound)) sound = of.normal;
            volume = HandLook.within(volume, 0, MOST, 1);
            pitch = HandLook.within(pitch, 0.5, 2, 1);
            return this;
        }
    }

    /** Os últimos que tocaram, sem repetir. */
    public static final class Heard {
        private final int most;
        private final LinkedHashSet<String> all = new LinkedHashSet<>();

        public Heard(int most) { this.most = most; }

        public void add(String sound) {
            all.remove(sound);
            all.add(sound);
            if (all.size() > most) all.removeFirst();
        }

        /** Do mais novo para o mais velho. */
        public List<String> list() { return new ArrayList<>(all.reversed()); }
    }

    /** O dobro do normal. */
    public static final double MOST = 2;
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public final String normal;
    private final String heard;
    /** Zero quando qualquer tom serve. */
    private final float tone;

    OwnSound(String normal, String heard, float tone) {
        this.normal = normal;
        this.heard = heard;
        this.tone = tone;
    }

    public String label() {
        return switch (this) {
            case ARROW -> t("Flecha que acerta", "Arrow hit");
            case ETHERWARP -> "Etherwarp";
            case SECRET -> t("Secret pego", "Secret found");
            case CAP -> t("Limite de criaturas", "Creature limit");
            case RNG -> t("Drop raro (RNG)", "Rare drop (RNG)");
            case DOUBLE -> "Double Hook";
            case MEDAL -> t("Medalha da Miria", "Miria medal");
        };
    }

    /** O som do jogo que este substitui. */
    public boolean hears(String sound, float pitch) { return !heard.isEmpty() && heard.equals(sound) && (tone == 0 || Math.abs(pitch - tone) < 0.001F); }

    /** Muda o volume de um som; no normal, ele não precisa ficar guardado. */
    public static void volume(Map<String, Double> all, String sound, double volume) {
        if (volume == 1) all.remove(sound);
        else all.put(sound, volume);
    }

    public static void fixVolumes(Map<String, Double> all) {
        all.values().removeIf(v -> v == null || !Double.isFinite(v) || v == 1);
        all.replaceAll((k, v) -> Math.clamp(v, 0, MOST));
    }

    /** Um nome que dá para ler, para os sons sem legenda. */
    public static String name(String id) {
        String path = id.substring(id.indexOf(':') + 1).replace('_', ' ').replace('/', '.');
        int dot = path.indexOf('.');
        String text = dot < 0 ? path : path.substring(0, dot) + ": " + path.substring(dot + 1).replace('.', ' ');
        return text.isEmpty() ? id : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
