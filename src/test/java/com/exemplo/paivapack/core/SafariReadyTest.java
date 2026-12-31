package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariReady.Thing;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafariReadyTest {
    private final SafariReady ready = new SafariReady();

    @Test
    void tellsOnceWhenItFills() {
        assertEquals(List.of(), ready.read(Biome.HAUNTED, Set.of()));
        assertEquals(List.of(Thing.INCENSE), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)));
        assertEquals(List.of(), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)));
        ready.read(Biome.HAUNTED, Set.of());
        assertEquals(List.of(), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)), "uma vez por partida");
        ready.clear();
        ready.read(Biome.HAUNTED, Set.of());
        assertEquals(List.of(Thing.INCENSE), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)));
    }

    @Test
    void whatWasReadyOnArrivalIsNotNews() {
        assertEquals(List.of(), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)));
        ready.clear();
        ready.read(Biome.FOREST, Set.of());
        assertEquals(List.of(), ready.read(Biome.FOREST, Set.of(Thing.GEMS)), "as gemas são da Cavern");
        assertEquals(List.of(), ready.read(Biome.CAVERN, Set.of(Thing.GEMS)));
        ready.clear();
        ready.read(Biome.FOREST, Set.of());
        assertEquals(List.of(), ready.read(Biome.CAVERN, Set.of(Thing.GEMS)), "ficou pronto na mesma hora em que chegou");
    }

    @Test
    void aNewRunForgetsWhatWasMissing() {
        ready.read(Biome.HAUNTED, Set.of());
        ready.clear();
        ready.read(null, Set.of(Thing.INCENSE));
        assertEquals(List.of(), ready.read(Biome.HAUNTED, Set.of(Thing.INCENSE)), "já estava pronto quando você chegou");
    }
}
