package com.exemplo.paivapack.core;

import java.util.HashSet;
import java.util.Set;

/** O Skeleton Master Chestplate com a melhor qualidade que existe. As outras peças têm o mesmo nome: só o item diz qual é a perfeita. */
public final class PerfectDrop {
    public static final String ID = "SKELETON_MASTER_CHESTPLATE";
    /** Como o jogo chama qualquer uma delas. */
    public static final String PIECE = "Skeleton Master Chestplate";
    /** Como o mod chama a perfeita. */
    public static final String NAME = "Perfect " + PIECE;
    private static final int BEST = 50;
    /** Uma peça mais velha que isto não caiu agora: um amigo a jogou no chão. */
    private static final long FRESH = 10 * 60_000;
    private final Set<String> known = new HashSet<>();

    /**
     * @param boost   a qualidade, de 0 a 50
     * @param mark    o que distingue esta peça de outra igual
     * @param born    quando ela foi criada, ou 0 se não diz
     * @param settled falso enquanto o inventário ainda chega: o que aparece aí veio com o jogador
     * @return se ela acabou de cair
     */
    public boolean falls(String id, int boost, String mark, long born, boolean settled, long now) {
        if (boost < BEST || !ID.equals(id) || !known.add(mark)) return false;
        return settled && (born == 0 || now - born < FRESH);
    }
}
