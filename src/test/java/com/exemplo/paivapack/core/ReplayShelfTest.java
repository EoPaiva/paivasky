package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReplayShelfTest {
    @TempDir Path folder;

    private static void write(ReplayShelf shelf, long when) throws IOException {
        Files.createDirectories(shelf.file(when).getParent());
        Files.writeString(shelf.file(when), "replay " + when);
    }

    @Test
    void theOldestGoButTheRecordStays() throws IOException {
        ReplayShelf shelf = new ReplayShelf(folder);
        for (long when = 1; when <= 33; when++) write(shelf, when);
        shelf.prune(Set.of(2L));
        assertFalse(shelf.has(1));
        assertTrue(shelf.has(2), "o recorde");
        assertFalse(shelf.has(3));
        assertTrue(shelf.has(4));
        assertTrue(shelf.has(33));
    }

    @Test
    void eachProfileTakesOnlyItsOwnFromTheCommonFolder() throws IOException {
        ReplayShelf common = new ReplayShelf(folder);
        for (long when = 1; when <= 5; when++) write(common, when);
        ReplayShelf mine = new ReplayShelf(folder.resolve("a"));
        mine.adopt(common, List.of(1L, 3L, 99L));
        assertTrue(mine.has(1) && mine.has(3));
        assertEquals("replay 3", Files.readString(mine.file(3)));
        assertFalse(common.has(1));
        assertTrue(common.has(2) && common.has(4) && common.has(5), "são de outro perfil");
    }

    @Test
    void theRecordOfAnotherProfileSurvivesManyRuns() throws IOException {
        ReplayShelf common = new ReplayShelf(folder);
        write(common, 1); // o recorde do perfil A, de antes de cada um ter a sua pasta
        ReplayShelf b = new ReplayShelf(folder.resolve("b"));
        b.adopt(common, List.of());
        for (long when = 10; when < 41; when++) {
            write(b, when);
            b.prune(Set.of());
        }
        ReplayShelf a = new ReplayShelf(folder.resolve("a"));
        a.adopt(common, List.of(1L));
        assertTrue(a.has(1));
        assertFalse(b.has(10));
    }

    @Test
    void anEmptyOrMissingFolderIsFine() throws IOException {
        ReplayShelf none = new ReplayShelf(folder.resolve("nada"));
        none.prune(Set.of());
        none.adopt(new ReplayShelf(folder.resolve("nem")), List.of(1L));
        assertFalse(none.has(1));
    }
}
