package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CooldownsTest {
    private static final List<String> LORE = List.of("Damage: +100", "Ability: Ice Spray  RIGHT CLICK", "Produces a cone",
            "Mana Cost: 50", "Cooldown: 5s", "Ability: Shortbow LEFT CLICK", "Shoots fast");

    @Test void readsLore() {
        assertEquals(List.of(new Cooldowns.Ability("Ice Spray", 5)), Cooldowns.abilities(LORE));
        assertEquals(90, Cooldowns.abilities(List.of("Ability: X  HOLD RIGHT CLICK", "Cooldown: 1m 30s")).getFirst().seconds());
    }

    @Test void actionBar() {
        assertEquals("Ice Spray", Cooldowns.used("3,848/3,473❤     -50 Mana (Ice Spray)     2,507/2,507✎ Mana"));
        assertNull(Cooldowns.used("3,848/3,473❤     2,507/2,507✎ Mana"));
    }

    @Test void startsOnceWhileTheBarKeepsShowingIt() {
        Cooldowns c = new Cooldowns();
        Cooldowns.Ability spray = new Cooldowns.Ability("Ice Spray", 2);
        c.bar(spray, 0, false);
        assertEquals(2, c.left("Ice Spray", 0), 0.01);
        c.bar(spray, 1000, false);
        assertEquals(1, c.left("Ice Spray", 1000), 0.01);
        c.bar(spray, 2500, false); // o texto ainda está na tela, mas não houve uso novo
        assertEquals(0, c.left("Ice Spray", 2500));
        c.bar(spray, 2600, true); // clicou de novo
        assertEquals(2, c.left("Ice Spray", 2600), 0.01);
        c.bar(null, 5000, false);
        c.bar(spray, 5100, false);
        assertEquals(2, c.left("Ice Spray", 5100), 0.01);
    }

    @Test void serverCorrects() {
        Cooldowns c = new Cooldowns();
        assertEquals(42, Cooldowns.wait("This ability is on cooldown for 42s."));
        assertEquals(-1, Cooldowns.wait("Ana: This ability is on cooldown for 42s."));
        c.sync(new Cooldowns.Ability("Ice Spray", 60), 42, 0);
        assertEquals(42, c.left("Ice Spray", 0), 0.01);
        assertEquals(0.7, c.part("Ice Spray", 0), 0.01);
        assertTrue(c.active(41_000));
        assertFalse(c.active(43_000));
    }
}
