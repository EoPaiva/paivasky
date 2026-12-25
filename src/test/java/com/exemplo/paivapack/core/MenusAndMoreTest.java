package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MenusAndMoreTest {
    @Test
    void lêAsOrdensDoBazar() {
        var order = MenuText.order("SELL Enchanted Diamond", List.of("Worth 1.2M coins", "", "Offer amount: 1,000x", "Filled: 500/1,000 (50%)!", "", "Price per unit: 1,234.5 coins", "", "Click to claim!"));
        assertEquals(new MenuText.Order(true, 1234.5, 50, true, false), order);
        assertTrue(MenuText.order("BUY Coal", List.of("Price per unit: 3 coins", "Expired!")).expired());
        assertNull(MenuText.order("Go Back", List.of()));
    }

    @Test
    void lêLeilõesEGuias() {
        assertEquals(MenuText.Auction.SOLD, MenuText.auction(List.of("Status: Sold!")));
        assertEquals(MenuText.Auction.EXPIRED, MenuText.auction(List.of("Buyer: ", "Status: Expired!")));
        assertEquals(1_500_000, MenuText.bin(List.of("Buy it now: 1,500,000 coins")));
        assertNull(MenuText.auction(List.of("Sort")));
        assertEquals("Bloody", MenuText.stone(List.of("Power stone:", "Bloody", "Learned: Not Yet ✖")));
        assertNull(MenuText.stone(List.of("Power stone:", "Bloody", "Learned: Yes ✔")));
        assertTrue(MenuText.guide("Core ➜ Fast Travels Unlocked"));
        assertFalse(MenuText.guide("Auction House"));
        assertTrue(MenuText.left("Hub", List.of(" ✖ Not unlocked")));
        assertEquals(12_345, MenuText.meter("   RNG Meter - 12,345 Stored XP"));
        assertEquals(-1, MenuText.meter("[VIP] A: RNG Meter - 12,345 Stored XP"));
    }

    @Test
    void somaOQueEntraESai() {
        PickupLog log = new PickupLog(5000);
        log.look(Map.of("Coal", 10), 0);
        assertTrue(log.lines(0).isEmpty());
        log.look(Map.of("Coal", 14, "Stick", 1), 100);
        log.look(Map.of("Coal", 20), 200);
        assertEquals(List.of(new PickupLog.Line("Coal", 10)), log.lines(200));
        for (PickupLog.Line l : PickupLog.sack("Added items:\n  +1,200 Cobblestone (Mining Sack)\n  -5 Coal (Mining Sack)\n\nThis message")) log.add(l.name(), l.amount(), 300);
        assertEquals(Set.of(new PickupLog.Line("Coal", 5), new PickupLog.Line("Cobblestone", 1200)), Set.copyOf(log.lines(300)));
        log.rebase();
        log.look(Map.of("Diamond", 64), 400);
        assertEquals(2, log.lines(400).size());
        assertTrue(log.lines(9000).isEmpty());
    }

    @Test
    void entendeOTempoDosLembretes() {
        assertEquals(new Reminders.Asked(600_000, "pegar minions"), Reminders.read("10m pegar minions"));
        assertEquals(new Reminders.Asked(5_400_000, ""), Reminders.read("1h30m"));
        assertNull(Reminders.read("minions"));
        assertNull(Reminders.read("0m nada"));
        assertNull(Reminders.read("999d longe"));
    }

    @Test
    void limpaOPlacar() {
        var lines = BoardView.of(List.of("12/23/26 m12AB", "", "Late Winter 4th", "10:30pm ☽", "⏣ Village", "Purse: 1,234", "www.hypixel.net"));
        assertEquals(List.of(new BoardView.Line("Late Winter 4th", "10:30pm", 3), new BoardView.Line("Village", "", 4), new BoardView.Line("Purse", "1,234", 5)), lines);
    }

    @Test
    void calculaOPesoDoDragão() {
        DragonFight fight = new DragonFight();
        fight.message("☬ You placed a Summoning Eye! (3/8)");
        fight.message("☬ You placed a Summoning Eye! Brace yourselves! (8/8)");
        fight.message("☬ The Superior Dragon has spawned!");
        assertEquals("Superior", fight.dragon());
        assertFalse(fight.message("          SUPERIOR DRAGON DOWN!"));
        fight.message("     1st Damager - [MVP+] Fulano - 10,000,000");
        assertTrue(fight.message("     Your Damage: 5,000,000 (Position #3)"));
        assertEquals(150 + 200 + 50, fight.last());
    }

    @Test
    void lêOsPedidosDaCrimson() {
        assertEquals(List.of(new CrimsonText.Quest("Bladesoul", 1, false), new CrimsonText.Quest("Lavahorse", 3, true)), CrimsonText.quests(List.of("✖ Bladesoul", "✔ Lavahorse x3")));
        assertEquals("Azure Bluet", CrimsonText.wish("[NPC] Pablo: Could you bring me an Azure Bluet?").id());
        assertEquals("SULPHUR_ORE", CrimsonText.wish("[NPC] Sirih: Oink.").id());
        assertNull(CrimsonText.wish("[VIP] Pablo: Oink."));
    }

    @Test
    void achaOsAcessóriosQueFaltam() {
        List<Catalog.Entry> all = List.of(item("WOLF_TALISMAN", "COMMON"), item("WOLF_RING", "UNCOMMON"), item("SCAVENGER_TALISMAN", "COMMON"), item("LUCK_TALISMAN", "COMMON"));
        Map<String, Double> price = Map.of("WOLF_TALISMAN", 3000.0, "WOLF_RING", 50_000.0, "SCAVENGER_TALISMAN", 9000.0, "LUCK_TALISMAN", 1.0);
        var none = Accessories.missing(Set.of(), all, id -> price.getOrDefault(id, 0.0));
        assertEquals(List.of("WOLF_TALISMAN", "SCAVENGER_TALISMAN"), none.stream().map(Accessories.Missing::id).toList());
        var some = Accessories.missing(Set.of("WOLF_TALISMAN"), all, id -> price.getOrDefault(id, 0.0));
        assertEquals(List.of("SCAVENGER_TALISMAN", "WOLF_RING"), some.stream().map(Accessories.Missing::id).toList());
        assertEquals(2, some.getLast().power());
        assertTrue(Accessories.missing(Set.of("WOLF_RING", "SCAVENGER_TALISMAN"), all, id -> price.getOrDefault(id, 0.0)).isEmpty());
        assertTrue(Accessories.family("HASTE_TALISMAN", "HASTE_ARTIFACT") && Accessories.family("WOLF_TALISMAN", "WOLF_ARTIFACT") && Accessories.family("PERSONAL_FARMING_COMPACTOR_4000", "PERSONAL_FARMING_COMPACTOR_7000"));
        assertFalse(Accessories.family("HASTE_TALISMAN", "WOLF_ARTIFACT") || Accessories.family("HASTE_RING", "HASTE_RING") || Accessories.family("BAT_PERSON_RING", "BAT_ARTIFACT"));
        assertTrue(Accessories.missing(Set.of("WOLF_ARTIFACT"), all, id -> id.startsWith("WOLF") ? 5.0 : 0).isEmpty(), "quem tem o melhor não precisa do menor");
        assertEquals(500_000, Accessories.goal("Revenant Horror", "BEHEADED_HORROR"));
        assertEquals(200_000, Accessories.goal("Revenant Horror", "ENCHANTMENT_SMITE_6"));
    }

    @Test
    void lêAsLutas() {
        assertEquals(3, FightText.milestone("Tank Milestone ❸: You have tanked and dealt 180,000 Total Damage so far! 0m41s"));
        assertEquals(0, FightText.milestone("[VIP] A: Tank Milestone ❸: You have dealt 1 damage so far! 1s"));
        assertEquals(19_000, FightText.arachne("☄ Fulano placed an Arachne's Calling! Something is awakening! (4/4)"));
        assertEquals(0, FightText.arachne("☄ Fulano placed an Arachne's Calling! Something is awakening! (3/4)"));
        assertEquals(-1, FightText.arachne("☄ Fulano placed an Arachne Crystal! Something is awakening!"));
        assertEquals(1_012, FightText.ghosts("Ghost 12: 1,012/2,500"));
        assertEquals(new FightText.Drop("Volta", 212), FightText.drop("RARE DROP! Volta (+212% ✯ Magic Find)"));
        assertEquals(1_000_000, FightText.mist("The ghost's death materialized 1,000,000 coins from the mists!"));
        assertEquals(new FightText.Step("Fulano", "terminal", 3, 7), FightText.step("Fulano activated a terminal! (3/7)"));
        assertArrayEquals(new String[] {"Power", "19"}, FightText.blessing("Blessing of Power XIX"));
        assertTrue(MenuText.full("Stored: 20,160/20k"));
        assertFalse(MenuText.full("Stored: 12/20k"));
    }

    @Test void craftedOnlyAccessories() {
        List<Catalog.Entry> all = List.of(crafted("SPIKED_TALISMAN", "COMMON"), crafted("SPIKED_RING", "UNCOMMON"), crafted("WOLF_RING", "UNCOMMON"), item("QUEST_TALISMAN", "COMMON"));
        java.util.function.ToDoubleFunction<String> price = id -> id.equals("WOLF_RING") ? 5 : 0;
        var priced = Accessories.missing(Set.of(), all, price);
        assertEquals(List.of("SPIKED_TALISMAN"), Accessories.crafts(Set.of(), all, price, priced).stream().map(Accessories.Missing::id).toList());
        assertEquals(List.of("SPIKED_RING"), Accessories.crafts(Set.of("SPIKED_TALISMAN"), all, price, priced).stream().map(Accessories.Missing::id).toList());
    }

    private static Catalog.Entry crafted(String id, String tier) { return new Catalog.Entry(id, id, "SKULL_ITEM", 3, "", -1, false, tier, "ACCESSORY", 0, 0, "", "", true, "", ""); }

    private static Catalog.Entry item(String id, String tier) { return new Catalog.Entry(id, id, "SKULL_ITEM", 3, "", -1, false, tier, "ACCESSORY", 0, 0, "", "", false, "", ""); }
}
