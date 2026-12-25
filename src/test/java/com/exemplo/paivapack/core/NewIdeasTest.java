package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Ready.Verdict;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NewIdeasTest {
    private static final long DAY = 86_400;
    private static final long START = 1_782_691_200L; // 29/06/2026

    @BeforeEach
    void portuguese() { Words.use("pt", "pt_br"); }

    /** Um preço por dia: a média das 24 horas, em que passam mais de dois meses do SkyBlock. */
    private static List<Cofl.Point> days(int count, java.util.function.IntToDoubleFunction part, double growth) {
        List<Cofl.Point> all = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long time = START + i * DAY;
            double sum = 0;
            for (int hour = 0; hour < 24; hour++) sum += part.applyAsDouble(SkyTime.month((time + hour * 3600L) * 1000));
            double price = 1000 * Math.pow(growth, i) * sum / 24;
            all.add(new Cofl.Point(time, price, price, price, 1));
        }
        return all;
    }

    @Test
    void seasonFindsTheCheapMonth() {
        SeasonPrice.Best best = SeasonPrice.of(days(179, m -> m == 1 ? 0.7 : m == 7 ? 1.3 : 1, 1));
        assertNotNull(best);
        assertEquals(1, best.cheap());
        assertEquals(7, best.dear());
        assertTrue(best.low() < 0.95 && best.high() > 1.05, "" + best);
        assertNull(SeasonPrice.of(days(179, m -> 1, 1.01)), "um item que só sobe não tem época");
        assertNull(SeasonPrice.of(days(29, m -> m == 1 ? 0.7 : 1, 1)), "um mês é pouco para dizer");
        assertNull(SeasonPrice.of(List.of()));
    }

    @Test
    void monthsOfTheYear() {
        assertEquals(0, SkyTime.month(SkyTime.EPOCH));
        assertEquals(11, SkyTime.month(SkyTime.EPOCH - 1));
        assertEquals(0, SkyTime.monthIn(0, SkyTime.EPOCH + 5));
        assertEquals(SkyTime.YEAR / 12, SkyTime.monthIn(1, SkyTime.EPOCH));
        assertEquals(1, SkyTime.monthIn(0, SkyTime.EPOCH - 1));
        assertEquals("Spring", SkyTime.monthName(1));
        assertEquals("Late Winter (Season of Jerry)", SkyTime.monthName(11));
    }

    @Test
    void awayKeepsAndCompares() {
        AwayBook book = AwayBook.fromText(new AwayBook(5, Map.of("A", new AwayBook.Had(10, 1_000_000), "B", new AwayBook.Had(1, 1000), "C", new AwayBook.Had(3, 500_000))).toText() + "torto\tx\ty\n");
        assertEquals(5, book.when());
        var moves = book.moves(id -> switch (id) { case "A" -> 1_200_000; case "B" -> 9000; default -> 0; });
        assertEquals(1, moves.size(), "B é pouco dinheiro e C ficou sem preço");
        assertEquals(2_000_000, moves.getFirst().gain(), 0.1);
        assertEquals(2_008_000, book.total(id -> switch (id) { case "A" -> 1_200_000; case "B" -> 9000; default -> 0; }), 0.1);
        assertNull(AwayBook.fromText(""));
    }

    @Test
    void changesBetweenLists() throws Exception {
        Catalog old = Catalog.parse(new StringReader("{\"items\":[{\"id\":\"S\",\"name\":\"Sword\",\"tier\":\"RARE\",\"npc_sell_price\":10,\"stats\":{\"DAMAGE\":100,\"STRENGTH\":5}}]}"));
        Catalog now = Catalog.parse(new StringReader("{\"items\":[{\"id\":\"S\",\"name\":\"Sword\",\"tier\":\"EPIC\",\"npc_sell_price\":4,\"stats\":{\"DAMAGE\":120}},{\"id\":\"N\",\"name\":\"New\"}]}"));
        assertEquals(List.of(), ItemChange.between(old, Catalog.fromText(old.toText()), 1), "guardar e ler não muda nada");
        List<ItemChange> all = ItemChange.between(old, now, 20);
        assertEquals(List.of("O NPC paga", "Raridade", "Damage", "Strength", "Item novo"), all.stream().map(ItemChange::title).toList());
        assertEquals("10 para 4", all.get(0).value());
        assertEquals(-1, all.get(0).better());
        assertEquals("Rare para Epic", all.get(1).value());
        assertEquals("100 para 120", all.get(2).value());
        assertEquals("5 para nada", all.get(3).value());
        assertEquals(all, ItemChange.fromText(ItemChange.toText(all) + "lixo\n"));
        assertEquals(5, ItemChange.join(all, List.of(new ItemChange(-40, "V", "Velho", "npc", "1", "2")), 20).size());
    }

    /** Machado e outros, 2009: como cada tipo de daltonismo vê uma cor. */
    private static double apart(int a, int b, double[] eye) {
        double sum = 0;
        double[] x = seen(a, eye);
        double[] y = seen(b, eye);
        for (int i = 0; i < 3; i++) sum += (x[i] - y[i]) * (x[i] - y[i]);
        return 100 * Math.sqrt(sum);
    }

    private static double[] seen(int rgb, double[] eye) {
        double[] in = new double[3];
        for (int i = 0; i < 3; i++) {
            double c = (rgb >> (16 - 8 * i) & 255) / 255.0;
            in[i] = c > 0.04045 ? Math.pow((c + 0.055) / 1.055, 2.4) : c / 12.92;
        }
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) out[i] = Math.max(0, eye[3 * i] * in[0] + eye[3 * i + 1] * in[1] + eye[3 * i + 2] * in[2]);
        double l = Math.cbrt(0.4122214708 * out[0] + 0.5363325363 * out[1] + 0.0514459929 * out[2]);
        double m = Math.cbrt(0.2119034982 * out[0] + 0.6806995451 * out[1] + 0.1073969566 * out[2]);
        double s = Math.cbrt(0.0883024619 * out[0] + 0.2817188376 * out[1] + 0.6299787005 * out[2]);
        return new double[] {0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s, 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s, 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s};
    }

    @Test
    void colorsStayApartForEachEye() {
        double[] protan = {0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998};
        double[] deutan = {0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.01182, 0.04294, 0.968881};
        double[] tritan = {1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.3039};
        String[] tiers = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL"};
        record Eye(ColorSight mode, double[] eye) { }
        for (Eye e : List.of(new Eye(ColorSight.RED_GREEN, protan), new Eye(ColorSight.RED_GREEN, deutan), new Eye(ColorSight.BLUE_YELLOW, tritan))) {
            assertTrue(apart(e.mode.see(0x9BE8BF), e.mode.see(0xFF8A8A), e.eye) > 20, "bom e ruim");
            for (int i = 0; i < tiers.length; i++) for (int j = i + 1; j < tiers.length; j++) {
                double d = apart(e.mode.see(Rarity.soft(tiers[i])), e.mode.see(Rarity.soft(tiers[j])), e.eye);
                assertTrue(d >= 6, e.mode + ": " + tiers[i] + " e " + tiers[j] + " ficam a " + d);
            }
        }
        assertEquals(0x9BE8BF, ColorSight.NORMAL.see(0x9BE8BF));
        assertEquals(0x123456, ColorSight.RED_GREEN.see(0x123456));
    }

    @Test
    void slayerReadiness() {
        Ready.Boss b = Ready.boss("Revenant Horror IV", List.of("Deadly", "Health: 1,500,000❤", "Damage: 400 per second", "Reward: 500 XP"));
        assertEquals(new Ready.Boss("Revenant Horror IV", 1_500_000, 400), b);
        assertNull(Ready.boss("Revenant Horror", List.of("Health: 5❤")));
        assertNull(Ready.boss("Revenant Horror IV", List.of("Slay it")));
        assertEquals(Verdict.EASY, Ready.fight(1_500_000, 400, 50_000, 20_000).verdict());
        assertEquals(Verdict.CAREFUL, Ready.fight(1_500_000, 400, 15_000, 20_000).verdict());
        assertEquals(Verdict.NOT_YET, Ready.fight(1_500_000, 400, 5_000, 20_000).verdict());
        assertEquals(Verdict.NOT_YET, Ready.fight(1_500_000, 10_000, 50_000, 20_000).verdict(), "morre em dois segundos");
        assertEquals(Verdict.EASY, Ready.fight(1_500_000, 0, 50_000, 0).verdict(), "sem saber a vida, só o tempo conta");
        assertEquals(Verdict.UNKNOWN, Ready.fight(1_500_000, 400, 0, 20_000).verdict());
        assertEquals(140, Ready.learn(100, 200), 0.01);
        assertEquals(200, Ready.learn(0, 200), 0.01);
    }

    private static RunLog.Run run(String floor, int score, int falls) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.score = score;
        r.time = 300_000;
        for (int i = 0; i < falls; i++) r.falls.add(new RunLog.Fall("Eu", "x", 1));
        r.falls.add(new RunLog.Fall("Outro", "x", 1));
        return r;
    }

    @Test
    void floorReadiness() {
        List<RunLog.Run> log = new ArrayList<>();
        for (int i = 0; i < 4; i++) log.add(run("F5", 285, 0));
        log.add(run("F6", 200, 3));
        assertEquals(Verdict.EASY, Ready.floor(log, "F5", "Eu").verdict());
        assertEquals(0, Ready.floor(log, "F5", "Eu").deaths(), 0.01, "a morte dos outros não conta");
        Ready.Floor next = Ready.floor(log, "F6", "Eu");
        assertEquals(Verdict.CAREFUL, next.verdict(), "uma corrida só não decide");
        assertEquals("F5", next.from());
        assertEquals(Verdict.UNKNOWN, Ready.floor(log, "M3", "Eu").verdict());
        for (int i = 0; i < 3; i++) log.add(run("F6", 200, 3));
        assertEquals(Verdict.NOT_YET, Ready.floor(log, "F6", "Eu").verdict());
        assertEquals(Verdict.NOT_YET, Ready.floor(log, "F7", "Eu").verdict());
    }

    @Test
    void nagsAreServerLinesThatRepeat() {
        int key = Nag.key("You have 1,250 unclaimed Bits! Click here to claim them.");
        assertNotEquals(0, key);
        assertEquals(key, Nag.key("You have 900 unclaimed Bits! Click here to claim them."));
        assertEquals(0, Nag.key("[MVP+] Leo: click here to claim"));
        assertEquals(0, Nag.key("[120] ♫ [MVP++] Leo: my stash is full"));
        assertEquals(0, Nag.key("Party > [VIP] Bia: claim it"));
        assertEquals(0, Nag.key("RARE DROP! Judgement Core"));
        Nag nag = new Nag();
        assertFalse(nag.tires(key, 1));
        assertFalse(nag.tires(key, 1000), "junto com a primeira");
        assertFalse(nag.tires(key, 100_000));
        assertTrue(nag.tires(key, 200_000));
        assertFalse(nag.tires(key, 300_000), "o botão aparece uma vez");
    }

    private static Tree sample() throws Exception {
        try (var in = new InputStreamReader(NewIdeasTest.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json"), StandardCharsets.UTF_8)) {
            return Tree.parse(new java.io.BufferedReader(in).lines().collect(java.util.stream.Collectors.joining("\n"))).at("member");
        }
    }

    @Test
    void nextStepPicksWhatLags() throws Exception {
        List<NextStep.Step> steps = NextStep.of(sample(), null, null);
        assertTrue(steps.size() >= 3, "" + steps);
        for (NextStep.Step s : steps) {
            assertTrue(s.part() >= 0 && s.part() < 1, "" + s);
            assertFalse(s.todo().isBlank() || s.why().isBlank(), "" + s);
        }
        assertTrue(steps.stream().noneMatch(s -> s.key().equals("hotm")), "HotM 10 já está cheio");
        Tree weak = Tree.parse("{\"api\":{\"inventories\":true,\"skills\":true},\"stats\":{\"accessories\":{\"highestMagicalPower\":60},\"skills\":{\"average\":45,\"levels\":{\"combat\":{\"level\":50}}},\"dungeons\":{\"catacombsLevel\":38},\"mining\":{\"hotmLevel\":7}}}");
        assertEquals("power", NextStep.of(weak, null, null).getFirst().key(), "" + NextStep.of(weak, null, null));
        assertEquals("slayer", NextStep.of(weak, null, null).get(1).key(), "" + NextStep.of(weak, null, null));
    }

    @Test
    void nextStepAddsUpTheCheapestAccessories() throws Exception {
        Tree weak = Tree.parse("{\"api\":{\"inventories\":true},\"stats\":{\"accessories\":{\"highestMagicalPower\":60,\"owned\":[\"C\"]}}}");
        Catalog all = Catalog.parse(new StringReader("{\"items\":[{\"id\":\"A\",\"name\":\"Anel\",\"tier\":\"LEGENDARY\",\"category\":\"ACCESSORY\"},{\"id\":\"B\",\"name\":\"Bracelete\",\"tier\":\"LEGENDARY\",\"category\":\"ACCESSORY\"},"
                + "{\"id\":\"C\",\"name\":\"Colar\",\"tier\":\"LEGENDARY\",\"category\":\"ACCESSORY\"},{\"id\":\"D\",\"name\":\"Dedal\",\"tier\":\"LEGENDARY\",\"category\":\"ACCESSORY\"}]}"));
        NextStep.Step power = NextStep.of(weak, Prices.parse("{\"products\":{}}", "{\"A\":5000000,\"B\":2000000,\"C\":1000}"), all).getFirst();
        assertEquals("Comprar 2 acessórios: +32 de poder", power.todo(), "o que ele já tem e o que ninguém vende ficam de fora");
        assertEquals(7_000_000, power.cost(), 1);
        assertTrue(power.why().endsWith("Comece por Bracelete."), power.why());
    }

    @Test
    void damageGapPutsTheBiggestFirst() throws Exception {
        Tree a = Tree.parse("{\"stats\":{\"skills\":{\"levels\":{\"combat\":{\"level\":24}}},\"accessories\":{\"highestMagicalPower\":1000,\"selectedPower\":\"bloody\"}}}");
        Tree b = Tree.parse("{\"stats\":{\"skills\":{\"levels\":{\"combat\":{\"level\":50}}},\"accessories\":{\"highestMagicalPower\":1010,\"selectedPower\":\"silky\"}},\"pets\":[{\"type\":\"TIGER\",\"level\":100,\"active\":true}]}");
        PlayerCompare.Group g = DamageGap.of(a, b, "Leo", "Bia", null, null);
        assertEquals("Nível de Combat", g.rows().getFirst().label());
        assertEquals("50  +53%", g.rows().getFirst().right());
        assertEquals(1, g.rows().getFirst().winner());
        assertTrue(g.rows().stream().anyMatch(r -> r.label().equals("Pet, Bia") && r.right().equals("[100] Tiger")), "" + g);
        assertNull(DamageGap.of(Tree.parse("{}"), Tree.parse("{}"), "Leo", "Bia", null, null));
        assertEquals(3.1, DamageGap.combat(60), 1e-9);
    }
}
