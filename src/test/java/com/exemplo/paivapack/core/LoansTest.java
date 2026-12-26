package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Loans.Loan;
import com.exemplo.paivapack.core.Loans.Trade;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoansTest {
    private static final long DAY = 86_400_000;
    private final Loans loans = new Loans();

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    private Trade trade(String... lines) {
        for (String l : lines) loans.hear(l);
        return loans.finished();
    }

    @Test
    void readsBothSidesOfATrade() {
        Trade t = trade("Trade completed with [MVP+] Bia!", " + 1x Hyperion", " + 500k coins", " - 64x Enchanted Diamond");
        assertEquals("Bia", t.who());
        assertEquals("[Hyperion, 500k de moedas]", t.got().toString());
        assertEquals("[64x Enchanted Diamond]", t.gave().toString());
        assertNull(loans.finished()); // cada troca conta uma vez
    }

    @Test
    void linesOutsideATradeMeanNothing() {
        assertNull(trade(" + 1x Hyperion"));
        assertEquals("[Hyperion]", trade("Trade completed with Bia!", " + 1x Hyperion", "You found a chest!", " + 1x Terminator").got().toString());
    }

    @Test
    void onlyAGiftCanBeALoan() {
        assertTrue(trade("Trade completed with Bia!", " - 1x Hyperion").oneSided());
        assertTrue(trade("Trade completed with Bia!", " + 10M coins").oneSided());
        assertFalse(trade("Trade completed with Bia!", " - 1x Hyperion", " + 900M coins").oneSided());
        assertFalse(trade("Trade completed with Bia!").oneSided());
        assertFalse(trade("Trade completed with Bia!", " - 500 coins").oneSided()); // troco não é empréstimo
    }

    @Test
    void whatWasLentComesBack() {
        loans.add(trade("Trade completed with Bia!", " - 1x ✪ Hyperion", " - 10M coins"), 0);
        assertEquals(2, loans.all().size());
        assertTrue(loans.all().getFirst().mine);
        assertEquals(List.of("Hyperion"), names(loans.settle(trade("Trade completed with BIA!", " + 1x Hyperion"))));
        assertEquals(List.of("10M de moedas"), loans.all().stream().map(Loan::what).toList());
    }

    @Test
    void coinsCanComeBackInParts() {
        loans.add(trade("Trade completed with Bia!", " - 10M coins"), 0);
        assertEquals(List.of(), loans.settle(trade("Trade completed with Bia!", " + 4M coins")));
        assertEquals("6M de moedas", loans.all().getFirst().what());
        assertEquals(1, loans.settle(trade("Trade completed with Bia!", " + 6M coins")).size());
        assertTrue(loans.all().isEmpty());
    }

    @Test
    void anotherPersonOrDirectionSettlesNothing() {
        loans.add(trade("Trade completed with Bia!", " - 1x Hyperion"), 0);
        loans.settle(trade("Trade completed with Leo!", " + 1x Hyperion"));
        loans.settle(trade("Trade completed with Bia!", " - 1x Hyperion"));
        assertEquals(1, loans.all().size());
    }

    @Test
    void whatIBorrowedIsPaidByGivingIt() {
        loans.add(trade("Trade completed with Bia!", " + 1x Terminator"), 0);
        assertFalse(loans.all().getFirst().mine);
        assertEquals(1, loans.settle(trade("Trade completed with Bia!", " - 1x Terminator")).size());
    }

    @Test
    void aReforgeOnTheWayBackIsStillTheSameItem() {
        loans.add(trade("Trade completed with Bia!", " - 1x Heroic Hyperion ✪✪✪✪✪"), 0);
        assertEquals(1, loans.settle(trade("Trade completed with Bia!", " + 1x Withered Hyperion ✪✪✪✪✪")).size());
        loans.add(trade("Trade completed with Bia!", " - 1x Enchanted Diamond Block"), 0);
        assertEquals(0, loans.settle(trade("Trade completed with Bia!", " + 1x Enchanted Diamond")).size());
    }

    @Test
    void tellsWhoHasWhatAndForHowLong() {
        loans.add(trade("Trade completed with Bia!", " - 1x Hyperion"), 0);
        loans.add(trade("Trade completed with Bia!", " + 5M coins"), 2 * DAY);
        assertEquals("Bia está com Hyperion há 3 dias. Você deve 5M de moedas há 1 dia.", loans.story("bia", 3 * DAY));
        assertEquals("", loans.story("Leo", 3 * DAY));
        assertEquals("hoje", Loans.ago(DAY / 2));
    }

    @Test
    void canBeWrittenByHand() {
        assertTrue(loans.write("Bia Hyperion", 0));
        assertTrue(loans.write("devo Leo 5m", 0));
        assertFalse(loans.write("Bia", 0));
        assertFalse(loans.write("devo Leo", 0));
        assertEquals("[Bia Hyperion true, Leo 5M de moedas false]", loans.all().stream().map(l -> l.who + " " + l.what() + " " + l.mine).toList().toString());
    }

    @Test
    void savedAndReadBack(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("emprestimos.json");
        loans.add("Bia", "Hyperion", true, 7);
        loans.save(file);
        assertEquals("Hyperion", Loans.load(file).all().getFirst().what());
        Files.writeString(file, "[null,{\"who\":null},{\"who\":\"Leo\",\"item\":\"Terminator\",\"count\":-3}]");
        assertEquals(List.of("Leo"), Loans.load(file).all().stream().map(l -> l.who).toList());
        assertEquals(1, Loans.load(file).all().getFirst().count);
        assertTrue(Loans.load(folder.resolve("nada.json")).all().isEmpty());
    }

    private static List<String> names(List<Loan> all) { return all.stream().map(l -> l.what().replace("✪ ", "")).toList(); }
}
