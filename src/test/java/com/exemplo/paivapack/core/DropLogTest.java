package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DropLogTest {
    private static DropText read(String coded) { return DropText.read(Legacy.strip(coded), coded, "Eu"); }

    @Test
    void readsPets() {
        DropText yeti = read("§6§lPET DROP! §r§5Baby Yeti §r§b(+§r§b168% §r§b✯ Magic Find§r§b)");
        assertEquals(new DropText("Baby Yeti", 1, "EPIC", false, 168), yeti);
        assertEquals("PET-BABY_YETI-EPIC", yeti.petKey());
        assertEquals(new DropText("Rat", 1, "LEGENDARY", true, 0), read("§6§lPET DROP! §r§6Rat"));
        assertEquals("EPIC", read("§6§lPET DROP! §5§lEPIC §5Slug §6(§6+1300☘)").tier());
        assertEquals("Slug", read("§6§lPET DROP! §5§lEPIC §5Slug §6(§6+1300☘)").name());
    }

    @Test
    void readsItemsAndOnlyMyDyes() {
        assertEquals(new DropText("Warden Heart", 1, "", true, 312), read("§5§lCRAZY RARE DROP! §6Warden Heart §b(+§b312% §b✯ Magic Find§b)"));
        assertEquals("Byzantium Dye", read("§d§lWOW! §b[MVP§c+§b] Eu§f §6found a §5Byzantium Dye §8#1,234§6!").name());
        assertNull(read("§d§lWOW! §b[MVP§c+§b] Outro§f §6found a §5Byzantium Dye§6!"));
        assertNull(read("§5§lWOW! §r§aYou found a §r§bGlacite Mineshaft §r§aportal!"));
        assertNull(read("oi"));
    }

    private static DropLog.Drop drop(String name, long worth, long when) {
        DropLog.Drop d = new DropLog.Drop();
        d.name = name;
        d.worth = worth;
        d.when = when;
        return d;
    }

    @Test
    void groupsByItemWithTheAverageWait() {
        DropLog log = new DropLog();
        log.add(drop("Heart", 50, 100));
        log.add(drop("Handle", 400, 200));
        log.add(drop("Heart", 60, 300));
        log.add(drop("Heart", 70, 700));
        List<DropLog.Group> all = DropLog.groups(log.since(0));
        assertEquals("Handle", all.getFirst().name());
        assertEquals(-1, all.getFirst().every());
        assertEquals(180, all.get(1).worth());
        assertEquals(300, all.get(1).every());
        assertEquals(2, log.since(300).size());
        assertEquals(700, log.since(0).getFirst().when);
    }

    @Test
    void survivesSavingAndABrokenFile(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("a/drops.json");
        DropLog log = DropLog.load(file);
        assertTrue(log.empty());
        log.add(drop("Heart", 50, 100));
        log.save(file);
        assertEquals("Heart", DropLog.load(file).since(0).getFirst().name);
        Files.writeString(file, "[null,{\"name\":\"X\",\"count\":1,\"tier\":null},{\"count\":3}]");
        assertEquals("", DropLog.load(file).since(0).getFirst().tier);
        assertEquals(1, DropLog.load(file).since(0).size());
        Files.writeString(file, "{");
        assertThrows(IOException.class, () -> DropLog.load(file));
    }
}
