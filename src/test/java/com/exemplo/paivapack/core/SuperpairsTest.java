package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Superpairs.Book;
import com.exemplo.paivapack.core.Superpairs.Report;
import com.exemplo.paivapack.core.Superpairs.Rules;
import com.exemplo.paivapack.core.Superpairs.View;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SuperpairsTest {
    private static final Rules RULES = rules();
    private final Superpairs table = new Superpairs(RULES);
    private final Book book = new Book();
    private long now = 1_000_000;

    private static Rules rules() {
        try (var in = SuperpairsTest.class.getResourceAsStream("/assets/paivapack/dados/superpairs.txt")) {
            return Rules.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> summary(String stake, long stakes, long pairs, String... prizes) {
        List<String> lore = new ArrayList<>(List.of("Experiment over", "", "Stakes: " + stake, "", "Clicks used: 20", "Pairs found: 4", "", "Rewards:",
                " +" + String.format(java.util.Locale.US, "%,d", stakes) + " Enchanting Exp (Stakes)", " +" + String.format(java.util.Locale.US, "%,d", pairs) + " Enchanting Exp (Pairs)"));
        for (String p : prizes) lore.add(" + " + p);
        lore.add("");
        lore.add("Click to claim rewards!");
        return lore;
    }

    private void play(String stake, long xp, Set<String> seen, String... prizes) {
        now += 3_600_000;
        table.board(book, stake, Map.of(9, "Growth VI"), seen, now);
        table.result(book, summary(stake, xp - 20_000, 20_000, prizes), now += 60_000);
        table.chat(book, "You claimed the Superpairs rewards!", now += 2000);
        table.chat(book, " +" + xp / 1000 + "k Enchanting Exp", now += 5);
        for (String p : prizes) table.chat(book, " +" + p, now += 5);
    }

    private Report all() { return table.report(book, View.ALL); }

    /** E1. */
    @Test
    void oneRoundIsOneAttemptAndItsXpCountsOnce() {
        table.other(book); // Chronomatron
        table.other(book); // Ultrasequencer
        table.chat(book, "You claimed the Chronomatron rewards!", now);
        table.chat(book, " +90k Enchanting Exp", now + 1);
        table.bar(book, "Enchanting", 90_000, now + 2);
        for (int i = 0; i < 4; i++) table.board(book, "Metaphysical", Map.of(9, "Growth VI", 12, "Titanic Experience Bottle"), Set.of(), now += 9000);
        List<String> lore = summary("Metaphysical", 100_000, 20_000, "Growth VI");
        for (int i = 0; i < 4; i++) table.result(book, lore, now += 1000);
        table.chat(book, "You claimed the Superpairs rewards!", now += 500);
        table.chat(book, " +120k Enchanting Exp", now += 1);
        table.bar(book, "Enchanting", 120_000, now += 1);
        assertEquals(1, book.rounds.size());
        assertEquals(1, all().now().misses());
        assertEquals(120_000, all().now().xp());
        assertEquals(1, all().attempts());
    }

    /** E2. */
    @Test
    void seenIsNotObtained() {
        play("Metaphysical", 120_000, Set.of());
        play("Metaphysical", 180_000, Set.of());
        assertEquals(2, all().now().misses());
        assertEquals(300_000, all().now().xp());
        play("Metaphysical", 100_000, Set.of("Growth VII"), "Growth VI");
        Report r = all();
        assertEquals(3, r.now().misses());
        assertEquals(400_000, r.now().xp());
        assertEquals(0, r.now().unseen());
        assertEquals(0, r.now().unseenXp());
        assertNotNull(r.seen());
        assertNull(r.got());
    }

    /** E3. */
    @Test
    void theWinningRoundIsNotPartOfTheDrought() {
        play("Metaphysical", 120_000, Set.of());
        play("Supreme", 180_000, Set.of());
        play("Metaphysical", 100_000, Set.of("Growth VII"));
        play("Transcendent", 200_000, Set.of(), "Severed Hand");
        Report r = all();
        assertEquals(1, r.ends().size());
        assertEquals(3, r.ends().getFirst().misses());
        assertEquals(400_000, r.ends().getFirst().xp());
        assertFalse(r.ends().getFirst().sure());
        assertEquals(600_000, r.xp());
        assertEquals(4, r.attempts());
        assertEquals(0, r.now().misses());
        assertEquals(0, r.now().xp());
        assertEquals(3, r.mostMisses());
        assertEquals(400_000, r.mostXp());
        assertEquals(Set.of("Severed Hand"), r.got().got);
        assertEquals(r.got(), r.seen()); // receber também é ver
    }

    /** E4. */
    @Test
    void whatIsNotARoundAddsNothing() {
        play("Grand", 90_000, Set.of());
        table.bar(book, "Farming", 50_000, now + 1);
        assertEquals(0, all().now().misses());
        play("Metaphysical", 120_000, Set.of());
        table.board(book, "Metaphysical", Map.of(9, "Power VI"), Set.of(), now += 3_600_000); // caiu a conexão
        assertEquals(1, all().now().misses());
        table.other(book);
        assertEquals(1, all().now().misses());
        assertEquals(1, all().now().gaps());
        play("Metaphysical", 80_000, Set.of());
        assertEquals(2, all().now().misses());
        assertEquals(200_000, all().now().xp());
        assertEquals(1, all().now().gaps());
    }

    @Test
    void aLateConfirmationFixesTheStreakWithoutAnotherPrize() {
        play("Metaphysical", 120_000, Set.of());
        now += 3_600_000;
        table.board(book, "Metaphysical", Map.of(9, "Growth VI"), Set.of("Growth VII"), now);
        table.other(book);
        assertEquals(0, all().now().misses()); // pode ter saído: começa um trecho novo
        assertEquals(1, all().now().before());
        table.result(book, summary("Metaphysical", 100_000, 0, "Growth VII"), now += 60_000);
        table.chat(book, "You claimed the Superpairs rewards!", now += 10);
        table.chat(book, " +Growth VII", now += 10);
        assertEquals(2, book.rounds.size());
        assertEquals(1, all().ends().size());
        assertEquals(1, all().ends().getFirst().misses());
        assertEquals(0, all().now().gaps());
    }

    @Test
    void theSameBoardAfterReconnectingIsTheSameRound() {
        table.board(book, "Metaphysical", Map.of(9, "Growth VI"), Set.of(), now);
        table.board(book, "Metaphysical", Map.of(9, "Growth VI", 20, "Power VI"), Set.of(), now += 120_000);
        assertEquals(1, book.rounds.size());
        table.board(book, "Metaphysical", Map.of(9, "Cleave V"), Set.of(), now += 5000);
        assertEquals(2, book.rounds.size());
        assertTrue(book.rounds.getFirst().lost);
    }

    @Test
    void theChatAloneStillCounts() {
        table.board(book, "Supreme", Map.of(), Set.of(), now);
        table.chat(book, "You claimed the Superpairs rewards!", now += 5000);
        table.chat(book, " +149k Enchanting Exp", now += 5);
        table.chat(book, " +End Stone Idol", now += 5);
        assertEquals(149_000, book.rounds.getFirst().xp);
        assertEquals(1, all().ends().size());
        table.chat(book, " +300k Enchanting Exp", now + 60_000); // já é outra coisa
        assertEquals(149_000, book.rounds.getFirst().xp);
    }

    @Test
    void missingXpIsSaidAndTheBarFillsIt() {
        play("Metaphysical", 120_000, Set.of());
        now += 3_600_000;
        table.board(book, "Metaphysical", Map.of(), Set.of(), now);
        table.chat(book, "You claimed the Superpairs rewards!", now += 5000);
        assertEquals(2, all().now().misses());
        assertEquals(1, all().now().known());
        table.bar(book, "Enchanting", 77_000, now + 100);
        assertEquals(2, all().now().known());
        assertEquals(197_000, all().now().xp());
    }

    @Test
    void onlyAFullMeterMakesItGuaranteed() {
        assertTrue(Superpairs.meter(book, List.of("Selected Drop", "Growth VII", "", "Progress: 80%", "                    400k/500k"), now));
        assertFalse(Superpairs.meter(book, List.of("Selected Drop", "Growth VII", "", "Progress: 80%", "                    400k/500k"), now));
        play("Metaphysical", 120_000, Set.of(), "Growth VII");
        assertFalse(all().ends().getFirst().sure()); // escolhido, mas não garantido
        Superpairs.meter(book, List.of("Selected Drop", "Growth VII", "", "Progress: 100%", "500k/500k"), now);
        play("Metaphysical", 120_000, Set.of(), "Growth VII");
        assertTrue(all().ends().getLast().sure());
    }

    @Test
    void filtersAndManualResetKeepTheRecords() {
        play("Metaphysical", 120_000, Set.of());
        play("Supreme", 100_000, Set.of());
        play("Metaphysical", 100_000, Set.of(), "Severed Hand");
        play("Metaphysical", 100_000, Set.of());
        assertEquals(4, table.report(book, new View("", "Growth VII")).now().misses());
        assertEquals(1, table.report(book, new View("Supreme", "")).now().misses());
        assertEquals(2, all().ends().getFirst().misses());
        book.resets.add(now + 1);
        assertEquals(0, all().now().misses());
        assertEquals(2, all().mostMisses());
        assertEquals(now + 1, all().now().since());
        play("Metaphysical", 100_000, Set.of());
        assertEquals(1, all().now().misses());
        // O corante é de outra faixa: não acaba a seca dos ultrarraros
        play("Metaphysical", 100_000, Set.of(), "Nadeshiko Dye");
        assertEquals(2, all().now().misses());
        assertEquals(0, table.report(book, new View("", "Nadeshiko Dye")).now().misses());
    }

    @Test
    void theListIsTheOneInForce() {
        assertEquals(35, RULES.ultra().size());
        assertEquals("Severed Hand", RULES.name("Mão", "SEVERED_HAND"));
        assertNull(RULES.name("Growth VI", ""));
    }

    @Test
    void theExactXpOfTheSummaryStays() {
        play("Metaphysical", 123_456, Set.of());
        assertEquals(123_456, all().now().xp());
    }

    @Test
    void aRoundStillBeingPlayedIsNotAGap() {
        table.board(book, "Metaphysical", Map.of(9, "Growth VI"), Set.of(), now += 1000);
        assertEquals(0, all().now().gaps());
        table.other(book);
        assertEquals(1, all().now().gaps());
    }

    @Test
    void aMenuWithoutRewardsIsNotAResult() {
        table.board(book, "Metaphysical", Map.of(9, "Growth VI"), Set.of(), now += 1000);
        assertFalse(table.result(book, List.of("Stakes: Metaphysical", "", "Click to play!"), now += 1000));
        assertEquals(0, all().attempts());
    }
}
