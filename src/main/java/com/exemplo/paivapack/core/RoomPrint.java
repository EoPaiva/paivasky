package com.exemplo.paivapack.core;

import java.util.Set;
import java.util.function.IntFunction;

/** Reconhece uma sala da dungeon pela coluna de blocos do centro. O cálculo tem de ser igual ao que gerou a lista de salas. */
public final class RoomPrint {
    public static final int SIZE = 32;
    private static final int START = -185;
    private static final int TOP = 140;
    private static final int BOTTOM = 12;
    /** O que muda conforme o jogador mexe na sala. */
    private static final Set<String> SKIP = Set.of("minecraft:oak_planks", "minecraft:trapped_chest", "minecraft:chest");

    private RoomPrint() { }

    /** Centro do quadrado da grade em que está a coordenada. Vale para x e para z. */
    public static int center(int v) { return Math.floorDiv(v - START + SIZE / 2, SIZE) * SIZE + START; }

    /** O centro do quadrado número n, contando do canto da dungeon. */
    public static int at(int n) { return START + n * SIZE; }

    /** @param block o nome do bloco em cada altura */
    public static int hash(int height, IntFunction<String> block) {
        int top = Math.clamp(height, BOTTOM - 1, TOP);
        StringBuilder text = new StringBuilder(4096).repeat("0", TOP - top);
        int bedrock = 0;
        for (int y = top; y >= BOTTOM; y--) {
            String name = block.apply(y);
            if (name.equals("minecraft:air") && bedrock >= 2 && y < 69) {
                text.repeat("0", y - BOTTOM + 1);
                break;
            }
            if (name.equals("minecraft:bedrock")) {
                bedrock++;
            } else {
                bedrock = 0;
                if (SKIP.contains(name)) continue;
            }
            text.append("Block{").append(name).append('}');
        }
        return text.toString().hashCode();
    }
}
