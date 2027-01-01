package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TrophyBookTest {
    private static FishingText.Trophy fish(String name, String tier, int n) { return new FishingText.Trophy(name, tier, n, false); }

    @Test void everyFishAndFrog() {
        assertEquals(18, TrophyBook.all(false).size());
        assertEquals(12, TrophyBook.all(true).size());
        assertEquals("Lavahorse", TrophyBook.find("Lava Horse").name());
        assertEquals("Obfuscated 1", TrophyBook.find("Obfuscated-1").name());
        assertNull(TrophyBook.find("Squid"));
        for (boolean frog : new boolean[] {false, true}) for (TrophyBook.Fish f : TrophyBook.all(frog)) assertFalse(f.portuguese().isBlank() || f.english().isBlank(), f.name());
    }

    @Test void theTwoSpellingsAreOneFish() {
        Notebook book = new Notebook();
        FishingText.pity(book, fish("Lava Horse", "BRONZE", 1));
        FishingText.pity(book, fish("Lavahorse", "SILVER", 2));
        assertArrayEquals(new long[] {1, 2, 0, 0}, TrophyBook.counts(book, TrophyBook.find("Lavahorse")));
        assertEquals(3, book.get("pity.GOLD.Lavahorse"));
    }

    @Test void whatWasSavedWithTheOldSpellingIsKept() {
        Notebook book = new Notebook();
        book.set("pity.GOLD.Lava Horse", 40);
        book.set("trophy.BRONZE.Lava Horse", 30);
        TrophyBook.tidy(book);
        assertEquals(40, book.get("pity.GOLD.Lavahorse"));
        assertEquals(30, book.get("trophy.BRONZE.Lavahorse"));
        assertFalse(book.has("pity.GOLD.Lava Horse"));
    }

    @Test void theMenuKnowsBetter() {
        Notebook book = new Notebook();
        FishingText.sync(book, "Karate Fish", List.of("Bronze ✔ (1,204)", "Silver ✔ (31)", "Gold ✔", "Diamond ✖"));
        assertArrayEquals(new long[] {1204, 31, 1, 0}, TrophyBook.counts(book, TrophyBook.find("Karate Fish")));
        FishingText.sync(book, "Diamond Sword", List.of("Bronze ✔ (3)", "Progress to GOLD: 37/100"));
        assertTrue(book.under("trophy.BRONZE.Diamond").isEmpty());
        assertFalse(book.has("pity.GOLD.Diamond Sword"));
    }

    @Test void howFarTheNextOneIs() {
        Notebook book = new Notebook();
        TrophyBook.Fish vanille = TrophyBook.find("Vanille");
        FishingText.pity(book, fish("Vanille", "BRONZE", 63));
        assertEquals(new TrophyBook.Pity("GOLD", 63, 100), TrophyBook.next(book, vanille));
        FishingText.pity(book, fish("Vanille", "GOLD", 1));
        assertEquals(new TrophyBook.Pity("DIAMOND", 64, 600), TrophyBook.next(book, vanille), "com o ouro na mão, o que falta é o diamante");
        FishingText.pity(book, fish("Vanille", "DIAMOND", 1));
        assertNull(TrophyBook.next(book, vanille));
        assertEquals(new TrophyBook.Pity("GOLD", 0, 50), TrophyBook.next(book, TrophyBook.find("Puddle Jumper")), "alguns sapos pedem metade");
        assertEquals(List.of("Exploding Frog", "Puddle Jumper"), TrophyBook.all(true).stream().filter(f -> f.gold() == 50 && f.diamond() == 300).map(TrophyBook.Fish::name).toList());
        assertTrue(TrophyBook.all(false).stream().allMatch(f -> f.gold() == 100 && f.diamond() == 600));
    }

    @Test void whatIsMissing() {
        Notebook book = new Notebook();
        for (TrophyBook.Fish f : TrophyBook.all(false)) if (!f.name().equals("Golden Fish")) book.set("trophy.GOLD." + f.name(), 1);
        assertEquals(List.of("Golden Fish"), TrophyBook.missing(book, false, "GOLD").stream().map(TrophyBook.Fish::name).toList());
        assertEquals(18, TrophyBook.missing(book, false, "DIAMOND").size());
        assertEquals(18, TrophyBook.missing(book, false, "BRONZE").size(), "ter ouro não dá o bronze");
    }

    @Test void filletsInAnySpelling() {
        assertEquals(20, FishingText.fillets("Lavahorse GOLD"));
        assertEquals(20, FishingText.fillets("Lava Horse GOLD"));
        assertEquals(32, FishingText.fillets("Obfuscated-1 GOLD"));
    }
}
