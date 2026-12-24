package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SackTextTest {
    @Test
    void readsWhatEntersAndLeaves() {
        assertEquals(List.of(new PickupLog.Line("Mithril", 1204), new PickupLog.Line("❂ Rough Ruby Gemstone", 32)),
                PickupLog.sack("Added items:\n  +1,204 Mithril (Mining Sack)\n  +32 ❂ Rough Ruby Gemstone (Gemstone Sack)\n\nThis message can be disabled in the settings."));
        assertEquals(List.of(new PickupLog.Line("Fish Bait", -11)), PickupLog.sack("Removed items:\n  -11 Fish Bait (Bait Sack)"));
    }
}
