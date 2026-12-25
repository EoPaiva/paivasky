package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TravelTest {
    private final Travel travel = new Travel(new Notebook());

    private static List<String> ids(List<Travel.Place> places) { return places.stream().map(Travel.Place::id).toList(); }

    @Test
    void readsTheTargetOfACommand() {
        assertEquals("forge", Travel.target("warp forge"));
        assertEquals("island", Travel.target("is"));
        assertEquals("hub", Travel.target("Hub"));
        assertNull(Travel.target("warp"));
        assertNull(Travel.target("p warp"));
        assertNull(Travel.target("warp to the moon"));
    }

    @Test
    void everyPlaceGoesWhereItsCommandSays() {
        for (Travel.Place p : Travel.PLACES) assertEquals(p.id(), Travel.target(p.command()));
    }

    @Test
    void theMostUsedComeFirst() {
        travel.arrived("forge");
        travel.arrived("end");
        travel.arrived("end");
        assertEquals(List.of("end", "forge"), ids(travel.favorites(4)));
        assertEquals(List.of("end"), ids(travel.favorites(1)));
    }

    @Test
    void learnsAPlaceThatWasTyped() {
        assertTrue(travel.search("lugar novo").isEmpty());
        travel.arrived("lugar_novo");
        assertEquals(List.of("lugar_novo"), ids(travel.search("lugar novo")));
        assertEquals("Lugar novo", travel.search("lugar")
                .getFirst().pt());
    }

    @Test
    void searchIgnoresAccentsAndPutsTheStartFirst() {
        assertEquals("drag", travel.search("dragao").getFirst().id());
        assertEquals("garden", travel.search("gar").getFirst().id());
        assertEquals("deep", travel.search("de").getFirst().id());
        assertTrue(travel.search(" ").isEmpty());
    }

    @Test
    void aRefusedPlaceGoesToTheEndUntilItWorks() {
        travel.arrived("deep");
        travel.refused("deep");
        assertTrue(travel.favorites(4).isEmpty());
        assertEquals("deep", travel.search("de").getLast().id());
        travel.arrived("deep");
        assertFalse(travel.locked(travel.search("deep").getFirst()));
    }
}
