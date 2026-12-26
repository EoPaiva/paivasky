package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.DropList.Got;
import com.exemplo.paivapack.core.DropList.Thing;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DropListTest {
    private static Thing named(String name, String tier) {
        return DropList.all().stream().filter(t -> t.name().equals(name) && t.tier().equals(tier)).findFirst().orElseThrow();
    }

    private static DropLog.Drop drop(String name, String tier, int count, long when) {
        DropLog.Drop d = new DropLog.Drop();
        d.name = name;
        d.tier = tier;
        d.count = count;
        d.when = when;
        return d;
    }

    private static RunLog.Loot chest(long when, String... names) {
        RunLog.Loot loot = new RunLog.Loot();
        loot.when = when;
        for (String n : names) loot.items.add(new RunLog.Thing(n, "", 0));
        return loot;
    }

    @Test
    void everyNumberIsUsedOnce() {
        Set<Integer> numbers = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Thing t : DropList.all()) {
            assertTrue(t.number() > 0 && numbers.add(t.number()), "número repetido: " + t);
            assertTrue(names.add(t.name() + "/" + t.tier()), "nome repetido: " + t);
        }
        assertTrue(DropList.all().size() > 100);
        // O código que os amigos trocam depende destes números
        assertEquals(22, named("Judgement Core", "").number());
        assertEquals(43, named("Necron's Handle", "").number());
        assertEquals(119, named("Slug", "EPIC").number());
    }

    @Test
    void dropsMarkThemselves() {
        DropLog log = new DropLog();
        log.add(drop("Judgement Core", "", 1, 1000));
        log.add(drop("Judgement Core", "", 2, 5000));
        log.add(drop("Scatha", "EPIC", 1, 3000));
        Map<Thing, Got> got = DropList.got(log, List.of(), new Notebook());
        assertEquals(new Got(3, 5000, false), got.get(named("Judgement Core", "")));
        assertEquals(new Got(1, 3000, false), got.get(named("Scatha", "EPIC")));
        assertFalse(got.containsKey(named("Scatha", "LEGENDARY"))); // outra raridade é outro drop
        assertEquals(2, got.size());
    }

    @Test
    void booksOnlyNeedTheName() {
        DropLog log = new DropLog();
        log.add(drop("Enchanted Book (Chimera I)", "", 1, 10));
        log.add(drop("◆ Smite VII", "", 1, 20));
        log.add(drop("Smite VI", "", 1, 30));
        Map<Thing, Got> got = DropList.got(log, List.of(), new Notebook());
        assertEquals(Set.of(named("Chimera", ""), named("Smite VII", "")), got.keySet());
        assertEquals(20, got.get(named("Smite VII", "")).when());
    }

    @Test
    void aSimilarNameIsNotTheItem() {
        DropLog log = new DropLog();
        log.add(drop("Dragon Horn Fragment", "", 1, 10));
        log.add(drop("Smite VIII", "", 1, 10));
        log.add(drop("Warden Heart", "EPIC", 1, 10)); // um pet com o nome de um item
        assertTrue(DropList.got(log, List.of(), new Notebook()).isEmpty());
    }

    @Test
    void dungeonChestsCount() {
        Map<Thing, Got> got = DropList.got(new DropLog(), List.of(chest(700, "Necron's Handle", "Wither Essence x40"), chest(900, "Fifth Master Star x1")), new Notebook());
        assertEquals(new Got(1, 700, false), got.get(named("Necron's Handle", "")));
        assertEquals(new Got(1, 900, false), got.get(named("Fifth Master Star", "")));
        assertEquals(2, got.size());
    }

    @Test
    void theLatestOfBothCounts() {
        DropLog log = new DropLog();
        log.add(drop("Dark Claymore", "", 1, 400));
        assertEquals(new Got(2, 900, false), DropList.got(log, List.of(chest(900, "Dark Claymore")), new Notebook()).get(named("Dark Claymore", "")));
        assertEquals(new Got(2, 400, false), DropList.got(log, List.of(chest(100, "Dark Claymore")), new Notebook()).get(named("Dark Claymore", "")));
    }

    @Test
    void theHandMarksWhatCameBefore() {
        Notebook notes = new Notebook();
        Thing handle = named("Necron's Handle", "");
        DropList.mark(notes, handle, 50);
        assertEquals(new Got(0, 50, true), DropList.got(new DropLog(), List.of(), notes).get(handle));
        // Quando cai de verdade, vale o drop
        DropLog log = new DropLog();
        log.add(drop("Necron's Handle", "", 1, 90));
        assertEquals(new Got(1, 90, false), DropList.got(log, List.of(), notes).get(handle));
        DropList.mark(notes, handle, 60);
        assertTrue(DropList.got(new DropLog(), List.of(), notes).isEmpty()); // marcar de novo desmarca
    }

    @Test
    void theCodeCarriesTheList() {
        Set<Thing> mine = Set.of(named("Beheaded Horror", ""), named("Necron's Handle", ""), named("Slug", "EPIC"));
        String code = DropList.code(mine);
        assertTrue(code.length() <= 60, "tem que caber no chat: " + code);
        assertEquals(mine, DropList.read("  " + code + "\n"));
        assertEquals(mine, DropList.read("Party > [MVP+] Amigo: " + code)); // copiado junto com a linha do chat
        assertEquals(Set.of(), DropList.read(DropList.code(Set.of())));
    }

    @Test
    void anyOtherTextIsNotACode() {
        assertNull(DropList.read(null));
        assertNull(DropList.read(""));
        assertNull(DropList.read("oi, tudo bem?"));
        assertNull(DropList.read("PAIVADROPS:"));
        assertNull(DropList.read("PAIVADROPS:A"));
        assertNull(DropList.read("PAIVADROPS:" + "A".repeat(5000)));
    }

    @Test
    void aNewerListStillReads() {
        // Um amigo com uma versão mais nova pode ter números que esta não conhece
        java.util.BitSet bits = new java.util.BitSet();
        bits.set(22);
        bits.set(900);
        String code = "PAIVADROPS:" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bits.toByteArray());
        assertEquals(Set.of(named("Judgement Core", "")), DropList.read(code));
    }
}
