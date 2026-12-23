package com.exemplo.paivasky.servidor;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Tree;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ShapeTest {
    private static Tree m;

    @BeforeAll static void read() throws IOException, Answer {
        List<Save> all = new ArrayList<>();
        Save.read(new StringReader(Invented.profiles()), Invented.PLAYER, all::add);
        Save s = all.get(1);
        m = new Tree(new Gson().toJsonTree(new Shape(new Tables(Path.of("servidor/dados/tabelas.json"))).member(s, Invented.PLAYER, new Bags(s.member))));
    }

    private static Tree good(String key) { return m.list("goods").stream().filter(g -> g.text("k").equals(key)).findFirst().orElse(Tree.NOTHING); }

    private static Tree pet(String type) { return m.list("pets").stream().filter(p -> p.text("type").equals(type)).findFirst().orElseThrow(); }

    @Test void skillsStopAtWhatThePlayerUnlocked() {
        assertEquals(54, m.whole("stats.skills.levels.farming.level"));
        assertEquals(50, m.whole("stats.skills.levels.taming.maxLevel"));
        assertEquals(1, m.whole("stats.skills.levels.mining.level"));
        assertEquals(50, m.whole("stats.skills.levels.mining.xpCurrent"));
        // Runecrafting não entra na média: (54 + 1) / 10
        assertEquals(5.5, m.number("stats.skills.average"), 1e-9);
    }

    @Test void slayersAndDungeons() {
        assertEquals(4, m.whole("stats.slayer.bosses.zombie.level"));
        assertEquals(2, m.whole("stats.slayer.bosses.zombie.bossKills.5"));
        assertFalse(m.at("stats.slayer.bosses.wolf").exists());
        assertEquals(2, m.whole("stats.dungeons.catacombsLevel"));
        assertEquals(60, m.whole("stats.dungeons.floors.7.completions"));
        assertFalse(m.at("stats.dungeons.floors.total").exists());
        assertEquals(100, m.whole("collectionSummary.bosses.catacombs_7.amount"), "o Master Mode conta em dobro");
    }

    @Test void theCoopAddsUp() {
        assertEquals(60, m.whole("collections.WHEAT"));
        assertEquals(5, m.whole("collectionTiers.WHEAT"), "1100 trigos somados");
        assertEquals(4, m.whole("minionSummary.uniqueTiersCrafted"));
        assertEquals(5 + 3, m.whole("minionSummary.currentSlots"));
    }

    @Test void theChosenSkillTree() {
        assertEquals("maniac_miner", m.text("stats.mining.selectedPickaxeAbility"));
        assertEquals(600, m.whole("stats.mining.powder.mithril.available"));
        assertEquals(5, m.whole("stats.mining.nodes.mole"));
        assertTrue(m.at("stats.mining.nodeToggles.mole").exists());
        assertFalse(m.yes("stats.mining.nodeToggles.mole"));
        assertEquals(3, m.whole("stats.mining.peakOfTheMountainLevel"));
        assertEquals(380, m.whole("stats.foraging.whispers.forest.available"));
        assertFalse(m.at("stats.foraging.whispers.desert").exists());
    }

    @Test void petsGrowByRarity() {
        assertEquals(2, pet("SHEEP").whole("level"));
        assertTrue(pet("SHEEP").yes("active"));
        Tree bee = pet("BEE");
        assertEquals(100, bee.whole("level"));
        assertEquals("LEGENDARY", bee.text("tier"));
        assertEquals("PET-BEE-EPIC", bee.text("price"), "o preço é o da raridade de verdade");
        assertEquals(200, pet("GOLDEN_DRAGON").whole("level"));
    }

    @Test void whatHasAPrice() {
        Tree sword = good("HYPERION");
        assertEquals(15, sword.whole("c.hot_potato_count"));
        assertEquals(7, sword.whole("e.sharpness"));
        assertEquals("[\"IMPLOSION_SCROLL\",\"PERFECT_SAPPHIRE_GEM\"]", sword.at("x").json().toString());
        assertEquals(96, good("ENCHANTED_DIAMOND").whole("n"));
        assertTrue(good("SKYBLOCK_MENU").yes("b"));
        assertTrue(good("PET_SKIN_SHEEP").yes("z") && !sword.yes("z"), "o que é só enfeite vem marcado");
        assertEquals("[\"SPEED_TALISMAN\"]", m.at("stats.accessories.owned").json().toString());
        assertEquals(List.of("inventory", "armor", "accessories", "backpack_3", "backpack_11", "equipment_sets"), m.list("inventories").stream().map(i -> i.text("id")).toList());
    }

    @Test void theRest() {
        assertEquals("SILVER_HUNTER", m.text("stats.fishing.trophyRank"));
        assertEquals("A", m.text("stats.crimsonIsle.dojoTests.mob_kb.rank"));
        assertEquals(7, m.whole("stats.crimsonIsle.kuudraHighestWaves.none"));
        assertEquals(2, m.whole("jacob.earnedMedals.gold"));
        assertEquals(3, m.whole("jacob.participations"));
        assertEquals(2, m.whole("stats.mining.commissionMilestone"));
        assertEquals(2, m.number("stats.bestiary.milestone"), "o marco já resgatado é o mínimo");
        assertEquals(1, m.whole("stats.harpQuest.songs.hymn_joy.perfectCompletions"));
        assertEquals("zombie", m.list("stats.playerStats.derivations.topKills").getFirst().text("mobId"));
        assertTrue(m.yes("chocolateFactory.unlockedZorro"));
    }

    @Test void anEmptyPlayerDoesNotBreak() throws Exception {
        Save s = new Save();
        s.member = Tree.parse("{}");
        Shape shape = new Shape(new Tables(Path.of("servidor/dados/tabelas.json")));
        assertFalse(new Tree(new Gson().toJsonTree(shape.member(s, Invented.PLAYER, new Bags(s.member)))).yes("api.inventories"));
        assertEquals(Map.of(), shape.museum(Tree.NOTHING, Invented.PLAYER));
        assertEquals(1, shape.garden(Tree.NOTHING).get("gardenLevel"), "todo Garden começa no nível 1");
    }

    @Test void aBrokenOrHugeBagIsJustEmpty() {
        assertEquals(Map.of(), Nbt.read("isto não é um inventário"));
        assertEquals(Map.of(), Nbt.read("H4sIAAAAAAAA"));
        assertEquals(Map.of(), Nbt.read(Invented.pack(Map.of("x", new byte[20 << 20]))), "aberto, ele passaria de 16 MB");
        Map<String, Object> deep = Map.of();
        for (int i = 0; i < 100; i++) deep = Map.of("a", deep);
        assertEquals(Map.of(), Nbt.read(Invented.pack(deep)));
    }
}
