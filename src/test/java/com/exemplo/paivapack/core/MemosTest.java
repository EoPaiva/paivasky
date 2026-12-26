package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemosTest {
    private static final long MINUTE = 60_000;
    private final Memos memos = new Memos();

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    private static List<String> texts(List<Memos.Memo> all) { return all.stream().map(m -> m.text).toList(); }

    @Test
    void aPlaceBeforeTheColon() {
        memos.write("hub: vender pele", 0);
        memos.write("Dungeon: levar Superboom", 0);
        memos.write("ilha: ver minions", 0);
        memos.write("lembrar: isto não é lugar", 0);
        memos.write("comprar Hyperion", 0);
        assertEquals(List.of("Hub", "Catacombs", "Private Island", "", ""), memos.all().stream().map(m -> m.place).toList());
        assertEquals("vender pele", memos.all().getFirst().text);
        assertEquals("lembrar: isto não é lugar", memos.all().get(3).text);
    }

    @Test
    void nothingToRemember() {
        assertFalse(memos.write("  ", 0));
        assertFalse(memos.write("hub:  ", 0));
        assertTrue(memos.all().isEmpty());
    }

    @Test
    void thePlaceOneShowsOnArrivalAndNotWhereItWasWritten() {
        memos.arrive("Hub", 0);
        memos.write("hub: vender pele", MINUTE);
        assertEquals(List.of(), memos.arrive("Hub", 2 * MINUTE), "já estava lá");
        assertEquals(List.of(), memos.arrive("Garden", 3 * MINUTE));
        assertEquals(List.of("vender pele"), texts(memos.arrive("Hub", 4 * MINUTE)));
        assertEquals(List.of(), memos.arrive("Hub", 5 * MINUTE));
        memos.arrive("Garden", 6 * MINUTE);
        assertEquals(List.of(), memos.arrive("Hub", 7 * MINUTE), "acabou de avisar");
        memos.arrive("Garden", 40 * MINUTE);
        assertEquals(List.of("vender pele"), texts(memos.arrive("Hub", 41 * MINUTE)));
    }

    @Test
    void theOtherOnesShowInTheNextVisit() {
        memos.arrive("Hub", MINUTE);
        memos.write("terminar o F7", 2 * MINUTE);
        assertEquals(List.of(), memos.arrive("Garden", 3 * MINUTE));
        assertEquals(List.of(), memos.arrive("Garden", 11 * MINUTE), "trocar de servidor não é sair");
        assertEquals(List.of("terminar o F7"), texts(memos.arrive("Garden", 21 * MINUTE)));
        assertEquals(List.of(), memos.arrive("Hub", 22 * MINUTE));
    }

    @Test
    void anUnknownAreaIsNotAnArrival() {
        memos.write("hub: vender pele", 0);
        memos.write("terminar o F7", 0);
        assertEquals(List.of(), memos.arrive("", 60 * MINUTE));
        assertEquals(List.of("vender pele", "terminar o F7"), texts(memos.arrive("Hub", 61 * MINUTE)));
    }

    @Test
    void survivesClosingTheGame(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("recados.json");
        memos.arrive("Hub", MINUTE);
        memos.write("terminar o F7", 2 * MINUTE);
        memos.save(file);
        Memos again = Memos.load(file);
        assertEquals(List.of("terminar o F7"), texts(again.arrive("Hub", 60 * MINUTE)));
        Files.writeString(file, "[null,{\"text\":null},{\"text\":\"ok\",\"place\":null}]");
        assertEquals(List.of("ok"), texts(Memos.load(file).all()));
        assertEquals("", Memos.load(file).all().getFirst().place);
    }

    @Test
    void reopeningTheGameRightAwayIsNotANewVisit(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("recados.json");
        memos.write("terminar o F7", 2 * MINUTE);
        memos.save(file);
        assertEquals(List.of(), Memos.load(file).arrive("Hub", 3 * MINUTE));
    }
}
