package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Hotm.Build;
import com.exemplo.paivapack.core.Hotm.Plan;
import com.exemplo.paivapack.core.Hotm.State;
import com.exemplo.paivapack.core.Hotm.Tree;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HotmTest {
    private static final Tree TREE = tree();

    private static Tree tree() {
        try (var in = HotmTest.class.getResourceAsStream("/assets/paivapack/dados/hotm.txt")) {
            return Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Build build(Object... pairs) {
        Build b = new Build();
        for (int i = 0; i < pairs.length; i += 2) b.want.put((String) pairs[i], (Integer) pairs[i + 1]);
        return b;
    }

    private static State state(long mithril, long gemstone, long glacite, int tokens, Object... levels) {
        State s = new State();
        s.free.putAll(Map.of("Mithril", mithril, "Gemstone", gemstone, "Glacite", glacite));
        s.tokens = tokens;
        TREE.perks().keySet().forEach(n -> s.level.put(n, 0));
        for (int i = 0; i < levels.length; i += 2) s.level.put((String) levels[i], (Integer) levels[i + 1]);
        return s;
    }

    private static long total(String perk) {
        var p = TREE.perks().get(perk);
        long all = 0;
        for (int i = 1; i <= p.max(); i++) all += TREE.cost(p, i);
        return all;
    }

    /** Os totais que a wiki publica. */
    @Test
    void theTableIsTheOneInForce() {
        assertEquals(46, TREE.perks().size());
        assertEquals(1_758_267, total("Mining Speed"));
        assertEquals(2_114_821, total("Mining Fortune"));
        assertEquals(93_838, total("Quick Forge"));
        assertEquals(945_621, total("Subterranean Fisher"));
        assertEquals(6_646_936, total("Mole"));
        assertEquals(4_705_857, total("Mining Master"));
        assertEquals(2_423_618, total("Gifts from the Departed"));
        long[] all = new long[3];
        for (var p : TREE.perks().values()) for (int i = 1; i <= p.max(); i++) if (TREE.cost(p, i) > 0) all[Hotm.TYPES.indexOf(TREE.type(p, i))] += TREE.cost(p, i);
        assertEquals(12_808_220, all[0]);
        assertEquals(32_550_666, all[1]);
        assertEquals(37_479_533, all[2]);
    }

    /** H1: o déficit, o prazo e o token que continua faltando. */
    @Test
    void theMissingPowderAndTheMissingToken() {
        Tree t = Tree.parse("P|A|0|1|1|Gemstone|0|0\nP|B|0|2|1|Gemstone|0|0|900000");
        State s = new State();
        s.level.putAll(Map.of("A", 1, "B", 0));
        s.free.put("Gemstone", 300_000L);
        s.tokens = 0;
        Plan p = Hotm.plan(t, s, build("B", 1), false);
        assertEquals(600_000, p.missing().get("Gemstone"));
        assertEquals(1, p.short_());
        assertEquals(4, PowderPace.time(p.missing(), List.of(Map.of("Gemstone", 150_000.0)), List.of("a")).hours(), 1e-9);
    }

    /** H2. */
    @Test
    void whatIsGainedTogetherIsNotAdded() {
        Map<String, Long> missing = Map.of("Mithril", 600_000L, "Gemstone", 200_000L);
        assertEquals(4, PowderPace.time(missing, List.of(Map.of("Mithril", 150_000.0, "Gemstone", 100_000.0)), List.of("a")).hours(), 1e-9);
        var split = PowderPace.time(missing, List.of(Map.of("Mithril", 150_000.0), Map.of("Gemstone", 100_000.0)), List.of("a", "b"));
        assertEquals(6, split.hours(), 1e-9);
        assertEquals(4, split.each().get("a"), 1e-9);
        assertTrue(Double.isNaN(PowderPace.time(missing, List.of(Map.of("Mithril", 150_000.0)), List.of("a")).hours())); // sem produção, sem prazo
        // Um lugar que dá os dois ganha dos dois separados
        assertEquals(4, PowderPace.time(missing, List.of(Map.of("Mithril", 150_000.0), Map.of("Gemstone", 100_000.0), Map.of("Mithril", 150_000.0, "Gemstone", 50_000.0)), List.of("a", "b", "c")).hours(), 1e-9);
    }

    /** H3. */
    @Test
    void aSharedPerkIsPaidOnce() {
        Tree t = Tree.parse("P|Raiz|1|1|1|Mithril|0|0\nP|Comum|1|2|1|Mithril|0|0|20000\nP|Um|0|2|1|Mithril|0|0|40000\nP|Dois|2|2|1|Mithril|0|0|60000");
        State s = new State();
        s.level.putAll(Map.of("Raiz", 1, "Comum", 0, "Um", 0, "Dois", 0));
        s.free.put("Mithril", 0L);
        s.tokens = 9;
        Plan p = Hotm.plan(t, s, build("Um", 1, "Dois", 1), false);
        assertEquals(120_000, p.missing().get("Mithril"));
        assertEquals(List.of("Comum"), p.path());
        assertEquals(3, p.tokens());
        s.level.put("Comum", 1);
        assertEquals(100_000, Hotm.plan(t, s, build("Um", 1, "Dois", 1), false).missing().get("Mithril"));
    }

    /** H4. */
    @Test
    void oneGainCountsOnceAndARefundIsNotIncome() {
        PowderPace pace = new PowderPace();
        List<PowderPace.Session> all = new ArrayList<>();
        long now = 0;
        pace.balance(all, Map.of("Gemstone", 100_000L), "Mina", false, null, now);
        pace.balance(all, Map.of("Gemstone", 100_100L), "Mina", false, null, now += 60_000); // abre o relógio
        pace.chat(all, "Gemstone", 10_000, "Mina", false, now += 60_000);
        pace.balance(all, Map.of("Gemstone", 110_100L), "Mina", false, null, now += 2000);
        assertEquals(10_000, all.getFirst().got.get("Gemstone"));
        pace.reset(now += 1000);
        pace.balance(all, Map.of("Gemstone", 610_100L), "Mina", false, null, now += 1000);
        pace.balance(all, Map.of("Gemstone", 610_100L), "Mina", false, null, now += 30_000);
        assertEquals(10_000, all.getFirst().got.get("Gemstone"));
        pace.balance(all, Map.of("Gemstone", 20_100L), "Mina", false, null, now += 1000); // gastou
        pace.balance(all, Map.of("Gemstone", 25_100L), "Mina", false, null, now += 1000);
        assertEquals(15_000, all.getFirst().got.get("Gemstone"));
    }

    @Test
    void idleTimeAndDoublePowderStayOut() {
        PowderPace pace = new PowderPace();
        List<PowderPace.Session> all = new ArrayList<>();
        long value = 0;
        long now = 0;
        for (int i = 0; i < 21; i++) pace.balance(all, Map.of("Mithril", value += 1000), "Mina", false, null, now += 30_000);
        for (int i = 0; i < 21; i++) pace.balance(all, Map.of("Mithril", value += 2000), "Mina", true, null, now += 30_000);
        pace.balance(all, Map.of("Mithril", value += 9000), "Mina", false, null, now += 3_600_000);
        var m = PowderPace.methods(all);
        assertEquals(1, m.size());
        assertEquals(120_000, m.getFirst().hour().get("Mithril"), 1);
    }

    /** O bônus do dia sai da conta uma vez; no mesmo dia, o mesmo tanto já é ganho de verdade. */
    @Test
    void theDailyBonusIsNotThePace() {
        PowderPace pace = new PowderPace();
        List<PowderPace.Session> all = new ArrayList<>();
        Map<String, String> taken = new java.util.TreeMap<>();
        var daily = new PowderPace.Daily(5000, true, "", "27", taken);
        pace.balance(all, Map.of("Mithril", 0L), "Mina", false, daily, 0);
        pace.balance(all, Map.of("Mithril", 10L), "Mina", false, daily, 30_000);
        pace.balance(all, Map.of("Mithril", 5110L), "Mina", false, daily, 60_000);
        assertEquals(100, all.getFirst().got.get("Mithril"));
        pace.balance(all, Map.of("Mithril", 10_110L), "Mina", false, daily, 90_000);
        assertEquals(5100, all.getFirst().got.get("Mithril"));
    }

    /** Sem o saldo à vista, o chat é a única fonte. */
    @Test
    void theChatCountsWhenTheBalanceIsHidden() {
        PowderPace pace = new PowderPace();
        List<PowderPace.Session> all = new ArrayList<>();
        pace.chat(all, "Gemstone", 10, "Mina", false, 0);
        pace.chat(all, "Gemstone", 800, "Mina", false, 30_000);
        assertEquals(800, all.getFirst().got.get("Gemstone"));
    }

    @Test
    void theAnswerNamesTheNextStep() {
        State s = state(0, 0, 0, 1, "Mining Speed", 1, "Mining Fortune", 1, "Efficient Miner", 1, "Mole", 1);
        var method = new PowderPace.Method("hollows", Map.of("Gemstone", 100.0), 1, 3, Map.of("Gemstone", 50.0), Map.of("Gemstone", 200.0));
        var a = Hotm.answer(TREE, s, build("Gem Lover", 2, "Mole", 1), false, List.of(method));
        assertEquals("Gem Lover", a.next());
        assertEquals(0.81, a.time().hours(), 1e-9);
        assertEquals(1.62, a.slow(), 1e-9);
        assertEquals(0.405, a.quick(), 1e-9);
        assertEquals(0.81, a.alone().get("hollows"), 1e-9);
        assertEquals("Mole", Hotm.answer(TREE, s, build("Mole", 3), false, List.of()).next());
        assertTrue(Double.isNaN(Hotm.answer(TREE, s, build("Mole", 3), false, List.of()).time().hours()));
        assertEquals("Mining Speed", Hotm.answer(TREE, s, build("Mole", 3), true, List.of()).next());
    }

    @Test
    void afterTheResetTheBalanceIsWhole() {
        State s = state(100, 0, 0, 1, "Mining Speed", 9, Hotm.CORE, 3);
        s.back.put("Mithril", 900L);
        s.backTokens = 4;
        Hotm.wiped(s);
        assertEquals(0, s.level.get("Mining Speed"));
        assertEquals(3, s.level.get(Hotm.CORE));
        assertEquals(1000, s.free.get("Mithril"));
        assertEquals(5, s.tokens);
        assertEquals(0, s.back.get("Mithril"));
    }

    @Test
    void theBuildStartsFromWhatWasPaid() {
        State s = state(1_000_000, 0, 0, 3, "Mining Speed", 50, "Mining Fortune", 10, "Efficient Miner", 1, "Mole", 1);
        Plan p = Hotm.plan(TREE, s, build("Mining Fortune", 12, "Mining Speed", 50, "Gem Lover", 2), false);
        var fortune = TREE.perks().get("Mining Fortune");
        assertEquals(fortune.cost(11) + fortune.cost(12), p.cost().get("Mithril"));
        assertEquals(81, p.missing().get("Gemstone"));
        assertEquals(0, p.missing().get("Mithril"));
        assertEquals(1, p.tokens()); // Gem Lover encosta no Mole
        assertTrue(p.path().isEmpty());
        assertEquals(4, p.tier());
        assertFalse(p.paid());
        assertTrue(Hotm.plan(TREE, s, build("Mining Speed", 50), false).each().isEmpty());
    }

    @Test
    void theResetKeepsTheCoreAndGivesTheRestBack() {
        State s = state(1000, 2000, 0, 2, "Mining Speed", 50, "Mining Fortune", 1, "Efficient Miner", 1, "Mole", 1, Hotm.CORE, 4);
        s.back.putAll(Map.of("Mithril", 1_758_267L, "Gemstone", 0L, "Glacite", 0L));
        s.backTokens = 4;
        Build b = build("Mining Speed", 2, Hotm.CORE, 5);
        Plan now = Hotm.plan(TREE, s, b, false);
        assertEquals(300_000, now.cost().get("Gemstone"));
        assertEquals(3, now.spare()); // o nível 5 do Core dá um token
        Plan after = Hotm.plan(TREE, s, b, true);
        assertEquals(27, after.cost().get("Mithril"));
        assertEquals(1_759_267, after.have().get("Mithril"));
        assertEquals(300_000, after.cost().get("Gemstone")); // o que já foi pago no Core não volta nem se paga de novo
        assertEquals(1, after.tokens());
        assertEquals(7, after.spare());
        s.backTokens = -1;
        assertEquals(-1, Hotm.plan(TREE, s, b, true).spare());
    }

    /** O caminho exato contra a força bruta: todos os conjuntos de perks em árvores pequenas. */
    @Test
    void thePathIsTheShortest() {
        Random dice = new Random(7);
        StringBuilder text = new StringBuilder();
        for (int y = 1; y <= 4; y++) for (int x = 0; x < 4; x++) if (y > 1 || x == 1) text.append("P|").append((char) ('a' + x)).append(y).append('|').append(x).append('|').append(y).append("|1|Mithril|0|0\n");
        for (int round = 0; round < 60; round++) {
            List<String> lines = new ArrayList<>(List.of(text.toString().split("\n")));
            lines.removeIf(l -> !l.startsWith("P|b1") && dice.nextInt(5) == 0);
            Tree t = Tree.parse(String.join("\n", lines));
            List<String> names = List.copyOf(t.perks().keySet());
            Set<String> asked = new HashSet<>();
            for (int i = 0; i < 1 + dice.nextInt(4); i++) asked.add(names.get(dice.nextInt(names.size())));
            int best = Integer.MAX_VALUE;
            for (int set = 0; set < 1 << names.size(); set++) {
                if (Integer.bitCount(set) >= best) continue;
                Set<String> in = new HashSet<>();
                for (int i = 0; i < names.size(); i++) if ((set >> i & 1) != 0) in.add(names.get(i));
                if (in.containsAll(asked) && linked(t, in)) best = in.size();
            }
            Build b = new Build();
            asked.forEach(n -> b.want.put(n, 1));
            State s = new State();
            names.forEach(n -> s.level.put(n, 0));
            if (best == Integer.MAX_VALUE) continue; // sem ligação possível
            Plan p = Hotm.plan(t, s, b, false);
            assertEquals(best, p.tokens(), "rodada " + round + " " + asked + " por " + p.path());
            Set<String> mine = new HashSet<>(asked);
            mine.addAll(p.path());
            assertTrue(linked(t, mine), "não liga: " + mine);
        }
    }

    private static boolean linked(Tree t, Set<String> in) {
        if (!in.contains("b1")) return false;
        Set<String> seen = new HashSet<>(Set.of("b1"));
        for (boolean moved = true; moved; ) {
            moved = false;
            for (String n : in) {
                if (seen.contains(n)) continue;
                var p = t.perks().get(n);
                for (String o : seen) {
                    var q = t.perks().get(o);
                    if (Math.abs(p.x() - q.x()) + Math.abs(p.tier() - q.tier()) == 1) {
                        seen.add(n);
                        moved = true;
                        break;
                    }
                }
                if (moved) break;
            }
        }
        return seen.size() == in.size();
    }

    @Test
    void anotherWayIsOffered() {
        State s = state(0, 0, 0, 9, "Mining Speed", 1, "Mining Fortune", 1, "Efficient Miner", 1, "Mole", 1);
        Build b = build("Old-School", 1, "Blockhead", 1);
        Plan p = Hotm.plan(TREE, s, b, false);
        assertEquals(4, p.tokens());
        assertFalse(Hotm.others(TREE, s, b, false).isEmpty());
        for (List<String> way : Hotm.others(TREE, s, b, false)) assertFalse(way.equals(p.path()));
    }

    @Test
    void manyGoalsStillConnect() {
        State s = state(0, 0, 0, 0);
        Build b = new Build();
        for (var p : TREE.perks().values()) if ((p.x() + p.tier()) % 2 == 0) b.want.put(p.name(), 1);
        Plan p = Hotm.plan(TREE, s, b, true);
        assertFalse(p.exact());
        assertTrue(p.tokens() >= b.want.size() - 1 && p.tokens() <= 45);
    }

    @Test
    void readsTheMenu() {
        State s = new State();
        assertTrue(Hotm.read(TREE, s, "Steady Hand", List.of("Level 81/100", "", "Grants +8.1 Gemstone Spread while", "in the Glacite Mineshafts.", "", "=====[ UPGRADE ]=====", "Level 82/100", "",
                "Cost", "97,634 Glacite Powder", "", "ENABLED", "", "Right-click to disable!")));
        assertEquals(81, s.level.get("Steady Hand"));
        // Com o bônus de um nível o número escrito muda, mas o próximo custo não
        Hotm.read(TREE, s, "Steady Hand", List.of("Level 82/100", "", "Cost", "97,634 Glacite Powder", "", "DISABLED"));
        assertEquals(81, s.level.get("Steady Hand"));
        assertTrue(s.off.contains("Steady Hand"));
        assertTrue(s.odd.isEmpty());
        Hotm.read(TREE, s, "Steady Hand", List.of("Level 82/100", "", "Cost", "99,999 Glacite Powder"));
        assertEquals(99_999, s.odd.get("Steady Hand"));
        s.free.put("Glacite", 0L);
        assertEquals(99_999, Hotm.plan(TREE, s, build("Steady Hand", 83), false).missing().get("Glacite")); // vale o preço do menu
        Hotm.read(TREE, s, "Crystalline", List.of("Level 1/50", "", "Increases your chances", "", "Cost", "1 Token of the Mountain", "", "Requires Gifts from the Departed"));
        assertEquals(0, s.level.get("Crystalline"));
        Hotm.read(TREE, s, "Rags to Riches", List.of("Level 51", "", "Grants", "", "ENABLED"));
        assertEquals(50, s.level.get("Rags to Riches"));
        Hotm.read(TREE, s, "Mining Speed Boost", List.of("Pickaxe Ability: Mining Speed Boost", "", "SELECTED"));
        assertEquals(1, s.level.get("Mining Speed Boost"));
        Hotm.read(TREE, s, "Tier 8", List.of("You have unlocked this tier.", "UNLOCKED"));
        Hotm.read(TREE, s, "Tier 9", List.of("Progress"));
        assertEquals(8, s.tier);
        Hotm.read(TREE, s, "Heart of the Mountain", List.of("Token of the Mountain: 3", "", "Mithril Powder: 50,606,540", "  (+1 extra base powder)", "Gemstone Powder: 57,787,481", "Glacite Powder: 28,843,503"));
        Hotm.read(TREE, s, "Reset Heart of the Mountain", List.of("You will be reimbursed with:", "  - 25 Token of the Mountain", "  - 8,742,525 Mithril Powder", "  - 23,580,373 Gemstone Powder", "  - 15,866,179 Glacite Powder"));
        assertEquals(3, s.tokens);
        assertEquals(25, s.backTokens);
        assertEquals(57_787_481, s.free.get("Gemstone"));
        assertEquals(15_866_179, s.back.get("Glacite"));
        assertFalse(Hotm.read(TREE, s, "Close", List.of()));
    }

    @Test
    void whatComesBackRightAfterAResetIsNotIncome() {
        PowderPace pace = new PowderPace();
        List<PowderPace.Session> all = new ArrayList<>();
        pace.balance(all, Map.of("Mithril", 0L), "Mina", false, null, 0);
        pace.balance(all, Map.of("Mithril", 10L), "Mina", false, null, 30_000);
        pace.reset(31_000);
        pace.balance(all, Map.of("Mithril", 200_000L), "Mina", false, null, 32_000);
        pace.balance(all, Map.of("Mithril", 500_000L), "Mina", false, null, 36_000); // a devolução chega em partes
        pace.balance(all, Map.of("Mithril", 500_700L), "Mina", false, null, 60_000);
        assertEquals(700, all.getFirst().got.get("Mithril"));
        assertEquals(List.of(), PowderPace.methods(all), "meio minuto ainda não é um ritmo");
    }
}
