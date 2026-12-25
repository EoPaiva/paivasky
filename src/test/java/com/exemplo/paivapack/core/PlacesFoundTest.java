package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Places.Spot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlacesFoundTest {
    /** Lugares anotados por quem usou a 0.1.0-alpha. */
    private static final Set<String> OLD = Set.of("-354,73,-285", "38,89,20");

    @Test
    void whatWasFoundInAnOlderVersionStaysFound() {
        assertEquals(1, Places.relics().stream().filter(s -> Places.taken(OLD, s)).count());
        assertEquals(1, Places.enigmas().stream().filter(s -> Places.taken(OLD, s)).count());
        assertEquals(0, Places.relics().stream().filter(s -> Places.taken(Set.of(), s)).count());
    }

    @Test
    void oneFoundPlaceNeverCountsForAnother() {
        for (List<Spot> all : List.of(Places.relics(), Places.enigmas()))
            for (Spot s : all) assertEquals(1, all.stream().filter(o -> Places.taken(Set.of(s.key()), o)).count(), s.key());
    }
}
