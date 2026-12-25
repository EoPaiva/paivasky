package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;

/** O que é sempre igual nos enigmas: os desenhos que existem e o que fazer em cada um. As respostas vêm do Odin (BSD-3-Clause). */
public final class PuzzleBook {
    /** Os pares de lanternas da sala do creeper, {x, y, z, x, y, z} dentro dela. */
    public static final int[][] BEAMS = {{15, 74, 15, 15, 84, 13}, {15, 78, 3, 15, 76, 27}, {22, 80, 22, 4, 72, 8}, {24, 77, 7, 5, 76, 24}, {27, 78, 14, 2, 75, 16},
        {26, 78, 12, 3, 76, 18}, {25, 79, 21, 4, 75, 9}, {25, 76, 23, 6, 74, 5}, {18, 82, 8, 10, 69, 27}, {18, 81, 21, 9, 69, 3}, {9, 81, 20, 26, 70, 7}};

    /** Os oito desenhos de caixas e os botões a clicar, em ordem: {x, z da caixa, x, z do botão}. */
    private static final Map<String, int[][]> BOXES = Map.of(
            "010000010111101001010011100000101110000111", new int[][] {{22, 15, 23, 15}, {19, 21, 20, 21}},
            "100000111101111011101110001110111010000000", new int[][] {{21, 14, 21, 13}, {15, 17, 15, 16}, {15, 20, 15, 19}, {13, 21, 14, 21}},
            "110001110111011010001100111111100011000001", new int[][] {{15, 14, 15, 13}, {19, 21, 20, 21}},
            "100100101000100010100010101000101000100010", new int[][] {{22, 21, 23, 21}},
            "000000011111101001010011100000101110000110", new int[][] {{13, 12, 14, 12}},
            "000000001111100100010010001011111110000000", new int[][] {{24, 11, 24, 10}, {24, 14, 24, 13}, {24, 17, 24, 16}, {24, 21, 24, 19}, {22, 21, 23, 21}},
            "000000010101110101010011010000010100000000", new int[][] {{22, 18, 23, 18}},
            "100101001000000010101001111101010101010101", new int[][] {{21, 11, 21, 10}, {22, 21, 23, 21}});

    private static final Map<String, List<String>> TAB = Map.of("Boxes-Room", List.of("Boulder"), "Creeper-Room", List.of("Creeper Beams"),
            "Blaze-Room", List.of("Higher Or Lower", "Higher Blaze", "Lower Blaze"), "Ice-Silverfish", List.of("Ice Path"), "Ice-Path", List.of("Ice Fill"),
            "Trivia", List.of("Quiz"), "Teleport-Pad", List.of("Teleport Maze"), "Three-Chests", List.of("Three Weirdos"),
            "Tic-Tac-Toe", List.of("Tic Tac Toe"), "Water", List.of("Water Board"));

    private PuzzleBook() { }

    /** @param layout seis fileiras de sete, da saída para a entrada, com 1 onde há caixa @return nulo se o desenho não é conhecido */
    public static int[][] boxes(String layout) { return BOXES.get(layout); }

    /** Como está o enigma desta sala na lista do Tab: '✔', '✖', '✦', ou 0 se ela não diz. */
    public static char state(String room, List<String> tab) {
        for (var e : TAB.entrySet()) {
            if (!room.startsWith(e.getKey())) continue;
            for (String line : tab) {
                String text = line.strip();
                for (String name : e.getValue()) {
                    int at = name.length() + 3;
                    if (text.startsWith(name + ": [") && text.length() > at) return text.charAt(at);
                }
            }
        }
        return 0;
    }
}
