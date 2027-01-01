package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.SafariBook.Book;
import com.exemplo.paivapack.core.SafariBook.Run;
import com.exemplo.paivapack.core.SafariGoals.Goal;
import com.exemplo.paivapack.core.SafariList.Critter;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafariBookTest {
    private static final ZoneId UTC = ZoneOffset.UTC;
    private static final long NOON = LocalDateTime.of(2026, 12, 30, 12, 0).toEpochSecond(ZoneOffset.UTC) * 1000;
    private final Book book = new Book();
    private long at = NOON;

    private Run run(long time) {
        Run r = new Run();
        r.start = at;
        r.time = time;
        r.all.put("Foxtrot", 1);
        r.own.put("Foxtrot", 1);
        at += time + 1000;
        return r;
    }

    private void play(int times) { for (int i = 0; i < times; i++) assertTrue(SafariBook.add(book, run(130_000), UTC)); }

    private boolean open(String id) { return book.goals.containsKey(id); }

    private List<String> check(SafariStats stats) { return SafariGoals.open(book, stats, Set.of(), at).stream().map(Goal::id).toList(); }

    @Test
    void readsTheSparklingNoticeOfAnyone() {
        assertEquals(new SafariBook.Sparkling("Ana", "Mantis Shrimp"), SafariBook.sparkling("SPARKLING! [Ana head] Ana caught a SPARKLING Mantis Shrimp!"));
        assertEquals(new SafariBook.Sparkling("Ana", "Foxtrot"), SafariBook.sparkling("SPARKLING! Ana found a SPARKLING Foxtrot!"));
        assertNull(SafariBook.sparkling("Party > Ana: SPARKLING! Ana caught a SPARKLING Foxtrot!"));
        assertNull(SafariBook.sparkling("SPARKLING! Ana caught a SPARKLING Cow!"));
    }

    @Test
    void feathersAndSummary() {
        assertEquals(1, SafariBook.feathers("CAPTURE! You caught a SPARKLING Polaris and received a Rainbow Feather and 3x Polaris Shard!"));
        assertEquals(2, SafariBook.feathers("LOOT SHARE! You received 2x Rainbow Feather from Ana catching a Polaris!"));
        assertEquals(1, SafariBook.feathers("MACAW! You found a bonus Rainbow Feather!"));
        assertEquals(0, SafariBook.feathers("Party > Ana: a Rainbow Feather"));
        Run r = new Run();
        assertTrue(SafariBook.summary(r, "+1,234 Safari Essence"));
        assertTrue(SafariBook.summary(r, "+56,000 Hunting Exp"));
        assertFalse(SafariBook.summary(r, "+5 Coins"));
        assertEquals(1234, r.essence);
        assertEquals(56_000, r.xp);
    }

    @Test
    void onlyYourDyeCounts() {
        assertTrue(SafariBook.dye("Since you're in the Critter Safari, the Emerald Dye was sent to your stash!", "Eu"));
        assertTrue(SafariBook.dye("WOW! Eu found an Emerald Dye!", "Eu"));
        assertFalse(SafariBook.dye("WOW! Ana found an Emerald Dye!", "Eu"));
        assertFalse(SafariBook.dye("Ana: You found an Emerald Dye", "Eu"));
    }

    @Test
    void theSameRunIsKeptOnceAndTheLongOneNever() {
        Run r = run(130_000);
        assertTrue(SafariBook.add(book, r, UTC));
        assertFalse(SafariBook.add(book, r, UTC));
        assertFalse(SafariBook.add(book, run(SafariBook.LONGEST + 1), UTC));
        assertFalse(SafariBook.add(book, new Run(), UTC), "sem captura e sem resumo não houve partida");
        assertEquals(1, book.totals.runs);
    }

    @Test
    void droppingOldRunsKeepsTheTotals() {
        play(SafariBook.MOST + 5);
        assertEquals(SafariBook.MOST, book.runs.size());
        assertEquals(SafariBook.MOST + 5, book.totals.runs);
        assertEquals(SafariBook.MOST + 5, book.totals.caught);
    }

    @Test
    void streaksOpenExactlyAtTheirGoal() {
        play(24);
        assertFalse(check(null).contains("dry_runs_10"));
        play(1);
        assertTrue(check(null).contains("dry_runs_10"));
        assertFalse(check(null).contains("dry_runs_10"), "não repete o aviso");
        Run lucky = run(130_000);
        lucky.sparklings.add("Ana:Foxtrot");
        SafariBook.add(book, lucky, UTC);
        assertEquals(0, book.totals.dry);
        assertEquals(25, book.totals.driest);
    }

    @Test
    void aMacawDroughtNeedsAllTheFood() {
        for (int i = 0; i < 9; i++) {
            Run r = run(130_000);
            r.fed = true;
            SafariBook.add(book, r, UTC);
        }
        play(1); // sem dar a comida toda não prova nada
        assertEquals(0, book.totals.noMacaw);
        assertEquals(9, book.totals.noMacawMost);
        assertFalse(check(null).contains("no_macaw_3"));
    }

    @Test
    void exactlyTwoMinutesIsNotOneOfTheDay() {
        SafariBook.add(book, run(120_000), UTC);
        assertEquals(0, book.totals.dayMost);
        SafariBook.add(book, run(120_001), UTC);
        assertEquals(1, book.totals.dayMost);
        at = NOON + 86_400_000;
        SafariBook.add(book, run(120_001), UTC);
        assertEquals(1, book.totals.today);
    }

    @Test
    void ownSparklingsInARowAndSoon() {
        Run a = run(130_000);
        a.mine = 1;
        SafariBook.add(book, a, UTC);
        play(5);
        Run late = run(130_000);
        late.mine = 1;
        SafariBook.add(book, late, UTC);
        assertFalse(book.totals.soon, "seis partidas depois é tarde");
        assertFalse(book.totals.twice);
        Run next = run(130_000);
        next.mine = 1;
        SafariBook.add(book, next, UTC);
        assertTrue(book.totals.soon);
        assertTrue(book.totals.twice);
    }

    @Test
    void aSecretGoalWaitsForTheSameCritterTwiceByYou() {
        Run r = run(130_000);
        r.sparklings.addAll(List.of("Eu:Gemzie", "Ana:Gemzie"));
        assertFalse(SafariGoals.events(r, "Eu", UTC).contains("double_trouble"));
        assertTrue(SafariGoals.events(r, "Eu", UTC).contains("gemzie_sparkle"));
        r.sparklings.add("Eu:Gemzie");
        assertTrue(SafariGoals.events(r, "Eu", UTC).contains("double_trouble"));
        assertTrue(SafariGoals.all().stream().filter(g -> g.id().equals("double_trouble")).findFirst().orElseThrow().secret());
    }

    @Test
    void speedIsStrictlyUnderTheLimit() {
        Run r = run(200_000);
        for (Critter c : SafariList.all()) r.all.put(c.name(), 1);
        r.full = 120_000;
        assertTrue(SafariGoals.events(r, "Eu", UTC).containsAll(Set.of("full_house", "speed_3")));
        assertFalse(SafariGoals.events(r, "Eu", UTC).contains("speed_230"));
        r.full = 119_999;
        assertTrue(SafariGoals.events(r, "Eu", UTC).contains("speed_230"));
    }

    @Test
    void aKnownSparklingIsNotNew() {
        var fox = new SafariBook.Sparkling("Ana", "Foxtrot");
        assertFalse(SafariBook.sparkle(book, fox, false, null, 1).fresh, "sem saber, não diz que é nova");
        assertFalse(SafariBook.sparkle(book, fox, false, false, 2).fresh, "já houve uma aqui");
        assertEquals(2, book.totals.same);
        assertTrue(SafariBook.sparkle(book, new SafariBook.Sparkling("Ana", "Gemzie"), true, false, 3).fresh);
        assertEquals(0, book.totals.same);
        assertEquals(1, book.totals.mine);
    }

    @Test
    void theProfileProvesOneOfEachAndNoMore() {
        Set<String> all = new java.util.HashSet<>(SafariList.all().stream().map(Critter::name).toList());
        SafariStats full = new SafariStats(all, List.of(0L, 0L, 0L, 0L), 37, 0, 0, 0, -1);
        List<String> got = check(full);
        assertTrue(got.containsAll(List.of("max_sparklings", "set_forest", "set_haunted", "unique_10")));
        assertFalse(got.contains("dex_2"));
        for (Critter c : SafariList.all()) for (int i = 0; i < 2; i++) SafariBook.sparkle(book, new SafariBook.Sparkling("Ana", c.name()), false, true, i);
        assertTrue(check(full).contains("dex_2"));
    }

    @Test
    void aMissingPriceLeavesTheRunUnpriced() {
        Run r = run(130_000);
        r.shards.put("Foxtrot", 2);
        r.shards.put("Gemzie", 1);
        SafariBook.add(book, r, UTC);
        SafariBook.price(book, r, n -> n.equals("Foxtrot") ? 100 : 0);
        assertEquals(-1, r.coins);
        SafariBook.price(book, r, n -> n.equals("Foxtrot") ? 100 : n.equals("Gemzie") ? 50 : 0);
        assertEquals(250, r.coins);
        SafariBook.price(book, r, n -> 1000);
        assertEquals(250, book.totals.coins, "não soma duas vezes");
        assertEquals(200, book.totals.worth.get("Foxtrot"));
    }

    @Test
    void periodsAndSum() {
        SafariBook.add(book, run(60_000), UTC);
        at += 8 * 86_400_000L;
        Run r = run(60_000);
        SafariBook.add(book, r, UTC);
        assertEquals(1, SafariBook.within(book, 2, 0, at, UTC).size());
        assertEquals(2, SafariBook.within(book, 3, 0, at, UTC).size());
        assertEquals(0, SafariBook.within(book, 0, at, at, UTC).size());
        r.coins = 1000;
        SafariBook.Sum s = SafariBook.sum(book.runs);
        assertEquals(60_000, s.hour(), 0.01);
        assertEquals(1, s.unpriced());
    }

    @Test
    void weightFollowsTheProfile() {
        Tree m = Tree.parse("{\"bestiary\":{\"kills\":{\"foxtrot_1\":70,\"scrappy_1\":30,\"gimmiegold_1\":45}},\"safari\":{\"total_captured_sparkling_critters\":4,\"tickets\":{\"basic\":3,\"first_class\":1},"
                + "\"discovered_sparkling_critters\":[\"MANTIS_SHRIMP\"]},\"player_data\":{\"experience\":{\"SKILL_HUNTING\":0}}}");
        SafariStats s = SafariStats.of(m);
        assertEquals(50, s.weight(), 1e-9);
        assertEquals(Set.of("Mantis Shrimp"), s.found());
        assertEquals(36, s.missing().size());
        assertEquals(4, s.allTickets());
        assertEquals(145, s.caught());
        assertEquals(150, SafariStats.of(Tree.parse(m.json().toString().replace("\"SKILL_HUNTING\":0", "\"SKILL_HUNTING\":100000000"))).weight(), 1e-9);
        assertTrue(SafariStats.of(Tree.parse("{\"safari\":{}}")).weight() < 0);
        double all = 0;
        for (Critter c : SafariList.all()) all += SafariStats.spawns(c.name());
        assertEquals(146.48, all, 1e-6, "falta uma criatura na conta");
    }

    // ---- Miria

    private static LocalDateTime clock(int h, int m, int s) { return LocalDateTime.of(2026, 12, 30, h, m, s); }

    @Test
    void theContestRunsEveryTwentyMinutes() {
        assertEquals(1170, Miria.left(clock(12, 15, 0)));
        assertEquals(0, Miria.left(clock(12, 34, 30)));
        assertEquals(1, Miria.left(clock(12, 34, 29)));
        assertEquals(30, Miria.next(clock(12, 34, 30)));
        assertEquals(Miria.window(clock(12, 15, 0)) + 1, Miria.window(clock(12, 35, 0)));
        assertEquals(Miria.window(clock(0, 5, 0)), Miria.window(LocalDateTime.of(2026, 12, 29, 23, 55, 0)), "a virada do dia não corta o concurso");
        assertFalse(Miria.fresh(clock(12, 15, 9)));
        assertTrue(Miria.fresh(clock(12, 15, 10)));
    }

    @Test
    void readsOnlyMiriasRows() {
        assertEquals(new Miria.Score("RARE", 1200), Miria.score(List.of("Purse: 1", "Miria's Contest 12m", "RARE with 1.2k", "x")));
        assertNull(Miria.score(List.of("Jacob's Contest", "RARE with 1,200")));
        assertNull(Miria.score(List.of("Miria's Contest", "Jacob's Contest", "RARE with 1,200")));
        assertTrue(new Miria.Score("UNCOMMON", 10).ticket(false));
        assertFalse(new Miria.Score("COMMON", 10).ticket(false));
        assertFalse(new Miria.Score("EPIC", 4999).ticket(true));
        assertTrue(new Miria.Score("EPIC", 5000).ticket(true));
        assertFalse(new Miria.Score("COMMON", 49).medal(), "ainda não rende nada");
        assertTrue(new Miria.Score("COMMON", 50).medal());
        assertTrue(new Miria.Score("RARE", 1200).medal());
        assertEquals(200, new Miria.Score("COMMON", 50).toTicket(false));
        assertEquals(0, new Miria.Score("UNCOMMON", 250).toTicket(false));
        assertEquals(4750, new Miria.Score("UNCOMMON", 250).toTicket(true));
    }

    @Test
    void rewardsWarnOnceNearAndOnceFull() {
        List<String> lore = List.of("Daily Bonus claimed: 1", "Previous contests", "You have 26 unclaimed awards!");
        assertEquals(26, Miria.rewards("Claim your rewards!", lore));
        assertEquals(0, Miria.rewards("Claim your rewards!", List.of("Daily Bonus claimed: 1", "Previous contests", "You don't have any rewards to claim!")));
        assertEquals(-1, Miria.rewards("Claim your rewards!", List.of("You have 26 unclaimed awards!")));
        assertTrue(Miria.warns(25, 26));
        assertFalse(Miria.warns(26, 27));
        assertTrue(Miria.warns(27, 28));
        assertFalse(Miria.warns(28, 28));
        book.rewards = 27;
        assertFalse(Miria.finished(book, 10, 49), "com menos de 50 pontos não há recompensa");
        assertTrue(Miria.finished(book, 11, 50));
        assertFalse(Miria.finished(book, 11, 50), "o mesmo concurso conta uma vez");
        assertFalse(Miria.finished(book, 12, 50), "28 é o máximo");
        assertEquals(28, book.rewards);
        assertEquals(5230, Miria.result("[NPC] Miria: You earned a total of 5,230 points!"));
        assertEquals(-1, Miria.result("Ana: [NPC] Miria: You earned a total of 5,230 points!"));
        assertEquals(Miria.window(clock(12, 34, 40)), Miria.resultWindow(clock(12, 34, 40)));
        assertEquals(Miria.window(clock(12, 34, 40)), Miria.resultWindow(clock(12, 35, 5)));
        assertEquals(-1, Miria.resultWindow(clock(12, 40, 0)));
    }

    @Test
    void everyGoalIsComplete() {
        assertEquals(85, SafariGoals.all().size());
        for (Goal g : SafariGoals.all()) {
            assertNotNull(Rarity.soft(g.tier()));
            assertFalse(g.pt().isBlank() || g.en().isBlank() || g.aboutPt().isBlank() || g.aboutEn().isBlank(), g.id());
        }
        assertFalse(open("first_sparkle"));
    }

    @Test
    void aDyeWithoutANameIsYoursOnlyInYourOwnLine() {
        assertTrue(SafariBook.dye("RARE DROP! Emerald Dye", "Eu"));
        assertFalse(SafariBook.dye("WOW! Emerald Dye", "Eu"), "WOW! é o aviso do servidor inteiro");
        assertFalse(SafariBook.dye("RARE DROP! Ana found the Emerald Dye", "Eu"));
    }

    @Test
    void sparklingsStayInTheListAndTheWorstStreakToo() {
        for (int i = 0; i < 3; i++) SafariBook.sparkle(book, new SafariBook.Sparkling("Ana", "Foxtrot"), false, true, i);
        SafariBook.sparkle(book, new SafariBook.Sparkling("Ana", "Gemzie"), false, false, 9);
        assertEquals(List.of(0L, 1L, 2L, 9L), book.sparkles.stream().map(s -> s.at).toList());
        assertEquals(3, book.totals.sameMost);
        assertEquals(0, book.totals.same);
        assertTrue(SafariBook.add(book, run(SafariBook.LONGEST), UTC), "meia hora exata ainda é uma partida");
    }

    private Run old(long start, String critter, int many) {
        Run r = new Run();
        r.start = start;
        r.time = 100_000;
        r.old = true;
        r.own.put(critter, many);
        r.all.put(critter, many);
        r.sparklings.add("Ana:" + critter);
        return r;
    }

    private static SafariBook.Sparkle found(long at, String player, String critter) {
        SafariBook.Sparkle s = new SafariBook.Sparkle();
        s.at = at;
        s.player = player;
        s.critter = critter;
        return s;
    }

    @Test
    void loadingAddsOnlyWhatIsNew() {
        SafariBook.add(book, run(100_000), UTC);
        assertEquals(List.of(), SafariBook.fresh(book, List.of(old(NOON - 90_000, "Foxtrot", 1), old(NOON + 90_000, "Foxtrot", 1))), "os relógios diferem por até 90 segundos");
        assertEquals(2, SafariBook.fresh(book, List.of(old(NOON - 90_001, "Foxtrot", 1), old(NOON + 90_001, "Foxtrot", 1))).size());
        long day = NOON - 86_400_000;
        List<Run> logs = List.of(old(day, "Gemzie", 2), old(day + 60_000, "Gemzie", 5), old(day + 600_000, "Foxtrot", 3));
        var sparkles = List.of(found(day + 5000, "Ana", "Gemzie"), found(day + 9000, "Ana", "Gemzie"), found(day + 7000, "Beto", "Gemzie"), found(day - 1, "Ana", "Gemzie"), found(day + 605_000, "Ana", "Foxtrot"));
        assertEquals(2, SafariBook.load(book, logs, sparkles), "a do meio é a mesma partida em outro arquivo");
        assertEquals(java.util.Map.of("Foxtrot", 4, "Gemzie", 2), book.totals.species);
        assertEquals(6, book.totals.caught);
        assertEquals(List.of(day, day + 600_000, NOON), book.runs.stream().map(r -> r.start).toList());
        assertEquals(List.of(day + 5000, day + 605_000), book.sparkles.stream().map(s -> s.at).toList(), "só as desta partida, e uma vez cada");
        assertEquals(0, SafariBook.load(book, logs, sparkles));
        assertEquals(2, book.sparkles.size());
        assertEquals(6, book.totals.caught);
    }

    @Test
    void aRunIsPricedOnceEvenWhenItWasWorthNothing() {
        Run r = run(130_000);
        r.essence = 100;
        SafariBook.price(book, r, n -> 0);
        assertEquals(0, r.coins);
        SafariBook.price(book, r, n -> 7);
        assertEquals(0, book.totals.coins, "já tinha sido somada");
        Run paid = run(130_000);
        paid.essence = 100;
        paid.feathers = 2;
        SafariBook.price(book, paid, n -> n.equals("essence") ? 7 : 50);
        assertEquals(800, paid.coins);
    }

    @Test
    void theEdgesOfEachPeriod() {
        Run r = run(60_000);
        SafariBook.add(book, r, UTC);
        assertEquals(1, SafariBook.within(book, 0, r.start + 60_000, at, UTC).size(), "acabou na hora em que a sessão começou");
        assertEquals(0, SafariBook.within(book, 0, r.start + 60_001, at, UTC).size());
        Run free = run(600_000);
        free.coins = 0;
        SafariBook.Sum s = SafariBook.sum(List.of(r, free));
        assertEquals(60_000, s.average(), "dez minutos ou mais não entram na média");
        assertEquals(1, s.unpriced(), "valer zero não é estar sem preço");
    }

    @Test
    void theWeightNeedsAWholeProfile() {
        String kills = "\"bestiary\":{\"kills\":{\"foxtrot_1\":70}}", hunting = "\"player_data\":{\"experience\":{\"SKILL_HUNTING\":0}}", found = "\"discovered_sparkling_critters\":[\"MANTIS_SHRIMP\"]";
        assertEquals(10, SafariStats.of(Tree.parse("{" + kills + "," + hunting + "}")).weight(), 1e-9);
        assertTrue(SafariStats.of(Tree.parse("{" + hunting + "}")).weight() < 0, "sem as capturas");
        assertTrue(SafariStats.of(Tree.parse("{" + kills + "}")).weight() < 0, "sem a skill");
        SafariStats odd = SafariStats.of(Tree.parse("{" + kills + "," + hunting + ",\"safari\":{" + found + "}}"));
        assertTrue(odd.weight() < 0, "há brilhantes, mas não o total");
    }

    /** Cada meta como no original: id, raridade e número. Uma troca sem querer muda esta conta. */
    @Test
    void theGoalsAreTheOnesOfTheOriginal() {
        java.util.zip.CRC32 sum = new java.util.zip.CRC32();
        for (Goal g : SafariGoals.all()) sum.update((g.id() + g.tier() + g.measure() + g.goal() + g.secret() + ";").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(1501072721L, sum.getValue());
    }
}
