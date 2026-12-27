package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.PlayerPages.Block;
import com.exemplo.paivapack.core.PlayerPages.Line;
import com.exemplo.paivapack.core.PlayerPages.Page;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlayerPagesTest {
    private static Tree all;
    private static Tree member;
    private static final Prices PRICES = Prices.parse("""
            {"products":{"ENCHANTED_DIAMOND":{"quick_status":{"sellPrice":1000,"buyPrice":1500}},"RECOMBOBULATOR_3000":{"quick_status":{"sellPrice":5000000,"buyPrice":6000000}},
             "HOT_POTATO_BOOK":{"quick_status":{"sellPrice":50000,"buyPrice":60000}},"FUMING_POTATO_BOOK":{"quick_status":{"sellPrice":1000000,"buyPrice":1200000}},
             "ESSENCE_WITHER":{"quick_status":{"sellPrice":2000,"buyPrice":3000}},"BOOSTER_COOKIE":{"quick_status":{"sellPrice":9000000,"buyPrice":10000000}}}}""", """
            {"HYPERION":500000000,"DIAMOND_NECRON_HEAD":70000000,"PET-GOLDEN_DRAGON-LEGENDARY":100000000,"PET-GOLDEN_DRAGON-LEGENDARY-100":300000000,"PET-GOLDEN_DRAGON-LEGENDARY-200":900000000,
             "PET-SCATHA-LEGENDARY":10000000,"PET-SCATHA-LEGENDARY-100":110000000,"MELON_HELMET":1000,"MELON_CHESTPLATE":2000,"MELON_LEGGINGS":3000,"MELON_BOOTS":4000,"GIANTS_SWORD":200000000,
             "TARANTULA_RING":7,"RAT_TALISMAN":80000,"BAT_ARTIFACT":900000}""");

    @BeforeAll static void read() throws IOException {
        Words.use("en", "");
        try (InputStream in = PlayerPagesTest.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json")) {
            all = Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        member = all.at("member");
    }

    @AfterAll static void portugueseAgain() { Words.use("pt", ""); }

    private static Line line(Page page, String label) {
        for (Block b : PlayerPages.of(page, member, PRICES, null)) for (Line l : b.lines()) if (l.label().equals(label)) return l;
        return fail("falta a linha " + label + " em " + page);
    }

    @Test void account() {
        PlayerAccount a = PlayerAccount.parse(all.at("account"));
        assertEquals("MVP+", a.rank() + a.plus());
        assertEquals("Mango", a.current().name());
        assertEquals("Ironman", a.saves().get(1).kind());
        assertEquals("Guilda de Exemplo", a.guild());
        assertNull(PlayerAccount.parse(Tree.parse("{\"message\":\"not found\"}")));
    }

    @Test void overview() {
        assertEquals("317", line(Page.BASIC, "SkyBlock level").value());
        assertEquals("[200] Golden Dragon", line(Page.BASIC, "Active pet").value());
        assertEquals(1, line(Page.BASIC, "Mining").part());
        assertEquals(PlayerPages.GOLD, line(Page.BASIC, "Mining").color());
        assertEquals(0.42F, line(Page.BASIC, "Combat").part(), 0.01F);
        assertEquals("9", line(Page.BASIC, "Voidgloom").value());
        assertTrue(line(Page.BASIC, "Revenant").tip().contains("Tier 5: 511"));
        assertTrue(PlayerPages.weight(member) > 8000);
    }

    @Test void theOtherPages() {
        assertEquals("402   S+ 4:48", line(Page.DUNGEON, "F7").value());
        assertEquals("88   S+ 6:29", line(Page.DUNGEON, "M7").value());
        assertEquals("18.3", line(Page.DUNGEON, "Secrets per run").value());
        assertEquals("1.2M", line(Page.COLLECTIONS, "Cocoa Beans").value());
        assertEquals("88 off", line(Page.MINING, "Professional").value());
        assertEquals("missing", line(Page.MINING, "Topaz").value().replaceAll(".* ", ""));
        assertEquals("299", line(Page.TROPHY, "Blobfish").value());
        assertEquals("25", line(Page.TROPHY, "Diamond").value());
        assertEquals("1k  S", line(Page.CRIMSON, "Test of Stamina").value());
        assertEquals("9.1k  Honored", line(Page.CRIMSON, "Mages").value());
        assertEquals("41/52", line(Page.RIFT, "Enigma Souls").value());
        assertEquals("402", line(Page.CHOCOLATE, "Unique rabbits").value());
        assertEquals("38", line(Page.GARDEN, "Nether Wart").value());
        assertEquals("240/266", line(Page.EXTRA, "Fairy Souls").value());
        assertEquals("7.1k", line(Page.SACKS, "Enchanted Ender Pearl").value());
        assertEquals("812", line(Page.FORAGING, "Fig").value());
        assertEquals("200", PlayerPages.of(Page.PETS, member, null, null).getFirst().lines().getFirst().value()); // o pet em uso vem primeiro
        assertTrue(line(Page.PETS, "Black Cat").tip().contains("Holds: Lucky Clover"));
        assertEquals("88.1k", line(Page.BESTIARY, "Ghost").value());
    }

    @Test void emptyProfileDoesNotBreak() {
        for (Page p : Page.values()) assertNotNull(PlayerPages.of(p, Tree.parse("{}"), PRICES, null), p.name());
        assertEquals(0, PlayerPages.weight(Tree.NOTHING));
    }

    @Test void bags() {
        PlayerBag bag = PlayerBag.parse(all.at("bags.inventory"));
        assertEquals("Inventory", bag.name());
        assertEquals(36, bag.size());
        assertEquals("HYPERION", bag.things().get(0).id());
        assertEquals(64, bag.things().get(9).count());
        assertEquals("Ender Chest", PlayerBag.title("ender_chest"));
        assertEquals("Backpack 3", PlayerBag.title("backpack_3"));
        assertEquals(List.of(), List.copyOf(PlayerBag.parse(Tree.parse("{}")).things().keySet()));
        assertEquals(1008, PlayerBag.parse(Tree.parse("{\"slotCount\":9000000000,\"items\":{\"999\":{\"id\":1}}}")).size());
    }

    @Test void names() {
        assertEquals("Heart of the Mountain", ItemNames.of("HEART_OF_THE_MOUNTAIN"));
        assertEquals("Nether Wart", ItemNames.of("NETHER_STALK"));
        assertEquals("0:09", PlayerPages.clock(9_000));
        assertEquals("-2k", PlayerPages.count(-2000));
    }

    @Test void wealth() {
        assertNull(Wealth.of(member, null));
        assertNull(Wealth.of(Tree.parse("{}"), PRICES));
        Wealth w = Wealth.of(member, PRICES);
        assertEquals(18_452_310 + 642_000_000 + 50_000_000, w.coins());
        assertEquals(70_000_000, w.bound(), "o que está preso ao jogador fica separado");
        Wealth.Thing sword = w.things().stream().filter(t -> t.name().startsWith("Heroic Hyperion")).findFirst().orElseThrow();
        // limpa, com o que se pôs nela, e as cinco estrelas: 3.350 de essência a 3.000 e 35 mil moedas
        assertEquals(500_000_000 + 6_000_000 + 600_000 + 6_000_000 + 3_350 * 3_000 + 35_000, sword.coins());
        assertEquals(900_000_000, w.things().getFirst().coins(), "o dragão no nível 200");
        assertEquals("pets", w.places().keySet().iterator().next());
        // O que é empilhado vale o preço de venda, no inventário e nos sacos
        assertEquals(64_000, w.things().stream().filter(t -> t.name().equals("Enchanted Diamond x64")).findFirst().orElseThrow().coins());
        assertEquals(4_210_000, w.places().get("sacks"), 1e-6);
        assertEquals(PlayerPages.count(w.all()), line(Page.BASIC, "Net worth").value());
        assertTrue(line(Page.BASIC, "Net worth").tip().stream().anyMatch(l -> l.contains("Booster Cookies")));
        assertEquals(PlayerPages.count(w.all()), line(Page.WEALTH, "Total").value());
    }

    @Test void onlyTheFirstBookOfAGrowingEnchantCostsMoney() {
        Prices books = Prices.parse("{\"products\":{\"ENCHANTMENT_CHAMPION_1\":{\"quick_status\":{\"sellPrice\":4000000,\"buyPrice\":5000000}},\"ENCHANTMENT_SHARPNESS_5\":{\"quick_status\":{\"sellPrice\":9,\"buyPrice\":10}}}}", "{}");
        assertEquals(5_000_000 + 40, ItemValue.sum(ItemValue.parts("ESPADA", n -> 0, java.util.Map.of("champion", 10, "sharpness", 7), List.of(), books)));
        assertEquals(0, ItemValue.sum(ItemValue.parts("ESPADA", n -> 0, java.util.Map.of("sharpness", 100), List.of(), books)), "um item de administrador não vale trilhões");
    }

    @Test void cosmeticsStayOutOfTheTotal() {
        Prices prices = Prices.parse("{\"products\":{}}", "{\"PET-ROCK-LEGENDARY\":20,\"PET_SKIN_ROCK_LAUGH\":9000,\"PET_SKIN_SHEEP\":500,\"HEGEMONY_ARTIFACT\":7}");
        Wealth w = Wealth.of(Tree.parse("{\"pets\":[{\"type\":\"ROCK\",\"price\":\"PET-ROCK-LEGENDARY\",\"level\":1,\"skin\":\"ROCK_LAUGH\"}],\"goods\":[{\"p\":\"inventory\",\"k\":\"PET_SKIN_SHEEP\",\"n\":2,\"z\":true},"
                + "{\"p\":\"accessories\",\"k\":\"HEGEMONY_ARTIFACT\",\"t\":\"§f§k\u269a §6Hegemony Artifact\"}]}"), prices);
        assertEquals(27, w.all());
        assertEquals(10_000, w.looks());
        assertEquals("Hegemony Artifact", w.things().getLast().name());
    }

    @Test void petPricesFollowTheLevel() {
        String key = "PET-GOLDEN_DRAGON-LEGENDARY";
        assertEquals(100_000_000, Wealth.pet(key, 0, 25e6, 1, PRICES));
        assertEquals(200_000_000, Wealth.pet(key, 12.5e6, 25e6, 80, PRICES));
        assertEquals(300_000_000, Wealth.pet(key, 25e6, 25e6, 100, PRICES));
        assertEquals(110_000_000, Wealth.pet("PET-SCATHA-LEGENDARY", 90e6, 25e6, 100, PRICES));
        assertEquals(0, Wealth.pet("PET-NADA-COMMON", 90e6, 25e6, 100, PRICES));
    }

    @Test void whatToImprove() throws IOException {
        Catalog catalog = Catalog.parse(new java.io.StringReader("""
            {"items":[{"id":"TARANTULA_RING","name":"Tarantula Ring","tier":"LEGENDARY","category":"ACCESSORY"},{"id":"SPEED_ARTIFACT","name":"Speed Artifact","tier":"RARE","category":"ACCESSORY"},
             {"id":"RAT_TALISMAN","name":"Rat Talisman","tier":"RARE","category":"ACCESSORY"},{"id":"BAT_ARTIFACT","name":"Bat Artifact","tier":"EPIC","category":"ACCESSORY"}]}"""));
        List<Block> all = Improve.of(member, PRICES, catalog);
        assertEquals(List.of("Rat Talisman", "Bat Artifact"), all.getFirst().lines().stream().map(Line::label).toList());
        assertEquals("80k", all.getFirst().lines().getFirst().value());
        assertEquals("ahs Rat Talisman", all.getFirst().lines().getFirst().command());
        List<Line> worn = all.get(1).lines();
        // O peitoral tem 6 dos 10 livros e a cabeça, nenhum
        assertEquals(new Line("14x Hot Potato Book", "840k", -1, PlayerPages.WHITE, List.of("Ancient Storm's Chestplate: 240k", "Diamond Necron Head: 600k")), worn.getFirst());
        assertEquals(java.util.Set.of("14x Hot Potato Book", "15x Fuming Potato Book", "3x Recombobulator 3000"), worn.stream().map(Line::label).collect(java.util.stream.Collectors.toSet()));
        assertTrue(worn.stream().anyMatch(l -> l.tip().contains("Molten Necklace: 6M")), "no equipamento só cabe o Recombobulator");
        // Só o artefato ainda não foi recombobulado: de RARE para EPIC são 4 pontos
        assertEquals("1 accessory, +4 AP", all.get(2).lines().getFirst().label());
        List<Line> gifts = Improve.donations(member, PRICES, catalog, 9);
        assertEquals("Melon, 4 pieces", gifts.getFirst().label());
        assertEquals("10k", gifts.getFirst().value(), "o conjunto soma as quatro peças");
        assertEquals("", gifts.getFirst().command(), "um conjunto não cabe em uma busca só");
        assertEquals("", line(Page.MUSEUM, "Donated").command());
        assertEquals(2, gifts.size(), "sem preço, fica de fora");
        assertEquals("400/647", line(Page.MUSEUM, "Donated").value());
        assertTrue(Improve.of(member, null, catalog).stream().allMatch(b -> b.title().startsWith("Close")));
    }

    @Test void sideBySide() {
        Tree other = Tree.parse("{\"skyblockXp\":40000,\"stats\":{\"skills\":{\"levels\":{\"mining\":{\"level\":60}}},\"dungeons\":{\"catacombsLevel\":10}}}");
        List<PlayerCompare.Group> all = PlayerCompare.of(member, other, PRICES);
        PlayerCompare.Row level = all.getFirst().rows().getFirst();
        assertEquals(new PlayerCompare.Row("SkyBlock level", "317", "400", 1), level);
        List<PlayerCompare.Row> rows = all.stream().flatMap(g -> g.rows().stream()).toList();
        assertEquals(0, rows.stream().filter(r -> r.label().equals("Mining")).findFirst().orElseThrow().winner());
        assertEquals(-1, rows.stream().filter(r -> r.label().equals("Catacombs")).findFirst().orElseThrow().winner());
        assertTrue(PlayerCompare.of(Tree.NOTHING, Tree.NOTHING, null).isEmpty());
    }

    @Test void whoJoinedTheParty() {
        PartyMember who = PartyMember.joined("Party Finder > Fulano joined the dungeon group! (Mage Level 42)");
        assertEquals(new PartyMember("Fulano", "Mage"), who);
        PartyCard card = PartyCard.of(who, member, true, "5 dungeons com você.");
        assertEquals(List.of("Fulano  Mage 45  Cata 44", "Record  M7 S+ 6:29  1.2k runs", "Secrets  18.3 per run", "Power  1412 AP",
                "Has  Hyperion  Terminator", "Lacks  Gyro, Ragnarock, Spirit Pet", "You two  5 dungeons com você.", "[Profile]  [Kick]"), card.plain());
        assertEquals("[Profile]", PartyCard.of(who, member, false, "").plain().getLast());
        assertEquals(java.util.Set.of("inventory"), card.places());
        PartyCard.Bit name = card.lines().getFirst().getFirst();
        assertEquals("pv Fulano", name.command());
        assertTrue(name.tip().contains("Pet: Golden Dragon 200") && name.tip().contains("Weapon: Heroic Hyperion") && name.tip().contains("Bonzo Mask: no"), "" + name.tip());
        assertEquals("Ancient Storm's Boots", name.tip().getLast());
        assertTrue(card.lines().get(1).get(1).tip().stream().anyMatch(l -> l.startsWith("F7  S+ 4:48")), "o recorde mostra os outros andares");
        PartyMember kuudra = PartyMember.joined("Party Finder > Fulano joined the group! (Combat Level 50)");
        assertEquals("", kuudra.role());
        assertEquals(List.of("Fulano  Combat 57", "Kuudra  335 runs", "Power  1412 AP"), PartyCard.of(kuudra, member, false, "").plain().subList(0, 3));
        assertEquals(List.of("Fulano  Mage 0  Cata 0", "Dungeons  none", "Items  hidden in the player's API", "[Profile]"), PartyCard.of(who, Tree.parse("{}"), false, "").plain());
        assertNull(PartyMember.joined("Party > Fulano: Party Finder > X joined the dungeon group! (Mage Level 42)"));
    }

    @Test void theRankComesLater() {
        PlayerAccount plain = PlayerAccount.parse(Tree.parse("{\"id\":\"a\",\"name\":\"Fulano\",\"profiles\":[]}"));
        assertEquals("", plain.rank());
        assertNull(plain.uuid(), "um código estranho não pode derrubar a tela");
        assertEquals("069a79f4-44e9-4726-a5be-fca90e38aaf5", PlayerAccount.parse(Tree.parse("{\"id\":\"069a79f444e94726a5befca90e38aaf5\"}")).uuid().toString());
        PlayerAccount full = plain.with(Tree.parse("{\"newPackageRank\":\"VIP_PLUS\",\"guildMember\":{\"guild\":{\"name\":\"G\"}}}"));
        assertEquals("Fulano VIP+ G", full.name() + " " + full.rank() + full.plus() + " " + full.guild());
        Tree m = Tree.parse("{\"a\":1}");
        assertEquals(2, m.with("b", Tree.parse("2")).whole("b"));
        assertFalse(m.at("b").exists(), "o original não muda");
    }
}
