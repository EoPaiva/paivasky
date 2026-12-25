package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.TradeWatch.Side;
import com.exemplo.paivapack.core.TradeWatch.Thing;
import java.util.List;
import org.junit.jupiter.api.Test;

class TradeWatchTest {
    private static final Thing HYPERION = new Thing("a1", "Hyperion", 1, 9e8);
    private final TradeWatch watch = new TradeWatch();

    private static Side side(double coins, Thing... things) { return new Side(List.of(things), coins); }

    @Test
    void readsThePartner() {
        assertEquals("VerticleFr", TradeWatch.partner("You     VerticleFr"));
        assertNull(TradeWatch.partner("Your Bazaar Orders"));
        assertNull(TradeWatch.partner("Large Chest"));
    }

    @Test
    void knowsEachSide() {
        assertTrue(TradeWatch.mine(0) && TradeWatch.mine(30) && TradeWatch.theirs(5) && TradeWatch.theirs(35));
        assertFalse(TradeWatch.mine(4) || TradeWatch.theirs(4) || TradeWatch.mine(36) || TradeWatch.theirs(44));
    }

    @Test
    void readsCoins() {
        assertEquals(1_000, TradeWatch.coins(List.of("Lump-sum amount", "", "(1,000)")));
        assertEquals(1, TradeWatch.coins(List.of("Lump-sum amount", "", "1")));
        assertEquals(0, TradeWatch.coins(List.of("Damage: +260", "LEGENDARY SWORD")));
    }

    @Test
    void addsUpAndSaysWhatHasNoPrice() {
        Side s = side(5e6, HYPERION, new Thing("b", "Bolo", 1, 0));
        assertEquals(9.05e8, s.worth());
        assertEquals(1, s.unknown());
    }

    @Test
    void theSwapScamIsCaught() {
        assertTrue(watch.look(side(0, HYPERION)).isEmpty());
        // Sai a espada de verdade e entra outra, com o mesmo nome
        assertEquals(List.of("Hyperion"), watch.look(side(0, new Thing("z9", "Hyperion", 1, 100))));
        assertTrue(watch.look(side(0, new Thing("z9", "Hyperion", 1, 100))).isEmpty());
        assertEquals(List.of("Hyperion"), watch.warnings());
    }

    @Test
    void fewerItemsOrCoinsIsAWarningToo() {
        watch.look(side(5e6, new Thing("d", "Enchanted Diamond", 64, 1e5)));
        assertEquals(List.of("60x Enchanted Diamond", "4M" + Words.t(" moedas", " coins")), watch.look(side(1e6, new Thing("d", "Enchanted Diamond", 4, 1e4))));
    }

    @Test
    void theSameItemComingBackClearsTheWarning() {
        watch.look(side(0, HYPERION));
        watch.look(side(0));
        assertEquals(1, watch.warnings().size());
        watch.look(side(0, HYPERION));
        assertTrue(watch.warnings().isEmpty());
    }

    @Test
    void givingBackOnlyAPartKeepsTheWarning() {
        Thing full = new Thing("d", "Enchanted Diamond", 64, 1e5);
        watch.look(side(8.5e8, full));
        watch.look(side(1e6, new Thing("d", "Enchanted Diamond", 4, 1e4)));
        assertTrue(watch.look(side(1.1e6, new Thing("d", "Enchanted Diamond", 5, 1e4))).isEmpty());
        assertEquals(List.of("59x Enchanted Diamond", Prices.format(8.5e8 - 1.1e6) + Words.t(" moedas", " coins")), watch.warnings());
        watch.look(side(8.5e8, full));
        assertTrue(watch.warnings().isEmpty());
    }

    @Test
    void addingIsFine() {
        watch.look(side(0));
        assertTrue(watch.look(side(1e6, HYPERION)).isEmpty());
        assertTrue(watch.warnings().isEmpty());
    }

    @Test
    void offersBelowTheirItems() {
        assertEquals(List.of(new TradeWatch.Offer(10, 900_000_000), new TradeWatch.Offer(15, 850_000_000), new TradeWatch.Offer(20, 800_000_000)),
                TradeWatch.offers(side(0, new Thing("a", "Hyperion", 1, 1e9))));
        assertEquals(List.of(), TradeWatch.offers(side(5e8)), "só moedas não se compram");
        assertEquals(List.of(), TradeWatch.offers(side(0, new Thing("a", "Stick", 1, 40))));
    }

    @Test
    void saysHowFarBelowTheOfferIs() {
        Side sword = side(0, HYPERION);
        assertEquals(20, TradeWatch.below(side(7.2e8), sword));
        assertEquals(-10, TradeWatch.below(side(9.9e8), sword));
        assertEquals(TradeWatch.NO_OFFER, TradeWatch.below(side(0), sword));
        assertEquals(TradeWatch.NO_OFFER, TradeWatch.below(side(1e6), side(0)));
    }
}
