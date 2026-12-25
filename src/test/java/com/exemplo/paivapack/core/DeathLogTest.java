package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DeathLogTest {
    @Test
    void readsOnlyTheOwnDeath() {
        assertEquals("were killed by Zombie Soldier", DeathLog.how(" ☠ You were killed by Zombie Soldier and became a ghost."));
        assertEquals("were slain by Voidgloom Seraph", DeathLog.how(" ☠ You were slain by Voidgloom Seraph."));
        assertEquals("fell into the void", DeathLog.how(" ☠ You fell into the void."));
        assertNull(DeathLog.how(" ☠ Bia was killed by Zombie Soldier and became a ghost."));
        assertNull(DeathLog.how("   ☠ Defeated Necron in 0m 45s"));
        assertNull(DeathLog.how("Party > Bia: ☠ You were killed by nobody"));
    }

    @Test
    void tellsHowTheLifeWentAway() {
        DeathLog log = new DeathLog();
        log.see(1_000, 20_000, 20_000); // saiu da janela
        log.see(15_000, 20_000, 20_000);
        log.see(17_000, 20_000, 20_000);
        log.see(18_000, 14_000, 20_000);
        log.see(18_500, 15_000, 20_000);
        log.see(19_000, 3_000, 20_000);
        DeathLog.Death d = log.die(19_400, "were killed by Necron", "Boss", List.of("Bonzo's Mask 1:12"));
        assertEquals("Necron", d.by());
        assertEquals(1_400, d.took());
        assertEquals(new DeathLog.Hit(400, 12_000), d.biggest());
        assertEquals(List.of(6_000L, 12_000L, 3_000L), d.hits().stream().map(DeathLog.Hit::damage).toList());
        assertEquals(4_400, d.points().getFirst().at());
        assertEquals(d, log.deaths().getFirst());
    }

    @Test
    void stillLifeKeepsOnlyBothEnds() {
        DeathLog log = new DeathLog();
        for (int i = 0; i < 50; i++) log.see(i * 100, 500, 500);
        assertEquals(3, log.die(5_000, "fell into the void", "", List.of()).points().size());
    }

    @Test
    void withoutDataItDoesNotInvent() {
        DeathLog.Death d = new DeathLog().die(5, "fell into the void", "", List.of());
        assertEquals("", d.by());
        assertEquals(-1, d.took());
        assertNull(d.biggest());
    }
}
