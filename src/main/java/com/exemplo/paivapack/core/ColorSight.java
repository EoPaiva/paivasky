package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.Map;

/** As cores do mod trocadas por outras que quem é daltônico separa. Os tons foram escolhidos por simulação dos três tipos de daltonismo. */
public enum ColorSight {
    NORMAL,
    /** Verde e vermelho se confundem: protanopia e deuteranopia. */
    RED_GREEN,
    /** Azul e amarelo se confundem: tritanopia. */
    BLUE_YELLOW;

    private static final int GOOD = 0x9BE8BF;
    private static final int BAD = 0xFF8A8A;
    private final Map<Integer, Integer> swap = new HashMap<>();

    static {
        // incomum, raro, épico, lendário, mítico, divino, especial: primeiro o tom suave, depois o do jogo
        int[] soft = {GOOD, 0x8FA8FF, 0xC58BE8, 0xFFD58A, 0xF5B3EC, 0x8FE3F2, BAD};
        int[] game = {0x55FF55, 0x5555FF, 0xAA00AA, 0xFFAA00, 0xFF55FF, 0x55FFFF, 0xFF5555};
        rarities(RED_GREEN, soft, game, 0x6DB8FF, 0x236EFF, 0x48958B, 0xFFD91D, 0xC8D5FF, 0x97DB9F, 0xFFA033);
        rarities(BLUE_YELLOW, soft, game, 0x6FE3D0, 0x1881E6, 0xA04FC0, 0xDB0008, 0xFF96FF, 0x9CA27C, 0xFF6F7D);
        // o mapa da dungeon: entrada, armadilha, miniboss, sangue, sala perfeita
        RED_GREEN.swap.putAll(Map.of(0x4FA877, 0x3B8FD0, 0xD08548, 0xE8A33A, 0xCDB64C, 0xF2E27A, 0xC24A55, 0x8A1F2B, 0x9BEFBE, 0x6DB8FF));
        BLUE_YELLOW.swap.putAll(Map.of(0xCDB64C, 0xF2D9D0, 0x9BEFBE, 0x6FE3D0));
    }

    private static void rarities(ColorSight to, int[] soft, int[] game, int... seen) {
        for (int i = 0; i < seen.length; i++) {
            to.swap.put(soft[i], seen[i]);
            to.swap.put(game[i], seen[i]);
        }
    }

    public static ColorSight of(Config c) { return c.colorBlindRed ? RED_GREEN : c.colorBlindBlue ? BLUE_YELLOW : NORMAL; }

    /** @param rgb sem a força; o que não é uma cor do mod volta igual */
    public int see(int rgb) { return swap.isEmpty() ? rgb : swap.getOrDefault(rgb, rgb); }
}
