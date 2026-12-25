package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Upgrades.Goal;
import com.exemplo.paivapack.core.Upgrades.Kind;
import com.exemplo.paivapack.core.Upgrades.Mode;
import com.exemplo.paivapack.core.Upgrades.Plan;
import com.exemplo.paivapack.core.Upgrades.State;
import com.exemplo.paivapack.core.Upgrades.Upgrade;
import com.exemplo.paivapack.core.WornItem.Stat;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;

class UpgradesTest {
    private static final List<String> SWORD = List.of("Gear Score: 615", "Damage: +260 (+20) (+676)", "Strength: +170 (+20) (+100) (+442)", "Crit Damage: +50% (+130%)", "Intelligence: +350 (+910)", "", "LEGENDARY DUNGEON SWORD");
    private static final Map<Stat, Double> STATS = Map.of(Stat.HP, 2000.0, Stat.DEF, 1000.0, Stat.STR, 500.0, Stat.CC, 100.0, Stat.CD, 400.0, Stat.INT, 1000.0);

    private static WornItem sword(Map<String, Integer> counts, Map<String, Integer> enchants, Map<String, String> gems) {
        return WornItem.of("HYPERION", "Hyperion", SWORD, "withered", counts, enchants, gems, List.of());
    }

    private static State state(WornItem weapon) { return State.of(STATS, weapon, List.of(), 500, "Bloody", Mode.OUT, 0.3); }

    private static List<Upgrade> find(WornItem item, State from, Goal goal, Map<String, Double> prices) {
        ToDoubleFunction<String> price = id -> prices.getOrDefault(id, 0.0);
        return Upgrades.all(from, List.of(item), goal, price);
    }

    private static Upgrade only(List<Upgrade> all, Kind kind) { return all.stream().filter(u -> u.kind() == kind).findFirst().orElseThrow(); }

    @Test
    void readsTheStatsMenuWithoutMixingNames() {
        Map<Stat, Double> read = WornItem.menu(List.of(" \uE010 Health 2,345", "\uE011 Health Regen 150", "\uE027 True Defense 30", "\uE008 Defense 1,012.5", "❁ Strength 512", "\uE007 Crit Damage 431%",
                "\uE02C Crit Chance 97%", "\uE003 Intelligence 1,204", "\uE002 Ability Damage 12.5%", "Click to view!"));
        assertEquals(Map.of(Stat.HP, 2345.0, Stat.DEF, 1012.5, Stat.STR, 512.0, Stat.CD, 431.0, Stat.CC, 97.0, Stat.INT, 1204.0, Stat.AD, 12.5), read);
    }

    @Test
    void readsWhatTheItemGivesOutsideAndInsideDungeons() {
        WornItem w = sword(Map.of(), Map.of(), Map.of());
        assertEquals("SWORD", w.group());
        assertEquals(4, w.rarity());
        assertEquals(260, w.stats().get(Stat.DMG));
        assertEquals(676, w.dungeon().get(Stat.DMG));
        assertEquals(442, w.dungeon().get(Stat.STR));
        assertEquals(2.6, w.boost(), 1e-9);
        // "(+20) (+100)" são batata e reforge, não o valor da dungeon
        WornItem plain = WornItem.of("X", "X", List.of("Strength: +170 (+20) (+100)", "EPIC BOOTS"), "", Map.of(), Map.of(), Map.of(), List.of());
        assertEquals(170, plain.dungeon().get(Stat.STR));
        assertEquals(1, plain.boost());
        assertEquals("ARMOR", plain.group());
    }

    @Test
    void valuesFollowTheWikiFormulas() {
        State s = state(sword(Map.of(), Map.of(), Map.of()));
        assertEquals((5 + 260) * 6.0 * 5.0, s.value(Goal.HIT), 1e-6);
        assertEquals(2000 * 11.0, s.value(Goal.LIFE), 1e-6);
        assertEquals(1 + 1000 / 100.0 * 0.3, s.value(Goal.MAGIC), 1e-9);
        assertEquals(29.97 * Math.pow(Math.log(0.0019 * 500 + 1), 1.2), Upgrades.multiplier(500), 1e-9);
    }

    @Test
    void critChanceOnlyCountsUpToOneHundred() {
        State low = State.of(Map.of(Stat.STR, 0.0, Stat.CC, 50.0, Stat.CD, 200.0), sword(Map.of(), Map.of(), Map.of()), List.of(), 0, "", Mode.OUT, 0.3);
        assertEquals(265 * 2.0, low.value(Goal.HIT), 1e-6);
        assertEquals(low.with(Map.of(Stat.CC, 50.0)).value(Goal.HIT), low.with(Map.of(Stat.CC, 90.0)).value(Goal.HIT), 1e-9);
    }

    @Test
    void potatoBooksGoInOrderAndCountWhatIsMissing() {
        WornItem w = sword(Map.of("hot_potato_count", 4), Map.of(), Map.of());
        List<Upgrade> all = find(w, state(w), Goal.HIT, Map.of("HOT_POTATO_BOOK", 100_000.0, "FUMING_POTATO_BOOK", 1_000_000.0));
        Upgrade hot = all.stream().filter(u -> u.item().equals("HOT_POTATO_BOOK")).findFirst().orElseThrow();
        Upgrade fuming = all.stream().filter(u -> u.item().equals("FUMING_POTATO_BOOK")).findFirst().orElseThrow();
        assertEquals(6, hot.times());
        assertEquals(5, fuming.times());
        assertEquals(hot.key(), fuming.after());
        State s = state(w);
        double expected = (5 + 260 + 12) * (1 + (500 + 12) / 100.0) * 5 / s.value(Goal.HIT) - 1;
        assertEquals(expected, hot.gain(s, Goal.HIT, 6), 1e-9);
    }

    @Test
    void insideDungeonsTheItemCountsMore() {
        WornItem w = sword(Map.of("hot_potato_count", 10, "upgrade_level", 5), Map.of(), Map.of());
        State in = State.of(STATS, w, List.of(w), 500, "Bloody", Mode.DUNGEON, 0.3);
        assertEquals(500 + 442 - 170, in.stat(Stat.STR), 1e-9);
        assertEquals(676, in.stat(Stat.DMG), 1e-9);
        Upgrade fuming = find(w, in, Goal.HIT, Map.of("FUMING_POTATO_BOOK", 1e6)).getFirst();
        assertEquals(2 * 2.6, fuming.gives().get(Stat.DMG), 1e-9);
    }

    @Test
    void starsCostEssenceAndCoins() {
        WornItem w = sword(Map.of("upgrade_level", 3), Map.of(), Map.of());
        State in = State.of(STATS, w, List.of(w), 500, "Bloody", Mode.DUNGEON, 0.3);
        List<Upgrade> stars = find(w, in, Goal.HIT, Map.of("ESSENCE_WITHER", 1000.0)).stream().filter(u -> u.kind() == Kind.STAR).toList();
        assertEquals(2, stars.size());
        assertEquals(900 * 1000 + 10_000, stars.get(0).cost(), 1e-6);
        assertEquals(26, stars.get(0).gives().get(Stat.DMG), 1e-9); // 10% do que o item tem fora
        assertEquals(stars.get(0).key(), stars.get(1).after());
    }

    @Test
    void masterStarsOnlyInMasterMode() {
        WornItem w = sword(Map.of("upgrade_level", 5), Map.of(), Map.of());
        Map<String, Double> prices = Map.of("FIRST_MASTER_STAR", 2e7);
        assertTrue(find(w, State.of(STATS, w, List.of(w), 500, "Bloody", Mode.DUNGEON, 0.3), Goal.HIT, prices).isEmpty());
        Upgrade star = only(find(w, State.of(STATS, w, List.of(w), 500, "Bloody", Mode.MASTER, 0.3), Goal.HIT, prices), Kind.STAR);
        assertEquals("FIRST_MASTER_STAR", star.item());
        assertEquals(13, star.gives().get(Stat.DMG), 1e-9);
    }

    @Test
    void aBetterGemReplacesTheCheaperOneInThePlan() {
        WornItem w = sword(Map.of(), Map.of(), Map.of("COMBAT_0", "FINE", "COMBAT_0_gem", "JASPER"));
        List<Upgrade> gems = find(w, state(w), Goal.HIT, Map.of("FLAWLESS_JASPER_GEM", 1e7, "PERFECT_JASPER_GEM", 4e7)).stream().filter(u -> u.kind() == Kind.GEM).toList();
        assertEquals(List.of("FLAWLESS_JASPER_GEM", "PERFECT_JASPER_GEM"), gems.stream().map(Upgrade::item).toList());
        assertEquals(1e7 + 10_000, gems.getFirst().cost(), 1e-6); // tirar a que está lá também custa
        assertTrue(gems.getFirst().gives().get(Stat.STR) > 0);
        assertEquals(gems.getFirst().group(), gems.getLast().group());
        // Com dinheiro para a melhor, o plano compra só ela
        Plan rich = Upgrades.plan(state(w), gems, Goal.HIT, 1e9);
        assertEquals(List.of("PERFECT_JASPER_GEM"), rich.steps().stream().map(p -> p.upgrade().item()).toList());
        assertEquals(4e7 + 10_000, rich.cost(), 1e-6);
        assertEquals(gems.getLast().gain(state(w), Goal.HIT, 1), rich.gain(), 1e-9);
    }

    @Test
    void enchantsUseTheTableNotAStraightLine() {
        WornItem w = sword(Map.of(), Map.of("critical", 5), Map.of());
        Upgrade six = only(find(w, state(w), Goal.HIT, Map.of("ENCHANTMENT_CRITICAL_6", 3e6)), Kind.ENCHANT);
        assertEquals(20, six.gives().get(Stat.CD), 1e-9);
        assertEquals("ENCHANTMENT_CRITICAL_6", six.item());
    }

    @Test
    void whatDoesNotHelpTheGoalStaysOut() {
        WornItem w = sword(Map.of(), Map.of(), Map.of());
        assertTrue(find(w, state(w), Goal.LIFE, Map.of("HOT_POTATO_BOOK", 1e5, "THE_ART_OF_WAR", 1e7)).isEmpty());
        assertTrue(find(w, state(w), Goal.HIT, Map.of()).isEmpty(), "sem preço não entra");
    }

    @Test
    void aReforgeWithItsOwnAbilityIsNeverReplaced() {
        WornItem necrotic = WornItem.of("X", "Bota", List.of("Defense: +100", "LEGENDARY BOOTS"), "ancient", Map.of(), Map.of(), Map.of(), List.of());
        State s = State.of(STATS, null, List.of(), 500, "Bloody", Mode.OUT, 0.3);
        Map<String, Double> prices = Map.of("GIANT_TOOTH", 1e6);
        assertTrue(find(necrotic, s, Goal.LIFE, prices).isEmpty());
        WornItem clean = WornItem.of("X", "Bota", List.of("Defense: +100", "LEGENDARY BOOTS"), "", Map.of(), Map.of(), Map.of(), List.of());
        Upgrade giant = only(find(clean, s, Goal.LIFE, prices), Kind.REFORGE);
        assertEquals("GIANT_TOOTH", giant.item());
        assertTrue(giant.cost() > 1e6, "o ferreiro também cobra");
    }

    @Test
    void accessoriesRaiseThePowerAndItsTuning() {
        State s = state(sword(Map.of(), Map.of(), Map.of()));
        Upgrade a = Upgrades.accessory("X_TALISMAN", "X Talisman", 1e6, 16);
        double m = Upgrades.multiplier(516) - Upgrades.multiplier(500);
        State after = a.apply(s, 1, Goal.HIT);
        assertEquals(500 + 10.8 * m, after.stat(Stat.STR), 1e-6);
        assertEquals(400 + 10.8 * m + 1.6, after.stat(Stat.CD), 1e-6); // o ponto de ajuste vai onde rende mais
        assertEquals(516, after.power(), 1e-9);
    }

    @Test
    void comparesEveryMaxwellPower() {
        State s = State.of(STATS, sword(Map.of(), Map.of(), Map.of()), List.of(), 500, "Healthy", Mode.OUT, 0.3);
        List<Upgrade> powers = Upgrades.powers(s, Goal.HIT, id -> id.equals("MANDRAA") ? 1e5 : 0, 60);
        assertEquals(9e5, powers.stream().filter(u -> u.place().equals("Strong")).findFirst().orElseThrow().cost(), 1e-6);
        assertFalse(powers.stream().anyMatch(u -> u.place().equals("Healthy")));
        assertFalse(powers.stream().anyMatch(u -> u.place().equals("Warrior")), "não há números para os poderes iniciais");
        assertTrue(Upgrades.powers(s, Goal.HIT, id -> 1e5, 10).stream().noneMatch(u -> u.place().equals("Strong")), "pede Combat 30");
        assertTrue(Upgrades.powers(State.of(STATS, null, List.of(), 0, "", Mode.OUT, 0.3), Goal.HIT, id -> 1, 60).isEmpty(), "sem saber o poder atual não compara");
    }

    @Test
    void thePlanFitsTheMoneyAndRespectsTheOrder() {
        WornItem w = sword(Map.of("hot_potato_count", 8), Map.of("critical", 5), Map.of());
        State s = state(w);
        List<Upgrade> all = find(w, s, Goal.HIT, Map.of("HOT_POTATO_BOOK", 1e5, "FUMING_POTATO_BOOK", 1.1e6, "ENCHANTMENT_CRITICAL_6", 3e6));
        Plan small = Upgrades.plan(s, all, Goal.HIT, 250_000);
        assertEquals(1, small.steps().size());
        assertEquals(2, small.steps().getFirst().times());
        Plan big = Upgrades.plan(s, all, Goal.HIT, 20e6);
        assertTrue(big.cost() <= 20e6);
        List<String> order = big.steps().stream().map(p -> p.upgrade().item()).toList();
        assertTrue(order.indexOf("HOT_POTATO_BOOK") < order.indexOf("FUMING_POTATO_BOOK"));
        assertEquals(big.after().value(Goal.HIT) / s.value(Goal.HIT) - 1, big.gain(), 1e-12);
        assertEquals(0, Upgrades.plan(s, all, Goal.HIT, 0).steps().size());
    }

    @Test
    void halfOfTheBooksDoesNotOpenTheNextOnes() {
        WornItem w = sword(Map.of("hot_potato_count", 4), Map.of(), Map.of());
        List<Upgrade> all = find(w, state(w), Goal.HIT, Map.of("HOT_POTATO_BOOK", 1e5, "FUMING_POTATO_BOOK", 1e4));
        Plan plan = Upgrades.plan(state(w), all, Goal.HIT, 330_000);
        assertEquals(1, plan.steps().size());
        assertEquals(3, plan.steps().getFirst().times());
    }

    @Test
    void onlyOneOfEachGroupEntersThePlan() {
        State s = State.of(STATS, sword(Map.of(), Map.of(), Map.of()), List.of(), 500, "Healthy", Mode.OUT, 0.3);
        Plan plan = Upgrades.plan(s, Upgrades.powers(s, Goal.HIT, id -> 1e5, 60), Goal.HIT, 1e9);
        assertEquals(1, plan.steps().size());
    }

    @Test
    void aStarterPowerIsKnownButNotCompared() {
        assertEquals("Commando", Upgrades.readName(List.of("Selected Power: Commando")));
        assertTrue(Upgrades.starter("Commando"));
        assertFalse(Upgrades.starter("Healthy"));
        assertFalse(Upgrades.starter(""));
        State s = State.of(STATS, sword(Map.of(), Map.of(), Map.of()), List.of(), 500, "Commando", Mode.OUT, 0.3);
        assertTrue(Upgrades.powers(s, Goal.HIT, id -> 1e5, 60).isEmpty());
    }

    @Test
    void aCheaperPowerDoesNotHideABetterOne() {
        State s = State.of(STATS, sword(Map.of(), Map.of(), Map.of()), List.of(), 500, "Healthy", Mode.OUT, 0.3);
        List<Upgrade> all = Upgrades.powers(s, Goal.HIT, id -> id.equals("MANDRAA") ? 1e5 : id.equals("ROCK_CANDY") ? 1 : 0, 60);
        assertEquals("Strong", Upgrades.plan(s, all, Goal.HIT, 1e9).steps().getFirst().upgrade().place());
        assertEquals(0, Upgrades.plan(s, all, Goal.HIT, 1e5).cost(), 100);
    }

    @Test
    void readsTheMaxwellLines() {
        assertEquals(1419, Upgrades.readPower(List.of("", "Accessory Power: 1,419")));
        assertEquals(812, Upgrades.readPower(List.of("Total: 812 Accessory Power")));
        assertEquals(700, Upgrades.readPower(List.of("Magical Power: 700")));
        assertEquals(0, Upgrades.readPower(List.of("Accessory Power")));
        assertEquals("Bloody", Upgrades.readName(List.of("Selected Power: Bloody")));
        assertEquals("Strong", Upgrades.readName(List.of("You selected the Strong power for your Accessory Bag!")));
        assertEquals("Strong", Upgrades.readName(List.of("Your selected power was set to Strong!")));
        assertNull(Upgrades.readName(List.of("Selected Power: Nada Disso")));
    }
}
