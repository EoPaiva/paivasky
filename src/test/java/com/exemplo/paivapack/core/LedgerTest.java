package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Ledger.Flow;
import com.exemplo.paivapack.core.Ledger.Kind;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LedgerTest {
    private final Ledger ledger = new Ledger();
    private final Notebook book = new Notebook();

    private Map<Kind, Flow> today() { return Ledger.sum(book, 100, 100); }

    @Test
    void knowsTheMessages() {
        assertEquals(Kind.BAZAAR, Ledger.chat("[Bazaar] Bought 1x Small Storage for 3,999.5 coins!"));
        assertEquals(Kind.AUCTION, Ledger.chat("You purchased Wither Leggings for 3,800,000 coins!"));
        assertEquals(Kind.AUCTION, Ledger.chat("You collected 1,732,500 coins from selling [Lvl 18] Griffin to [VIP+] NottJeff in an auction!"));
        assertEquals(Kind.SHOP, Ledger.chat("You sold Evergreen Chip x64 for 9,600,000 Coins!"));
        assertEquals(Kind.BANK, Ledger.chat("You have withdrawn 5M coins! You now have 1M coins in your account!"));
        assertNull(Ledger.chat("[117] [MVP+] Name: You purchased Trapper Crest for 500 coins!"));
    }

    @Test
    void theMessageMayComeAfterTheScoreboard() {
        ledger.purse(1000, "", 0);
        ledger.purse(400, "", 1000);
        ledger.settle(book, 100, 1500, false);
        assertTrue(today().isEmpty(), "ainda espera a mensagem");
        ledger.message("[Bazaar] Bought 8x Diamante's Handle for 600 coins!", 2000);
        ledger.settle(book, 100, 4500, false);
        assertEquals(new Flow(0, 600), today().get(Kind.BAZAAR));
    }

    @Test
    void withoutAMessageTheMenuTells() {
        ledger.purse(1000, "", 0);
        ledger.purse(3000, "Your Bazaar Orders", 10);
        ledger.purse(3050, "", 20_000);
        ledger.settle(book, 100, 40_000, false);
        assertEquals(new Flow(2000, 0), today().get(Kind.BAZAAR));
        assertEquals(new Flow(50, 0), today().get(Kind.PLAY));
    }

    @Test
    void theBankIsNotProfit() {
        ledger.purse(1000, "", 0);
        ledger.purse(5_001_000, "Bank", 10);
        ledger.settle(book, 100, 10, true);
        assertEquals(new Flow(0, 0), Ledger.total(today()));
        assertEquals(5_000_000, today().get(Kind.BANK).in());
    }

    @Test
    void joiningIsNotIncome() {
        ledger.purse(0, "", 0);
        ledger.purse(900, "", 100);
        ledger.leave();
        ledger.purse(-1, "", 200);
        ledger.purse(0, "", 200);
        ledger.purse(70_000, "", 300);
        ledger.settle(book, 100, 9000, true);
        assertTrue(today().isEmpty());
    }

    @Test
    void oldDaysGoAway() {
        book.set("extrato.38.PLAY.in", 5);
        book.set("extrato.39.PLAY.in", 7);
        Ledger.prune(book, 100);
        assertEquals(7, Ledger.sum(book, 0, 100).get(Kind.PLAY).in());
        assertEquals(1, Ledger.sum(book, 0, 100).size());
    }
}
