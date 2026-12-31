package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.exemplo.paivapack.core.Guide.Now;
import com.exemplo.paivapack.core.Guide.Room;
import org.junit.jupiter.api.Test;

/** A tabela de prioridades do pedido, linha por linha. */
class GuideTest {
    /** Blood rusher e secrets ligados, esperando a sala ficar limpa. */
    private static Guide now(boolean opened, Room room, boolean done) { return Guide.of(new Now(true, false, true, opened, false, true, true, room, done, false)); }

    @Test
    void bloodRushShowsOnlyTheNextDoorWhateverTheRoom() { for (Room r : Room.values()) assertEquals(Guide.BLOOD, now(false, r, false), r + ""); }

    @Test
    void withBloodOpenTheRoomDecides() {
        assertEquals(Guide.NONE, now(true, Room.DIRTY, false));
        assertEquals(Guide.SECRETS, now(true, Room.CLEAN, false));
        assertEquals(Guide.NONE, now(true, Room.CLEAN, true));
    }

    @Test
    void anUnknownRoomNeverGetsARoute() {
        assertEquals(Guide.NONE, now(true, Room.UNKNOWN, false));
        assertEquals(Guide.NONE, Guide.of(new Now(true, false, false, true, false, true, false, Room.UNKNOWN, false, false)));
    }

    @Test
    void whoDoesNotWantToWaitSeesTheSecretsBefore() {
        assertEquals(Guide.SECRETS, Guide.of(new Now(true, false, false, false, false, true, false, Room.DIRTY, false, false)));
        assertEquals(Guide.NONE, Guide.of(new Now(true, false, false, false, false, false, false, Room.CLEAN, false, false)));
    }

    @Test
    void inTheBossRoomAndOutsideNothingLeadsAnywhere() {
        assertEquals(Guide.NONE, Guide.of(new Now(true, true, true, false, true, true, false, Room.CLEAN, false, true)));
        assertEquals(Guide.NONE, Guide.of(new Now(false, false, true, false, true, true, false, Room.CLEAN, false, true)));
    }

    @Test
    void theKeyWaitsForTheSecretsAndForTheRush() {
        assertEquals(Guide.KEY, Guide.of(new Now(true, false, false, false, false, true, true, Room.DIRTY, false, true)));
        assertEquals(Guide.SECRETS, Guide.of(new Now(true, false, false, false, false, true, true, Room.CLEAN, false, true)));
        assertEquals(Guide.KEY, Guide.of(new Now(true, false, false, false, false, true, true, Room.CLEAN, true, true)));
        assertEquals(Guide.BLOOD, Guide.of(new Now(true, false, true, false, true, true, false, Room.CLEAN, false, true)));
        assertEquals(Guide.CLEAR, Guide.of(new Now(true, false, true, true, true, true, false, Room.CLEAN, false, true)));
    }
}
