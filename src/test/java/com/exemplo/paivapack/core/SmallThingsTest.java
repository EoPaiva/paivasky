package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SmallThingsTest {
    @Test void messages() {
        assertEquals(new SmallText.Damage(1_234_567, 3), SmallText.damage("Your Damage: 1,234,567 (Position #3)"));
        assertEquals(1, SmallText.damage("Your Damage: 9,000 (NEW RECORD!) (Position #1)").position());
        assertEquals(42, SmallText.zealots("Zealots Contributed: 42/100"));
        assertEquals(0, SmallText.protector("Resting"));
        assertEquals(3, SmallText.protector(" Disturbed "));
        assertEquals(5, SmallText.protector("Summoned!"));
        assertEquals(-1, SmallText.protector("Sleeping"));
        assertEquals(-1, SmallText.protector(null));
        assertEquals(7_200_000, SmallText.ubik("You earned 1,500 Motes in this match!"));
        assertEquals(5_025_000, SmallText.ubik("SPLIT! You need to wait 1h 23m 45s before you can play again."));
        assertEquals(0, SmallText.ubik("SPLIT! hello"));
        assertTrue(SmallText.cheese("CHEESE! Ana buffed you, giving you +7✯ Magic Find for 60 seconds!"));
        assertFalse(SmallText.cheese("CHEESE! You smell Cheese nearby!"));
        assertEquals("Village", SmallText.place(List.of("Late Winter 3rd", " ⏣ Village")));
        assertEquals("", SmallText.place(List.of("Purse: 3")));
        assertEquals(1_234_567, SmallText.purse(List.of("Purse: 1,234,567 (+12)")));
        assertEquals(10_000_000, SmallText.price(List.of("Seller: Ana", "Buy it now: 10,000,000 coins")));
        assertEquals(500, SmallText.nextKills(300));
        assertEquals(0, SmallText.nextKills(200_000));
    }

    @Test void theodolite() {
        SmallText.Hint h = SmallText.hint("The target is around 10 blocks below, at a 45 degrees angle!");
        assertEquals(-10, h.height());
        assertEquals(10, h.away(), 0.001);
        assertNull(SmallText.hint("The target is around here"));
    }

    @Test void tortos() {
        assertNull(SmallText.hint("[MVP] Eva: The target is around 99999999999 blocks below, at a 1.2.3 degrees angle!"));
        assertNull(SmallText.hint("The target is around 99999999999 blocks below, at a 1.2.3 degrees angle!"));
        assertTrue(ItemCompare.stats(List.of("Damage: ,", "Strength: +,,,", "Crit Chance: +1,,2")).size() <= 1);
        assertEquals(0, SmallText.purse(List.of("Purse: ,.,.")));
        assertEquals(Integer.MAX_VALUE, Digits.whole("99999999999"));
        assertEquals(0, Digits.large("99999999999999999999999"));
        assertEquals(1234, Digits.whole("1,234"));
        assertEquals(0, Digits.real("1.2.3"));
        assertEquals(0, Digits.real(null));
    }

    @Test void compare() {
        var a = ItemCompare.stats(List.of("Damage: +120 (+20)", "Strength: +50", "Crit Chance: +5%", "Ability: Leap"));
        var b = ItemCompare.stats(List.of("Damage: +150", "Strength: +50", "Intelligence: +1,100"));
        assertEquals(List.of(new ItemCompare.Change("Damage", 30, false), new ItemCompare.Change("Intelligence", 1100, false),
                new ItemCompare.Change("Crit Chance", -5, true)), ItemCompare.changes(a, b));
    }

    @Test void enchants() {
        List<String> missing = Enchants.missing("SWORD", Set.of("sharpness", "giant_killer", "syphon", "ultimate_wise"));
        assertTrue(missing.contains("looting"));
        assertFalse(missing.contains("titan_killer"), "não combina com o Giant Killer");
        assertFalse(missing.contains("life_steal"));
        assertFalse(missing.contains("ultimate"));
        assertTrue(Enchants.missing("DUNGEON SWORD", Set.of("sharpness")).contains("ultimate"));
        assertEquals(List.of(), Enchants.missing("COMPASS", Set.of("sharpness")));
    }

    @Test void safari() {
        Safari s = new Safari();
        s.chat("[VIP] Ana entered Critter Safari!");
        assertNull(s.chat("CAPTURE! You caught a Foxtrot and got 3x Foxtrot Shard!"));
        assertEquals("Macaw", s.chat("CAPTURE! You caught a Macaw and got 1x Macaw Shard!"));
        assertNull(s.chat("LOOT SHARE! You got 2x Wumpa Shard from Ana catching a Wumpa!"), "rara, mas do outro");
        s.chat("You threw a Critter Capsule at the Tepid!");
        s.chat("The Tepid escaped your Critter Capsule!");
        assertEquals(2, s.done("Forest"));
        assertEquals(1, s.done("Icy"));
        assertEquals(6, s.shards());
        assertEquals(1, s.escaped());
    }

    @Test void tps() {
        Tps t = new Tps();
        for (int i = 0; i < 10; i++) t.time(i * 20, i * 1250);
        assertEquals(16, t.value(), 0.01);
        assertEquals(800, t.silent(9 * 1250 + 2000));
    }
}
