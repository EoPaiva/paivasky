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

    @BeforeAll static void read() throws IOException {
        Words.use("en", "");
        try (InputStream in = PlayerPagesTest.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json")) {
            all = Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        member = all.at("member");
    }

    @AfterAll static void portugueseAgain() { Words.use("pt", ""); }

    private static Line line(Page page, String label) {
        for (Block b : PlayerPages.of(page, member, 0)) for (Line l : b.lines()) if (l.label().equals(label)) return l;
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
        assertEquals("8.7B", line(Page.BASIC, "Net worth").value());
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
        assertEquals("200", PlayerPages.of(Page.PETS, member, 0).getFirst().lines().getFirst().value()); // o pet em uso vem primeiro
        assertTrue(line(Page.PETS, "Black Cat").tip().contains("Holds: Lucky Clover"));
        assertEquals("88.1k", line(Page.BESTIARY, "Ghost").value());
    }

    @Test void emptyProfileDoesNotBreak() {
        for (Page p : Page.values()) assertNotNull(PlayerPages.of(p, Tree.parse("{}"), 0), p.name());
        assertEquals(0, PlayerPages.weight(Tree.NOTHING));
    }

    @Test void bags() {
        PlayerBag bag = PlayerBag.parse(all.at("bags.inventory"));
        assertEquals("Inventory", bag.name());
        assertEquals(36, bag.size());
        assertEquals("HYPERION", bag.things().get(0).id());
        assertEquals(64, bag.things().get(9).count());
        assertEquals("Ender Chest", PlayerBag.title("enderChest", ""));
        assertEquals(List.of(), List.copyOf(PlayerBag.parse(Tree.parse("{}")).things().keySet()));
    }

    @Test void names() {
        assertEquals("Heart of the Mountain", ItemNames.of("HEART_OF_THE_MOUNTAIN"));
        assertEquals("Nether Wart", ItemNames.of("NETHER_STALK"));
        assertEquals("0:09", PlayerPages.clock(9_000));
        assertEquals("-2k", PlayerPages.count(-2000));
    }
}
