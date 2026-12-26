package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Pattern;

/** Tudo o que se procura nas Crystal Hollows. Os cinco primeiros guardam um cristal. */
public enum HollowsPlace {
    TEMPLE("Jungle Temple", "Amethyst", Quarter.JUNGLE, 0xC99BFF, "jungle temple|temple|kalhuiki"),
    DIVAN("Mines of Divan", "Jade", Quarter.MITHRIL, 0x7EE08A, "divan'?s?"),
    QUEEN("Goblin Queen's Den", "Amber", Quarter.GOBLIN, 0xFFB35C, "goblin queen'?s?|queen'?s?"),
    CITY("Lost Precursor City", "Sapphire", Quarter.PRECURSOR, 0x7FB2FF, "precursor city|precursor|city"),
    KHAZAD("Khazad-dûm", "Topaz", Quarter.MAGMA, 0xFFE066, "khazad(?:[- ]d[uû]m)?|bal"),
    KING("King Yolkar", "", Quarter.GOBLIN, 0xFF9A7A, "king yolkar|goblin king|yolkar|king"),
    ODAWA("Odawa", "", Quarter.JUNGLE, 0x9BE8BF, "odawa'?s?"),
    GUARDIAN("Key Guardian", "", Quarter.JUNGLE, 0x9BE8BF, "key guardian|guardian"),
    CORLEONE("Boss Corleone", "", Quarter.MITHRIL, 0xFF8A8A, "corleone"),
    XALX("Xalx", "", Quarter.GOBLIN, 0xB4DB55, "xalx"),
    PETE("Professor Pete", "", Quarter.GOBLIN, 0xB4DB55, "professor pete|pete"),
    DRAGON("Dragon's Lair", "", Quarter.ANY, 0xFFC94D, "dragon'?s? lair|golden dragon|dragon"),
    GROTTO("Fairy Grotto", "", Quarter.ANY, 0xFF8AD0, "fairy grotto|grotto|fairy"),
    WORM("Worm Fishing", "", Quarter.PRECURSOR, 0xFFB35C, "worm fishing|worms?");

    /** Cada quarto com uma folga: um lugar pode passar da divisa. */
    public enum Quarter {
        JUNGLE("Jungle"), MITHRIL("Mithril Deposits"), GOBLIN("Goblin Holdout"), PRECURSOR("Precursor Remnants"), MAGMA("Magma Fields"), ANY("");

        public final String title;

        Quarter(String title) { this.title = title; }

        public boolean near(double x, double y, double z) {
            return switch (this) {
                case JUNGLE -> x <= 576 && z <= 576;
                case MITHRIL -> x > 448 && z <= 576;
                case GOBLIN -> x <= 576 && z > 448;
                case PRECURSOR -> x > 448 && z > 448;
                case MAGMA -> y < 80;
                case ANY -> true;
            };
        }

        /** O quarto deste ponto, sem folga. */
        public static Quarter of(double x, double y, double z) {
            if (y <= 64) return MAGMA;
            return x < 513 ? z < 513 ? JUNGLE : GOBLIN : z < 513 ? MITHRIL : PRECURSOR;
        }
    }

    public static final List<HollowsPlace> ALL = List.of(values());

    public final String title;
    /** O cristal que está lá, ou vazio. */
    public final String crystal;
    public final Quarter quarter;
    public final int color;
    private final Pattern said;

    HollowsPlace(String title, String crystal, Quarter quarter, int color, String said) {
        this.title = title;
        this.crystal = crystal;
        this.quarter = quarter;
        this.color = color;
        this.said = Pattern.compile("(?i)(?<![a-z])(?:" + said + ")(?![a-z])");
    }

    /** O lugar de que alguém fala neste pedaço de mensagem, ou nulo. */
    public static HollowsPlace said(String text) {
        // "Goblin Queen" antes de "king", "Key Guardian" depois de "Jungle Temple": vale o que aparece primeiro
        HollowsPlace best = null;
        int at = Integer.MAX_VALUE;
        for (HollowsPlace p : ALL) {
            var m = p.said.matcher(text);
            if (m.find() && m.start() < at) {
                best = p;
                at = m.start();
            }
        }
        return best;
    }

    /** O lugar onde o jogador está, segundo o placar. */
    public static HollowsPlace here(List<String> board) {
        for (String line : board) for (HollowsPlace p : ALL) if (SmallText.place(List.of(line)).contains(p.title)) return p;
        return null;
    }

    /** De quem é este nome em cima da cabeça; nulo se não diz nada. Um pet Golden Dragon tem nível ou dono no nome. */
    public static HollowsPlace named(String name) {
        String n = name.strip().replaceFirst("^(?:\\[NPC]|\\[Lv\\d+])\\s*", "");
        if (n.startsWith("Keeper of ")) return DIVAN;
        if (n.startsWith("Kalhuiki Door Guardian")) return TEMPLE;
        if (n.startsWith("Professor Robot")) return CITY;
        if (n.startsWith("Goblin Queen")) return QUEEN;
        if (n.matches("Golden Dragon(?:\\s+[\\d,.kKmMbB/]+❤)?")) return DRAGON;
        for (HollowsPlace p : List.of(KING, ODAWA, GUARDIAN, CORLEONE, XALX, PETE)) if (n.startsWith(p.title)) return p;
        return null;
    }

    /** O lugar de quem fala com o jogador, ou do cristal que ele acabou de pegar. */
    public static HollowsPlace heard(String message) {
        String m = message.strip();
        if (m.startsWith("[NPC] ")) return named(m.substring(0, Math.max(6, m.indexOf(':'))));
        if (m.contains(":")) return null;
        for (HollowsPlace p : ALL) if (!p.crystal.isEmpty() && m.contains(p.crystal + " Crystal")) return p;
        return null;
    }

    /**
     * Para onde a Wishing Compass leva, conforme de onde ela foi usada.
     * @param key leva a Jungle Key @param scent tem o King's Scent
     */
    public static HollowsPlace compass(double x, double y, double z, boolean key, boolean scent) {
        return switch (Quarter.of(x, y, z)) {
            case JUNGLE -> key ? TEMPLE : ODAWA;
            case MITHRIL -> DIVAN;
            case GOBLIN -> scent ? QUEEN : KING;
            case PRECURSOR -> CITY;
            default -> KHAZAD;
        };
    }
}
