package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/** As 37 espécies nos três modos, sozinho e em grupo: ver não é capturar, e o que o grupo pega não vira recorde seu. */
class SafariCombosTest {
    @Test
    void thereAre222() { assertEquals(222, all().size()); }

    @TestFactory
    List<DynamicTest> all() {
        List<DynamicTest> all = new ArrayList<>();
        for (Critter c : SafariList.all()) for (Mode mode : Mode.values()) for (boolean group : new boolean[] {false, true})
            all.add(DynamicTest.dynamicTest(c.name() + ", " + mode + (group ? ", em grupo" : ", sozinho"), () -> plays(c, mode, group)));
        return all;
    }

    private static void plays(Critter c, Mode mode, boolean group) {
        String name = c.name();
        SafariRun run = new SafariRun(0);
        run.enter(c.biome());
        assertFalse(run.done(c, mode), "começou pronta");
        assertTrue(run.missing(c.biome(), mode, Set.of(name)).contains(c), "não está na lista");

        // Só avistada: nenhuma captura, nenhum recorde
        run.scan(c.x(), c.z(), Map.of(name, List.of(new UUID(1, 1))), 1_000);
        assertEquals(0, run.count(name));
        if (mode != Mode.SPARKLING || Set.of("Wumpa", "Doomspiral").contains(name)) assertFalse(run.done(c, mode), "ver contou como captura");

        // O aviso de um colega sobre outro bioma não mexe neste
        run.report(SafariList.Biome.values()[(c.biome().ordinal() + 1) % 4], 1_500);
        assertEquals(0, run.count(name));

        // O que faz esta espécie aparecer acaba
        switch (name) {
            case "Honeybug" -> run.nests(3, 0);
            case "Rockmite" -> {
                run.mound(true);
                run.mounds(0);
            }
            case "Snoozle" -> run.walls(0);
            case "Gimmiegold" -> {
                for (int i = 0; i < 3; i++) run.coinSpent();
                run.coins(0, 0);
            }
            case "Bluebird", "Parakeet", "Macaw" -> {
                run.bird(name);
                for (int i = 0; i < 8; i++) run.bird(name.equals("Parakeet") ? "Bluebird" : "Parakeet");
                run.food(0);
            }
            default -> { }
        }
        int caught = 0;
        while (run.count(name) == 0 || run.left(c) > 0) {
            run.caught(new SafariText.Catch(c, 1, group ? "Ana" : "", false), 2_000 + caught * 100L);
            assertTrue(++caught < 30, "nunca termina");
        }
        run.scan(c.x(), c.z(), Map.of(), 60_000);
        assertTrue(run.done(c, mode), "capturou " + caught + " e não terminou");
        assertFalse(run.pending(c, mode));
        assertFalse(run.missing(c.biome(), mode, Set.of(name)).contains(c), "continua na lista");
        assertEquals(group ? 0 : caught, run.own(name), "captura do grupo não é sua");
        assertEquals(group ? 0 : caught, run.shards());
        assertNull(run.mine(c.biome()), "uma espécie só não fecha o bioma");
        assertNull(run.split(c.biome(), Mode.FULL));

        // Descarregar o lugar não apaga nada, e uma partida nova começa do zero
        run.enter(null);
        run.enter(c.biome());
        assertEquals(caught, run.count(name));
        assertEquals(0, new SafariRun(0).count(name));
    }
}
