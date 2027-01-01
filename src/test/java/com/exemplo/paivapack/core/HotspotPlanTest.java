package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SafariList.Biome;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class HotspotPlanTest {
    private static String read(String body) {
        var c = HotspotPlan.read("Ana", body);
        return c == null ? "-" : c.real().label + (c.mod() ? " mod" : "") + (c.wins() < 0 ? "" : " " + c.wins()) + (c.likes().isEmpty() ? "" : " " + c.likes().getFirst().label);
    }

    @Test
    void whatPeopleWrite() {
        assertEquals("Icy mod 2 Haunted", read("[PaivaSky] " + HotspotPlan.write(Biome.ICY, "HIFC", 2)));
        assertEquals("Cavern mod", read("[SM] Hotspot: Cavern"));
        for (String s : List.of("forest", "F", "im forest", "for", "HOTSPOT! Your Hunting Hotspot is the Forest Biome!")) assertEquals("Forest", read(s), s);
        for (String s : List.of("ice", "i", "cav", "haunt")) assertNotEquals("-", read(s), s);
        for (String s : List.of("forest ou icy", "who is forest?", "forest done", "go to icy", "!icy", "x", "iced", "before", "", "[SM] Hotspot: Praia", "[PaivaSky] forest")) assertEquals("-", read(s), s);
    }

    @Test
    void theOrderIsAlwaysWhole() {
        assertEquals("IFHC IFHC IFHC HCIF", HotspotPlan.order(null) + " " + HotspotPlan.order("IIFH") + " " + HotspotPlan.order("IFHX") + " " + HotspotPlan.order("hcif"));
        assertEquals("IHFC", HotspotPlan.raise("IFHC", Biome.HAUNTED));
        assertEquals("IFHC", HotspotPlan.raise("IFHC", Biome.ICY));
    }

    private static HotspotPlan.Claim claim(String who, Biome b, boolean mod, int wins, String likes) { return new HotspotPlan.Claim(who, b, mod, wins, likes.isEmpty() ? List.of() : HotspotPlan.likes(likes)); }

    @Test
    void whoKeepsADisputedBiome() {
        // Menos vitórias, depois quem tem o mod, depois quem mais quer, depois o nome
        assertEquals("{Ana=ICY, Beto=FOREST}", new java.util.TreeMap<>(HotspotPlan.share(List.of(claim("Beto", Biome.ICY, true, 1, "IFHC"), claim("Ana", Biome.ICY, false, 0, "")))).toString());
        assertEquals("{Ana=FOREST, Beto=ICY}", new java.util.TreeMap<>(HotspotPlan.share(List.of(claim("Beto", Biome.ICY, true, 0, "CHFI"), claim("Ana", Biome.ICY, false, 0, "")))).toString());
        assertEquals("{Ana=CAVERN, Beto=ICY}", new java.util.TreeMap<>(HotspotPlan.share(List.of(claim("Beto", Biome.ICY, true, 0, "IFHC"), claim("Ana", Biome.ICY, true, 0, "CIFH")))).toString());
        assertEquals("{Ana=ICY, Beto=HAUNTED}", new java.util.TreeMap<>(HotspotPlan.share(List.of(claim("Beto", Biome.ICY, true, 0, "IHFC"), claim("Ana", Biome.ICY, true, 0, "IFHC")))).toString());
    }

    @Test
    void anyOrderOfArrivalGivesTheSamePlan() {
        Random r = new Random(7);
        for (int n = 0; n < 500; n++) {
            List<HotspotPlan.Claim> all = new ArrayList<>();
            for (String who : List.of("Ana", "Beto", "Caio", "Dora")) {
                List<String> o = new ArrayList<>(List.of("I", "F", "H", "C"));
                Collections.shuffle(o, r);
                all.add(claim(who, Biome.values()[r.nextInt(4)], r.nextBoolean(), r.nextInt(3), r.nextBoolean() ? String.join("", o) : ""));
            }
            Map<String, Biome> once = HotspotPlan.share(all);
            assertEquals(4, once.size());
            assertEquals(4, once.values().stream().distinct().count(), "um bioma para cada um");
            Collections.shuffle(all, r);
            assertEquals(once, HotspotPlan.share(all));
        }
    }

    @Test
    void waitsForEveryoneOrHalfAMinute() {
        List<String> party = List.of("Eu", "Ana", "Beto");
        HotspotPlan p = new HotspotPlan();
        p.heard("Ana", "ice", 95_000);
        p.begin(100_000);
        p.mine("Eu", Biome.ICY, "FIHC", 101_000);
        assertTrue(p.plan(party, 102_000).isEmpty());
        assertEquals(2, p.plan(party, 130_001).size());
        p.heard("Beto", "forest", 129_000);
        assertEquals(3, p.plan(party, 129_000).size());
        p.heard("Beto", "cav", 131_000);
        assertEquals(Biome.FOREST, p.claim("beto").real(), "depois dos 30 segundos já é outra conversa");
        p.heard("Eu", "forest", 110_000);
        assertEquals(Biome.ICY, p.claim("eu").real(), "o que o servidor disse vale mais");
        assertTrue(p.plan(List.of("Eu"), 140_000).isEmpty(), "sozinho não há o que dividir");
    }

    @Test
    void whoWonLastTimeGivesWay() {
        List<String> party = List.of("Eu", "Ana");
        HotspotPlan p = new HotspotPlan();
        String got = "";
        for (int run = 0; run < 4; run++) {
            long at = 1_000_000L * (run + 1);
            p.begin(at);
            p.mine("Eu", Biome.ICY, "IFHC", at);
            p.heard("Ana", "[PaivaSky] " + HotspotPlan.write(Biome.ICY, "IFHC", p.wins("Ana")), at);
            got += p.plan(party, at).get("Eu") == Biome.ICY ? "eu " : "ana ";
            p.plan(party, at + 1);
        }
        assertEquals("ana eu ana eu ", got);
        assertEquals("2 2", p.wins("Eu") + " " + p.wins("Ana"));
        assertEquals(4, p.runs());
        // Mudou o grupo: a conta recomeça, e a divisão é refeita
        p.heard("Beto", "forest", 4_000_005);
        var three = p.plan(List.of("Eu", "Ana", "Beto"), 4_000_010);
        assertEquals(3, three.size());
        assertEquals("0 0", p.wins("Eu") + " " + p.wins("Ana"));
        assertTrue(p.runs() <= 1, "outro grupo conta do zero");
    }
}
