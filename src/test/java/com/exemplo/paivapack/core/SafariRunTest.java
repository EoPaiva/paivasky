package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariRun.Mode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SafariRunTest {
    private final SafariRun run = new SafariRun(0);

    private void catches(String name, int times, long now) {
        for (int i = 0; i < times; i++) run.caught(new SafariText.Catch(SafariList.named(name), 1, "", false), now);
    }

    private static List<UUID> ids(int from, int to) { return IntStream.range(from, to).mapToObj(i -> new UUID(7, i)).toList(); }

    private boolean done(String name, Mode mode) { return run.done(SafariList.named(name), mode); }

    private static Set<String> names(List<SafariList.Critter> of) { return of.stream().map(SafariList.Critter::name).collect(Collectors.toSet()); }

    @Test
    void thirtySevenCrittersInFourBiomes() {
        assertEquals(37, SafariList.all().size());
        assertEquals(List.of(9, 9, 9, 10), java.util.Arrays.stream(Biome.values()).map(b -> b.critters().size()).toList());
    }

    /** O painel do que rende: quantas ainda dá para capturar, e quando ainda não se sabe. */
    @Test
    void whatIsStillWorthCatching() {
        var snoozle = SafariList.named("Snoozle");
        assertTrue(run.sources(snoozle), "paredes por bater ainda podem ter Snoozle");
        run.walls(0);
        assertFalse(run.sources(snoozle));
        var bird = SafariList.named("Bluebird");
        assertTrue(run.sources(bird), "ainda há comida de ave");
        assertNull(run.profitLeft(bird), "sem ave à vista e com comida, não se sabe");
        run.bird("Bluebird");
        run.bird("Bluebird");
        catches("Bluebird", 1, 1000);
        assertEquals(1, run.profitLeft(bird));
        var foxtrot = SafariList.named("Foxtrot");
        int before = run.profitLeft(foxtrot);
        catches("Foxtrot", 1, 2000);
        assertEquals(before - 1, run.profitLeft(foxtrot));
    }

    @Test
    void readsOwnSharedAndSparklingCatches() {
        var own = SafariText.caught("CAPTURE! You caught a Mantis Shrimp and gained 2x Mantis Shrimp Shard!");
        assertEquals("Mantis Shrimp", own.critter().name());
        assertEquals(2, own.shards());
        assertTrue(own.own());
        assertEquals("Hideyho", SafariText.caught("CAPTURE! You found the Hideyho, and as a reward it gave you 1x Hideyho Shard!").critter().name());
        var share = SafariText.caught("LOOT SHARE! You received 1x Tepid Shard from [Strongarm head]Strongarm catching a Tepid!");
        assertEquals("Tepid", share.critter().name(), "o nome do jogador não é a criatura");
        assertEquals("Strongarm", share.by());
        assertEquals("Hideyho", SafariText.caught("LOOT SHARE! You received 1x Hideyho Shard from Ana finding the Hideyho!").critter().name());
        var rare = SafariText.caught("CAPTURE! You caught a SPARKLING Polaris and received a Rainbow Feather and 3x Polaris Shard!");
        assertTrue(rare.sparkling());
        assertEquals(3, rare.shards());
        assertNull(SafariText.caught("MACAW! You found a bonus Rainbow Feather!"));
    }

    @Test
    void playersCannotPretendToBeTheServer() {
        assertTrue(SafariText.player("Party > [MVP+] Ana: CAPTURE! You caught a Tepid and gained 1x Tepid Shard!"));
        assertTrue(SafariText.player("[VIP] Ana: The Wumpa has awoken."));
        assertFalse(SafariText.player("CAPTURE! You caught a Tepid and gained 1x Tepid Shard!"));
        assertEquals(Biome.CAVERN, SafariText.done("Party > [MVP+] Ana: CD."));
        assertNull(SafariText.done("Party > Ana: cd now"));
        assertNull(SafariText.done("Ana: cd"));
        assertEquals(Biome.HAUNTED, SafariText.hotspot("HOTSPOT! Your Hunting Hotspot is the Haunted Biome!"));
        assertEquals(Map.entry("Shining Coin", 1), SafariText.drop("FLOOR DROP! You found a Shining Coin on the ground!"));
        assertNull(SafariText.drop("FLOOR DROP! You found 2x Tepid Shard on the ground!"));
    }

    @Test
    void uniqueNeedsOneOfEach() {
        assertFalse(done("Tepid", Mode.UNIQUE));
        catches("Tepid", 1, 0);
        assertTrue(done("Tepid", Mode.UNIQUE));
        assertFalse(done("Tepid", Mode.FULL));
        assertEquals(5, run.left(SafariList.named("Tepid")));
    }

    @Test
    void whatNeverAppearedIsOnlyWaivedOnceItsSourceIsGone() {
        assertFalse(done("Rockmite", Mode.UNIQUE));
        run.mounds(2);
        assertFalse(done("Rockmite", Mode.UNIQUE));
        run.mounds(0);
        assertTrue(done("Rockmite", Mode.UNIQUE));
        run.mound(true);
        assertFalse(done("Rockmite", Mode.UNIQUE), "um Rockmite saiu do monte e ainda não foi capturado");
        run.walls(0);
        assertTrue(done("Snoozle", Mode.UNIQUE));
        run.food(0);
        for (int i = 0; i < 8; i++) run.bird("Bluebird");
        assertEquals(1, run.foodLeft());
        assertFalse(done("Macaw", Mode.UNIQUE), "ainda falta uma comida, e ela pode trazer uma Macaw");
        run.bird("Bluebird");
        assertTrue(done("Macaw", Mode.UNIQUE));
        assertFalse(done("Bluebird", Mode.UNIQUE));
        run.food(1);
        assertFalse(done("Macaw", Mode.UNIQUE));
    }

    @Test
    void fullClearNeedsTheMinimumAndAnEmptyPlace() {
        run.enter(Biome.ICY);
        catches("Polaris", 2, 0);
        assertFalse(done("Polaris", Mode.FULL), "ninguém olhou se sobrou alguma");
        run.scan(0, 0, Map.of(), 10_000);
        assertFalse(done("Polaris", Mode.FULL), "de longe não dá para dizer que não sobrou");
        run.scan(-110, -78, Map.of("Polaris", ids(0, 1)), 20_000);
        assertFalse(done("Polaris", Mode.FULL));
        assertEquals(1, run.left(SafariList.named("Polaris")));
        catches("Polaris", 1, 21_000);
        run.scan(-110, -78, Map.of(), 22_000);
        assertFalse(done("Polaris", Mode.FULL), "logo depois da captura ainda não vale");
        run.scan(-110, -78, Map.of(), 24_000);
        assertTrue(done("Polaris", Mode.FULL));
    }

    @Test
    void aModelThatLingersAfterTheCatchIsNotAnotherCritter() {
        run.enter(Biome.ICY);
        run.scan(-110, -78, Map.of("Polaris", ids(0, 2)), 0);
        catches("Polaris", 1, 1_000);
        run.scan(-110, -78, Map.of("Polaris", ids(0, 2)), 2_000);
        catches("Polaris", 1, 5_000);
        assertEquals(0, run.left(SafariList.named("Polaris")));
    }

    @Test
    void fixedOnesFinishByCountAlone() {
        catches("Scrappy", 2, 0);
        assertFalse(done("Scrappy", Mode.FULL));
        catches("Scrappy", 1, 0);
        assertTrue(done("Scrappy", Mode.FULL));
        assertFalse(done("Tepid", Mode.FULL));
    }

    @Test
    void seeingThenCatchingCountsOnce() {
        run.enter(Biome.ICY);
        run.scan(-73, -46, Map.of("Tepid", ids(0, 4)), 0);
        assertEquals(4, run.checks("Tepid"));
        catches("Tepid", 2, 1_000);
        assertEquals(4, run.checks("Tepid"));
        run.scan(-73, -46, Map.of("Tepid", ids(4, 6)), 9_000);
        assertEquals(6, run.checks("Tepid"));
        assertTrue(done("Tepid", Mode.SPARKLING));
        assertFalse(done("Tepid", Mode.FULL));
    }

    @Test
    void sparklingIgnoresWhatWasSeenFromFarAway() {
        run.enter(Biome.ICY);
        run.scan(0, 0, Map.of("Tepid", ids(0, 6)), 0);
        assertFalse(done("Tepid", Mode.SPARKLING));
    }

    @Test
    void aCaughtWumpaChecksTheWholeIceAndAnAwakeOneProvesTheOthersWereCaught() {
        catches("Wumpa", 1, 0);
        for (var c : Biome.ICY.critters()) assertTrue(run.done(c, Mode.SPARKLING), c.name());
        SafariRun other = new SafariRun(0);
        other.wumpaAwake();
        assertTrue(other.done(SafariList.named("Tepid"), Mode.UNIQUE));
        assertFalse(other.done(SafariList.named("Wumpa"), Mode.UNIQUE));
        assertFalse(other.done(SafariList.named("Tepid"), Mode.FULL));
    }

    @Test
    void sparklingListsOnlyTheWantedAndWhatWakesTheWumpa() {
        assertEquals(Set.of("Tepid"), names(run.missing(Biome.ICY, Mode.SPARKLING, Set.of("Tepid"))));
        assertEquals(9, run.missing(Biome.ICY, Mode.SPARKLING, Set.of("Wumpa")).size());
        catches("Tepid", 1, 0);
        assertFalse(names(run.missing(Biome.ICY, Mode.SPARKLING, Set.of("Wumpa"))).contains("Tepid"));
        assertEquals(List.of(), run.missing(Biome.FOREST, Mode.SPARKLING, Set.of("Wumpa")));
    }

    @Test
    void theCounterAndTheListAreDifferentInFullClear() {
        var scrappy = SafariList.named("Scrappy");
        run.enter(scrappy.biome());
        catches("Scrappy", 3, 0);
        assertTrue(done("Scrappy", Mode.FULL), "três é tudo o que nasce");
        assertTrue(run.pending(scrappy, Mode.FULL), "ninguém olhou se sobrou alguma");
        assertTrue(names(run.missing(scrappy.biome(), Mode.FULL, null)).contains("Scrappy"));
        SafariRun other = new SafariRun(0);
        other.enter(Biome.FOREST);
        for (var c : Biome.ICY.critters()) for (int i = 0; i < Math.max(c.least(), c.most()); i++) other.caught(new SafariText.Catch(c, 1, "", false), 0);
        int before = other.done(Biome.ICY, Mode.FULL, null), rows = other.missing(Biome.ICY, Mode.FULL, null).size();
        other.report(Biome.ICY, 10_000);
        assertTrue(other.done(Biome.ICY, Mode.FULL, null) > before, "o aviso do colega avança o contador");
        assertEquals(rows, other.missing(Biome.ICY, Mode.FULL, null).size(), "mas não tira ninguém da lista");
        // Conferir no lugar tira dos dois
        other.enter(Biome.ICY);
        other.scan(-110, -78, Map.of(), 20_000);
        assertFalse(other.pending(SafariList.named("Polaris"), Mode.FULL));
        assertTrue(other.done(SafariList.named("Polaris"), Mode.FULL));
    }

    @Test
    void uniqueCanStillAskToCheckWhatThePartyNeeds() {
        var gazer = SafariList.named("Gazer");
        catches("Gazer", 1, 0);
        assertTrue(run.done(gazer, Mode.UNIQUE, null), "sem a conferência, uma captura basta");
        assertTrue(run.done(gazer, Mode.UNIQUE, Set.of("Tepid")));
        assertFalse(run.done(gazer, Mode.UNIQUE, Set.of("Gazer")));
        assertFalse(names(run.missing(gazer.biome(), Mode.UNIQUE, Set.of("Gazer"))).contains("Gazer"), "a linha some na primeira captura");
        int without = run.done(gazer.biome(), Mode.UNIQUE, null);
        assertEquals(without - 1, run.done(gazer.biome(), Mode.UNIQUE, Set.of("Gazer")));
        assertEquals(1, run.count("Gazer"), "ligar ou desligar não soma captura");
        catches("Gazer", 3, 0);
        assertTrue(run.done(gazer, Mode.UNIQUE, Set.of("Gazer")));
        // As outras não têm conferência no Unique
        catches("Tepid", 1, 0);
        assertTrue(run.done(SafariList.named("Tepid"), Mode.UNIQUE, Set.of("Tepid")));
    }

    @Test
    void thePartyNeedsWhatAnyoneMisses() {
        Set<String> all = SafariList.all().stream().map(SafariList.Critter::key).collect(java.util.stream.Collectors.toSet());
        Set<String> noTepid = new java.util.HashSet<>(all), noShrimp = new java.util.HashSet<>(all);
        noTepid.remove("TEPID");
        noShrimp.remove("MANTIS_SHRIMP");
        assertEquals(Set.of("Tepid", "Mantis Shrimp"), SafariRun.needed(List.of(noTepid, noShrimp), Set.of()));
        assertEquals(Set.of("Mantis Shrimp"), SafariRun.needed(List.of(noTepid, noShrimp), Set.of("TEPID")), "acabou de ser descoberta");
        assertEquals(Set.of(), SafariRun.needed(List.of(all), Set.of()));
        assertEquals(37, SafariRun.needed(List.of(all, Set.of()), Set.of()).size(), "perfil sem nenhuma é resposta, e não falta de resposta");
        assertNull(SafariRun.needed(java.util.Arrays.asList(all, null), Set.of()), "um perfil que não veio deixa tudo em dúvida");
        assertNull(SafariRun.needed(List.of(), Set.of()));
    }

    @Test
    void capsulesPerCatch() {
        String at = "You threw a Masterful Critter Capsule at the Mantis Shrimp!";
        assertEquals("Mantis Shrimp", SafariText.target(at).name());
        assertNull(SafariText.target("Party > Ana: " + at));
        assertNull(SafariText.target("You threw a Critter Capsule at the ground!"));
        run.thrown(SafariText.target(at));
        run.thrown(SafariText.target(at));
        run.thrown(SafariList.named("Tepid"));
        run.thrown(null);
        assertEquals(4, run.throwsMade());
        assertEquals(2, run.tries("Mantis Shrimp"));
        assertEquals(0, run.tries("Mantis Shrimp"), "a próxima começa do zero");
        assertEquals(1, run.tries("Tepid"));
    }

    @Test
    void whatDeathTookIsNoLongerAGoal() {
        run.food(4);
        run.coins(2, 0);
        assertEquals(9, run.foodLeft());
        assertEquals(3, run.coinsLeft());
        run.food(0);
        run.coins(0, 0);
        run.lost(4, 2);
        assertEquals(5, run.foodLeft());
        assertEquals(1, run.coinsLeft());
        assertEquals(1, run.left(SafariList.named("Gimmiegold")), "só uma moeda ainda pode chamar um");
        run.coins(0, 2);
        assertEquals(2, run.coinsLeft(), "as que voltaram ao chão contam");
    }

    @Test
    void everythingPickedUp() {
        run.food(8);
        assertFalse(run.foodFound());
        run.food(9);
        assertTrue(run.foodFound());
        run.bird("Bluebird");
        run.food(8);
        assertTrue(run.foodFound(), "a usada também foi achada");
        run.coins(3, 1);
        assertFalse(run.coinsFound());
        run.coins(3, 0);
        assertTrue(run.coinsFound());
        run.coins(1, 0);
        assertFalse(run.coinsFound());
    }

    @Test
    void theLakeIsYoursAlone() {
        for (String n : new String[] {"Tepid", "Nozzlenose"}) catches(n, 1, 0);
        assertFalse(run.lake(Mode.UNIQUE));
        catches("Mantis Shrimp", 1, 0);
        assertTrue(run.lake(Mode.UNIQUE));
        assertFalse(run.lake(Mode.FULL));
        SafariRun other = new SafariRun(0);
        for (String n : new String[] {"Tepid", "Nozzlenose", "Mantis Shrimp"}) other.caught(new SafariText.Catch(SafariList.named(n), 1, "Ana", false), 0);
        assertFalse(other.lake(Mode.UNIQUE), "as da Ana não são suas");
    }

    @Test
    void theCracksOfAMound() {
        assertEquals(1, SafariText.cracks("Small cracks begin to form in the mound..."));
        assertEquals(4, SafariText.cracks("The mound is about to fall to pieces! Keep going!"));
        assertEquals(0, SafariText.cracks("Party > Ana: Small cracks begin to form in the mound..."));
    }

    @Test
    void aPartyReportHelpsFromOutsideButNotInside() {
        run.enter(Biome.FOREST);
        run.report(Biome.CAVERN, 0);
        assertTrue(done("Snoozle", Mode.UNIQUE));
        assertTrue(done("Flitter", Mode.SPARKLING));
        assertFalse(done("Flitter", Mode.UNIQUE), "quem não foi capturado não vira captura");
        run.enter(Biome.CAVERN);
        assertFalse(done("Snoozle", Mode.UNIQUE));
        assertFalse(done("Flitter", Mode.SPARKLING));
        run.report(Biome.CAVERN, 0);
        assertFalse(done("Snoozle", Mode.UNIQUE), "dentro do bioma vale o que se vê");
    }

    @Test
    void everyKnownNestNeedsItsBee() {
        run.nests(4, 1);
        catches("Honeybug", 3, 0);
        assertFalse(done("Honeybug", Mode.FULL));
        assertFalse(done("Honeybug", Mode.SPARKLING));
        run.nests(4, 0);
        assertTrue(done("Honeybug", Mode.SPARKLING));
        assertFalse(done("Honeybug", Mode.FULL));
        catches("Honeybug", 1, 0);
        assertTrue(done("Honeybug", Mode.FULL));
    }

    @Test
    void anExtraCoinAsksForAnotherGimmiegold() {
        run.enter(Biome.HAUNTED);
        for (int i = 0; i < 4; i++) run.coinPicked(1);
        catches("Gimmiegold", 3, 0);
        for (int i = 0; i < 3; i++) run.coinSpent();
        run.coins(0, 0);
        run.scan(-4, -64, Map.of(), 9_000);
        assertFalse(done("Gimmiegold", Mode.FULL));
        run.coinSpent();
        catches("Gimmiegold", 1, 10_000);
        run.scan(-4, -64, Map.of(), 19_000);
        assertTrue(done("Gimmiegold", Mode.FULL));
        run.coins(1, 0);
        assertFalse(done("Gimmiegold", Mode.FULL));
    }

    @Test
    void coinsOnTheFloorStillCount() {
        run.coins(1, 0);
        assertEquals(3, run.coinsLeft());
        run.coinSpent();
        run.coins(0, 4);
        assertEquals(4, run.coinsLeft());
    }

    @Test
    void aModelTooFarToTellKeepsTheSpeciesOpen() {
        run.enter(Biome.CAVERN);
        catches("Flitter", 6, 0);
        run.scan(-84, 62, Map.of(), Set.of("Flitter"), 10_000);
        assertFalse(done("Flitter", Mode.FULL));
        run.scan(-84, 62, Map.of(), Set.of(), 11_000);
        assertTrue(done("Flitter", Mode.FULL));
    }

    @Test
    void theSplitLocksTheFirstTime() {
        for (var c : Biome.ICY.critters()) catches(c.name(), 1, 61_000);
        assertEquals(61_000, run.split(Biome.ICY, Mode.UNIQUE));
        assertEquals(61_000, run.mine(Biome.ICY));
        catches("Tepid", 1, 90_000);
        assertEquals(61_000, run.split(Biome.ICY, Mode.UNIQUE));
        assertNull(run.split(Biome.ICY, Mode.FULL));
        assertNull(run.split(Biome.FOREST, Mode.UNIQUE));
    }

    @Test
    void theExtraFoodAlsoHasToBeFound() {
        run.startFood(2);
        run.food(9);
        assertFalse(run.foodFound(), "duas já vieram com você");
        run.food(11);
        assertTrue(run.foodFound());
    }

    @Test
    void whatThePartySaysCountsAtOnceAndLastsWhileYouStay() {
        run.enter(Biome.FOREST);
        for (var c : Biome.CAVERN.critters()) if (!c.name().equals("Snoozle")) catches(c.name(), 1, 1000);
        assertNull(run.split(Biome.CAVERN, Mode.UNIQUE));
        run.report(Biome.CAVERN, 2000);
        assertEquals(2000, run.split(Biome.CAVERN, Mode.UNIQUE), "o tempo do bioma é o do recado");
        run.enter(Biome.CAVERN);
        run.report(Biome.CAVERN, 3000);
        run.enter(Biome.CAVERN);
        run.enter(null);
        assertTrue(done("Snoozle", Mode.SPARKLING), "sair para lugar nenhum não apaga o recado");
    }

    @Test
    void theMostRockmitesSeenEitherWay() {
        int least = run.left(SafariList.named("Rockmite"));
        for (int i = 0; i < least + 2; i++) run.mound(true);
        assertEquals(least + 2, run.left(SafariList.named("Rockmite")));
    }

    @Test
    void eachFoodIsCountedOnItsOwn() {
        assertEquals(3, run.foodLeft("Yogi Berry"), "três de cada nascem no chão");
        run.foodPicked("Yogi Berry", 1);
        assertEquals(2, run.foodLeft("Yogi Berry"), "saiu do chão e ainda não está na mochila");
        run.food(Map.of("Yogi Berry", 1));
        assertEquals(3, run.foodLeft("Yogi Berry"));
        run.foodPicked("Yogi Berry", 2);
        run.food(Map.of());
        assertEquals(0, run.foodLeft("Yogi Berry"));
        assertEquals(3, run.foodLeft("Wriggleworm"));
        for (int i = 0; i < 9; i++) run.bird("Bluebird");
        assertEquals(0, run.foodLeft("Wriggleworm"), "nove aves: não sobrou comida no chão");
    }

    @Test
    void theFeederEmptiesOneBirdAtATime() {
        run.feeder("Wriggleworm", 2);
        run.eaten();
        assertEquals("Wriggleworm", run.feederFood());
        assertEquals(1, run.feederCount());
        run.eaten();
        run.eaten();
        assertEquals(0, run.feederCount());
        assertEquals("", run.feederFood());
    }

    @Test
    void aCatchNobodySawIsInferredFromTheWumpa() {
        assertFalse(run.inferred("Tepid"));
        run.wumpaAwake();
        assertTrue(run.inferred("Tepid"));
        assertFalse(run.inferred("Wumpa"));
        catches("Tepid", 1, 10);
        assertFalse(run.inferred("Tepid"));
    }

    @Test
    void aBiomeIsReadyAndLookedAtOnlyAfterTheVisit() {
        assertFalse(run.looked(Biome.ICY));
        run.enter(Biome.ICY);
        run.scan(0, 0, Map.of(), 10);
        assertTrue(run.looked(Biome.ICY));
        assertFalse(run.ready(Biome.ICY, Mode.UNIQUE, null));
        for (var c : Biome.ICY.critters()) catches(c.name(), 1, 20);
        assertTrue(run.ready(Biome.ICY, Mode.UNIQUE, null));
        assertFalse(run.ready(Biome.ICY, Mode.FULL, null));
    }
}
