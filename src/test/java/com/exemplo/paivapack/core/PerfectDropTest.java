package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PerfectDropTest {
    private static final long NOW = 1_798_000_000_000L;
    private final PerfectDrop watch = new PerfectDrop();

    private boolean falls(String id, int quality, String uuid, long born) { return watch.falls(id, quality, uuid, born, true, NOW); }

    @Test
    void onlyThePerfectChestplateCounts() {
        assertFalse(falls(PerfectDrop.ID, 49, "a", NOW));
        assertFalse(falls(PerfectDrop.ID, 0, "b", NOW));
        assertFalse(falls("SKELETON_MASTER_HELMET", 50, "c", NOW));
        assertFalse(falls("SKELETOR_CHESTPLATE", 50, "d", NOW));
        assertTrue(falls(PerfectDrop.ID, 50, "e", NOW));
    }

    @Test
    void theSamePieceCountsOnce() {
        assertTrue(falls(PerfectDrop.ID, 50, "a", NOW));
        assertFalse(falls(PerfectDrop.ID, 50, "a", NOW), "mudou de lugar no inventário");
        assertTrue(falls(PerfectDrop.ID, 50, "b", NOW), "outra peça");
    }

    @Test
    void whatThePlayerBroughtIsNotADrop() {
        assertFalse(watch.falls(PerfectDrop.ID, 50, "a", NOW, false, NOW), "chegou com ela");
        assertFalse(falls(PerfectDrop.ID, 50, "a", NOW), "tirou do corpo depois");
    }

    @Test
    void anOldPieceFromAFriendIsNotADrop() {
        assertFalse(falls(PerfectDrop.ID, 50, "a", NOW - 11 * 60_000));
        assertFalse(falls(PerfectDrop.ID, 50, "b", 1), "data escrita do jeito antigo");
        assertTrue(falls(PerfectDrop.ID, 50, "c", NOW - 9 * 60_000));
        assertTrue(falls(PerfectDrop.ID, 50, "d", NOW + 60_000), "o relógio do PC atrasado");
        assertTrue(falls(PerfectDrop.ID, 50, "e", 0), "sem data nenhuma");
    }

    @Test
    void theChannelTakesTheName() {
        RngPost post = new RngPost(PerfectDrop.NAME, "", false, 1, 0, 0, "Catacombs (M7)", 1, 0, 0, NOW, "0.3.15-alpha Completa");
        assertEquals(post, RngPost.parse(post.json()));
    }
}
