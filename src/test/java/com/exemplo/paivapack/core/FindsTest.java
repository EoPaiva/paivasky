package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Finds.Asked;
import com.exemplo.paivapack.core.Finds.Thing;
import java.util.List;
import org.junit.jupiter.api.Test;

class FindsTest {
    private static final String WITHER = "ESSENCE_WITHER:10;ESSENCE_WITHER:20;ESSENCE_WITHER:30;ESSENCE_WITHER:40;ESSENCE_WITHER:50";

    private static String line(String id, String name, String stars) { return String.join("\t", id, name, "STONE", "0", "", "-1", "", "LEGENDARY", "", "0", "0", "", "", "", stars, ""); }

    private static final Catalog CATALOG = Catalog.fromText(String.join("\n", line("HYPERION", "Hyperion", WITHER), line("SHADOW_ASSASSIN_CHESTPLATE", "Shadow Assassin Chestplate", WITHER),
            line("CRIMSON_HELMET", "Crimson Helmet", "ESSENCE_CRIMSON:1;" + "ESSENCE_CRIMSON:2;".repeat(8) + "ESSENCE_CRIMSON:3"), line("REVENANT_VISCERA", "Revenant Viscera", ""), line("BABY_SKIN", "Baby Skin", ""), line("BABY_SKIN_2", "Baby Skin", ""),
            line("DOJO_BELT", "Black Belt", "COAL:1;COAL:2"), line("NOBODY_SELLS", "Nobody Sells", ""), line("PET_SKIN_SHEEP_NEON_BLUE", "Neon BlueSheep", "")));
    private static final Prices PRICES = Prices.parse("{\"products\":{" + product("REVENANT_VISCERA") + "," + product("ENCHANTMENT_FORTUNE_4") + "," + product("ENCHANTMENT_ULTIMATE_WISE_5") + "," + product("SHARD_GROVE") + ","
            + product("ESSENCE_WITHER") + "," + product("FACTION_RABBIT_WALKER") + "}}",
            "{\"HYPERION\":900000000,\"SHADOW_ASSASSIN_CHESTPLATE\":9000000,\"CRIMSON_HELMET\":5000000,\"BABY_SKIN\":700,\"BABY_SKIN_2\":500,\"DOJO_BELT\":10,\"PET_SKIN_SHEEP_NEON_BLUE\":10,\"DYE_PURE_WHITE\":80000000,\"MAP:126\":5,"
                    + "\"PET-ENDER_DRAGON-EPIC\":200,\"PET-ENDER_DRAGON-LEGENDARY\":500,\"PET-ENDER_DRAGON-LEGENDARY-100\":800,\"PET-GOLDEN_DRAGON-LEGENDARY\":600,\"PET-GOLDEN_DRAGON-LEGENDARY-200\":1500}",
            "{\"PET-ENDER_DRAGON-EPIC\":250}");
    private static final List<Thing> AH = Finds.auction(PRICES, CATALOG);

    private static String product(String id) { return "\"" + id + "\":{\"quick_status\":{\"sellPrice\":10,\"buyPrice\":12}}"; }

    private static Thing ah(String name) { return AH.stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow(() -> new AssertionError(name + " em " + AH)); }

    @Test
    void theBazaarNamesAreTheOnesTheGameShows() {
        List<String> names = Finds.bazaar(PRICES, CATALOG).stream().map(Thing::name).toList();
        for (String name : List.of("Revenant Viscera", "Fortune IV", "Ultimate Wise V", "Wither Essence", "Walker")) assertTrue(names.contains(name), name + " em " + names);
        assertTrue(names.contains("Grove Shard") || names.contains("Grove"), names.toString());
        assertEquals(6, names.size());
    }

    @Test
    void theAuctionHasWhatIsSoldThereOncePerName() {
        List<String> names = AH.stream().map(Thing::name).toList();
        assertEquals(List.of(), List.of("Revenant Viscera", "Nobody Sells", "Map:126").stream().filter(names::contains).toList());
        assertEquals(1, names.stream().filter("Baby Skin"::equals).count());
        assertEquals("BABY_SKIN_2", ah("Baby Skin").id()); // o mais barato dos dois
        assertEquals("DYE_PURE_WHITE", ah("Pure White Dye").id());
        assertEquals(1, names.stream().filter("Ender Dragon"::equals).count());
        assertTrue(names.contains("Neon Blue Sheep"), names.toString());
    }

    @Test
    void onlyPetsHaveLevelsAndOnlyWhatTakesEssenceHasStars() {
        assertEquals(100, ah("Ender Dragon").level());
        assertEquals(200, ah("Golden Dragon").level());
        assertEquals(0, ah("Hyperion").level());
        assertEquals(10, ah("Hyperion").stars());
        assertEquals(5, ah("Crimson Helmet").stars()); // as outras só mudam de cor, e a busca não vê cor
        assertEquals(0, ah("Black Belt").stars());
        assertEquals(0, ah("Ender Dragon").stars());
    }

    @Test
    void levelAndStarsAreWrittenAsInTheItemName() {
        assertEquals("[Lvl 100] Ender Dragon", Finds.write(ah("Ender Dragon"), 100, 7));
        assertEquals("[Lvl 87] Ender Dragon", Finds.write(ah("Ender Dragon"), 87, 0));
        assertEquals("[Lvl 100] Ender Dragon", Finds.write(ah("Ender Dragon"), 200, 0)); // esse pet para no 100
        assertEquals("[Lvl 200] Golden Dragon", Finds.write(ah("Golden Dragon"), 200, 0));
        assertEquals("] Ender Dragon", Finds.write(ah("Ender Dragon"), 0, 0));
        assertEquals("Hyperion ✪✪✪", Finds.write(ah("Hyperion"), 100, 3));
        assertEquals("Hyperion ✪✪✪✪✪", Finds.write(ah("Hyperion"), 0, 5));
        assertEquals("Hyperion ✪✪✪✪✪➋", Finds.write(ah("Hyperion"), 0, 7));
        assertEquals("Crimson Helmet ✪✪✪✪✪", Finds.write(ah("Crimson Helmet"), 0, 9));
    }

    @Test
    void whatWasWrittenCanBeReadBack() {
        assertEquals(new Asked("Ender Dragon", 100, 0), Finds.read("[Lvl 100] Ender Dragon"));
        assertEquals(new Asked("Hyperion", 0, 7), Finds.read("Hyperion ✪✪✪✪✪➋"));
        assertEquals(new Asked("Hyperion", 0, 3), Finds.read("Hyperion ✪✪✪"));
        assertEquals(new Asked("Aspect of the Dragons", 0, 0), Finds.read("Aspect of the Dragons"));
    }

    @Test
    void aNameOutOfTheListKeepsWhatWasAsked() {
        assertEquals("[Lvl 100] new dragon", Finds.write(Finds.read("new dragon lvl 100")));
        assertEquals("new sword ✪✪✪✪✪➊", Finds.write(Finds.read("new sword 6*")));
        assertEquals("new sword", Finds.write(Finds.read(" new sword ")));
    }

    @Test
    void levelAndStarsCanBeTyped() {
        assertEquals(new Asked("ender dragon", 100, 0), Finds.read("ender dragon lvl 100"));
        assertEquals(new Asked("ender dragon", 90, 0), Finds.read("lvl90 ender dragon"));
        assertEquals(new Asked("tiger", 80, 0), Finds.read("tiger nível 80"));
        assertEquals(new Asked("hyperion", 0, 5), Finds.read("hyperion 5*"));
        assertEquals(new Asked("hyperion", 0, 10), Finds.read("hyperion 10 estrelas"));
        assertEquals(new Asked("hyperion", 0, 1), Finds.read("hyperion 1 star"));
        assertEquals(new Asked("perfect helmet - tier 5", 0, 0), Finds.read("perfect helmet - tier 5"));
        assertEquals(new Asked("starred bonzo", 0, 0), Finds.read("starred bonzo"));
        assertEquals(new Asked("lvl", 0, 0), Finds.read("lvl")); // ainda escrevendo
        assertEquals(new Asked("hyperion 11*", 0, 0), Finds.read("hyperion 11*"));
    }

    @Test
    void theSignGetsTwoLinesThatFit() {
        assertArrayEquals(new String[] {"[Lvl 100] Ender", "Dragon"}, Finds.lines("[Lvl 100] Ender Dragon"));
        assertArrayEquals(new String[] {"Hyperion", "✪✪✪✪✪➎"}, Finds.lines("Hyperion ✪✪✪✪✪➎")); // 15 letras cabem, mas as estrelas ficam inteiras na própria linha
        assertArrayEquals(new String[] {"Revenant", "Viscera"}, Finds.lines("Revenant Viscera"));
        for (String text : List.of("Turing Sugar Cane Cutter Mk. III", "[Lvl 100] Tyrannosaurus", "Shadow Assassin Chestplate ✪✪✪✪✪➎", "\"Fragranced\" Brown Mushroom \"Paste\"")) {
            String[] two = Finds.lines(text);
            assertTrue(two[0].length() <= 15 && two[1].length() <= 15, String.join("|", two));
            assertTrue(text.contains((two[0] + " " + two[1]).strip()), "não é um pedaço do nome: " + String.join("|", two));
        }
    }

    @Test
    void aLongNameLosesItsStartAndNeverTheStars() { assertArrayEquals(new String[] {"ssin Chestplate", "✪✪✪✪✪➎"}, Finds.lines("Shadow Assassin Chestplate ✪✪✪✪✪➎")); }

    @Test
    void aPetPickedWithoutALevelAsksOnlyForPets() {
        assertEquals("] Ender Dragon", Finds.write(ah("Ender Dragon"), 0, 0));
        assertEquals(new Asked("Ender Dragon", 0, 0), Finds.read("] Ender Dragon"));
        assertEquals("Hyperion", Finds.write(ah("Hyperion"), 0, 0));
    }

    @Test
    void whatWasTypedSearchesEverythingUntilALevelIsChosen() {
        assertEquals("ender dragon", Finds.write(Finds.read("ender dragon"))); // "rock" também acha o que não é o pet Rock
        assertEquals("\"Null Ovoid\"", Finds.sent("Null Ovoid")); // o servidor recusa uma placa que começa com "null"
        assertEquals("ender dragon", Finds.sent(" ender dragon "));
    }

    private static Finds.Cost cost(String name, int level) { return Finds.cost(PRICES::buy, PRICES::average, ah(name), level); }

    @Test
    void thePriceFollowsTheLevel() {
        assertEquals(200, cost("Ender Dragon", 0).lowest());
        assertEquals(800, cost("Ender Dragon", 100).lowest());
        assertEquals(800, cost("Ender Dragon", 200).lowest()); // esse pet para no 100
        assertEquals(1500, cost("Golden Dragon", 200).lowest());
        assertEquals(900_000_000, cost("Hyperion", 100).lowest());
        assertTrue(cost("Ender Dragon", 100).exact() && cost("Ender Dragon", 0).exact() && cost("Ender Dragon", 1).exact());
    }

    @Test
    void aLevelWithoutAPriceOfItsOwnShowsWhereThePetStarts() {
        assertEquals(new Finds.Cost(200, 0, false), cost("Ender Dragon", 50));
        assertEquals(new Finds.Cost(600, 0, false), cost("Golden Dragon", 100)); // a lista só tem o 200 dele
    }

    @Test
    void theAverageIsOfTheSameRarityAsTheLowestPrice() {
        assertEquals(250, cost("Ender Dragon", 0).average()); // as duas do Epic
        Prices legendary = Prices.parse("{\"products\":{}}", "{\"PET-TIGER-EPIC\":260,\"PET-TIGER-LEGENDARY\":790}", "{\"PET-TIGER-LEGENDARY\":805}");
        Finds.Cost tiger = Finds.cost(legendary::buy, legendary::average, new Thing("PET-TIGER", "Tiger", 100, 0), 0);
        assertEquals(260, tiger.lowest());
        assertEquals(0, tiger.average()); // a do Legendary ao lado do preço do Epic pareceria uma barganha
    }

    @Test
    void aPetShowsThePriceOfEachRarity() {
        assertEquals("Legendary 500, Epic 200", Finds.tiers(PRICES::buy, ah("Ender Dragon"), 0, 3));
        assertEquals("Legendary 800", Finds.tiers(PRICES::buy, ah("Ender Dragon"), 100, 3));
        assertEquals("Legendary 500", Finds.tiers(PRICES::buy, ah("Ender Dragon"), 0, 1));
    }

    @Test
    void theFirstResultIsTheOneMeant() {
        Finder<Thing> ah = Finds.finder(AH);
        assertEquals("Ender Dragon", ah.search("ender dragon").getFirst().name());
        assertEquals("Hyperion", ah.search("hyperoin").getFirst().name());
        Finder<Thing> bz = Finds.finder(Finds.bazaar(PRICES, CATALOG));
        assertEquals("Fortune IV", bz.search("fortune 4").getFirst().name());
        assertEquals("Ultimate Wise V", bz.search("ult wise").getFirst().name());
        assertEquals("Revenant Viscera", bz.search("viscera").getFirst().name());
        assertEquals(List.of(), bz.search("on")); // no menu do mod "on" filtra as ligadas; aqui é só uma palavra
    }

    @Test
    void theLevelsOfABookComeInOrder() {
        List<Thing> books = java.util.stream.Stream.of(5, 1, 4, 3, 2).map(n -> new Thing("ENCHANTMENT_ULTIMATE_WISE_" + n, "Ultimate Wise " + Roman.write(n), 0, 0)).toList();
        assertEquals(List.of("Ultimate Wise I", "Ultimate Wise II", "Ultimate Wise III", "Ultimate Wise IV", "Ultimate Wise V"), Finds.finder(books).search("wise").stream().map(Thing::name).toList());
        assertEquals("Ultimate Wise IV", Finds.finder(books).search("ultimate wise iv").getFirst().name());
    }

    @Test
    void askingForStarsOrALevelPutsWhatHasThemFirst() {
        List<Thing> all = List.of(new Thing("A", "Dragon Head", 0, 0), new Thing("B", "Young Dragon Boots", 0, 10), new Thing("C", "Golden Dragon", 200, 0));
        Finder<Thing> in = Finds.finder(all);
        assertEquals("Dragon Head", Finds.search(in, "dragon", 0, 0).getFirst().name());
        assertEquals("Golden Dragon", Finds.search(in, "dragon", 100, 0).getFirst().name());
        assertEquals("Young Dragon Boots", Finds.search(in, "dragon", 0, 5).getFirst().name());
        assertEquals(3, Finds.search(in, "dragon", 0, 5).size());
    }

    @Test
    void initialsFindLongNames() {
        List<Thing> one = List.of(new Thing("ASPECT_OF_THE_DRAGON", "Aspect of the Dragons", 0, 0), new Thing("X", "Aotearoa", 0, 0));
        assertEquals("Aspect of the Dragons", Finds.finder(one).search("aotd").getFirst().name());
    }

    @Test
    void theSearchSignIsKnownInBothPlaces() {
        assertEquals(SignKind.SEARCH, SignKind.of("^^^^^^^^^^^^^^^", "Enter query"));
        assertEquals(SignKind.SEARCH, SignKind.of("Enter query", ""));
        assertEquals(SignKind.AMOUNT, SignKind.of("Enter amount", "to order"));
    }
}
