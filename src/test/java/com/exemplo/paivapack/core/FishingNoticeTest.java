package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class FishingNoticeTest {
    @Test void whatTheGameSaysOnce() {
        assertEquals(FishingNotice.BAITS_OFF, FishingNotice.of("Use Baits From Sacks are now disabled!"));
        assertEquals(FishingNotice.WORMHOLE, FishingNotice.of("Your Wormhole closed up..."));
        assertEquals(FishingNotice.CHUM, FishingNotice.of("Automatically picked up the Chum Bucket you left back there!"));
        assertNull(FishingNotice.of("Party > Ana: Your Wormhole closed up..."));
        assertEquals("Lord Jawbus", FishingNotice.cocoon("CAUGHT! You cocooned a Lord Jawbus!"));
        assertEquals("Alligator", FishingNotice.cocoon("CAUGHT! You cocooned an Alligator!"));
        assertNull(FishingNotice.cocoon("Ana: CAUGHT! You cocooned a Lord Jawbus!"));
    }

    @Test void theWayOfTheNessie() {
        assertEquals("Driptoad Delve", FishingNotice.nessie(-664, 71, 13));
        assertEquals("Jade Dragon", FishingNotice.nessie(-660, 70, 1));
        assertNull(FishingNotice.nessie(-600, 71, 13));
    }

    @Test void theBaitSwitch() {
        assertEquals(true, FishingNotice.baits("Use Baits From Sacks", List.of("", "Click to disable!")));
        assertEquals(false, FishingNotice.baits("Use Baits From Sacks", List.of("", "Click to enable!")));
        assertNull(FishingNotice.baits("Whale Bait", List.of("Click to disable!")));
    }

    @Test void howFullABottleIs() {
        assertEquals(50, FishingNotice.full("Empty Storm Bottle", k -> k.equals("thunder_charge") ? 250_000 : 0));
        assertEquals(0, FishingNotice.full("Empty Hurricane Bottle", k -> 0));
        assertEquals(99, FishingNotice.full("Moby-Duck", k -> k.equals("seconds_held") ? 1_079_999 : 0), "só é 100 quando acaba de verdade");
        assertEquals(-1, FishingNotice.full("Filled Thunder in a Bottle", k -> 50_000));
        assertEquals(-1, FishingNotice.full("Whale Bait", k -> 50_000));
    }
}
