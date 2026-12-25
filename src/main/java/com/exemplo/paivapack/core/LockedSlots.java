package com.exemplo.paivapack.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Os espaços do inventário que o jogador trancou, pelo número do jogo: 0 a 8 a barra, 9 a 35 o resto, 36 a 40 a armadura e a outra mão. */
public final class LockedSlots {
    public static final int NONE = -1;
    private static final int LAST = 40;

    private LockedSlots() { }

    /** @param slot o espaço do clique, ou {@link #NONE} se não é do jogador; @param swap o da barra que uma tecla de número trocaria */
    public static boolean holds(List<Integer> locked, int slot, int swap) { return slot != NONE && locked.contains(slot) || swap != NONE && locked.contains(swap); }

    /** @return verdadeiro se ficou trancado */
    public static boolean flip(List<Integer> locked, int slot) {
        if (locked.remove((Integer) slot)) return false;
        return locked.add(slot);
    }

    public static void fix(List<Integer> locked) {
        Set<Integer> seen = new HashSet<>();
        locked.removeIf(s -> s == null || s < 0 || s > LAST || !seen.add(s));
    }
}
