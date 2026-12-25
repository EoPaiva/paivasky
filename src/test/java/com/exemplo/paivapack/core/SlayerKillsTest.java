package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SlayerKillsTest {
    private final SlayerKills kills = new SlayerKills();

    @BeforeEach void portuguese() { Words.use("pt", "pt_br"); }

    @Test void readsTheMinibossThatSpawnedForMe() {
        assertEquals("Sven Alpha", SlayerKills.spawned("SLAYER MINI-BOSS Sven Alpha has spawned!"));
        assertEquals("Atoned Revenant", SlayerKills.spawned("  MINIBOSS! An Atoned Revenant spawned!"));
        assertNull(SlayerKills.spawned("SLAYER BOSS! The Inferno Demonlord IV spawned!"));
        assertNull(SlayerKills.spawned("[MVP+] Ana: SLAYER MINI-BOSS Sven Alpha has spawned!"));
    }

    @Test void aMinibossIsMineWhenItComesWithTheMessage() {
        kills.seen(1, "Sven Alpha", 5, 1000); // a placa pode chegar antes da mensagem
        kills.announced("Sven Alpha", 1500);
        assertTrue(kills.mine(1));
        assertTrue(kills.born(1));
        assertFalse(kills.born(1), "uma mensagem por miniboss");
        kills.announced("Sven Alpha", 1600);
        assertFalse(kills.born(1), "o servidor avisa de dois jeitos");
        kills.seen(2, "Sven Alpha", 5, 9000);
        assertFalse(kills.mine(2), "apareceu muito depois: é de outra pessoa");
        kills.announced("Sven Alpha", 20_000);
        kills.seen(3, "Sven Alpha", 60, 20_100);
        assertFalse(kills.mine(3), "longe demais");
        kills.seen(4, "Pack Enforcer", 5, 20_100);
        assertFalse(kills.mine(4), "outro nome");
        kills.seen(5, "Sven Alpha", 5, 20_200);
        assertTrue(kills.mine(5), "a mensagem chegou antes");
        assertFalse(kills.mine(2), "a mensagem nova não vale para o antigo");
    }

    @Test void aMinibossIHitIsMineToo() {
        kills.hit(7);
        assertFalse(kills.mine(7), "não é miniboss");
        kills.seen(7, "Voidling Radical", 5, 0);
        assertFalse(kills.mine(7));
        kills.hit(7);
        assertTrue(kills.mine(7));
        assertFalse(kills.born(7), "não nasceu para mim");
        assertTrue(kills.fell(7));
        assertFalse(kills.fell(7), "enquanto cai, só uma mensagem");
        kills.seen(8, "Voidling Radical", 5, 0);
        assertFalse(kills.fell(8), "morto por outra pessoa");
        kills.reset();
        assertFalse(kills.mine(7));
    }

    @Test void theMessageMarksThePlaceForWhoReadsIt() {
        String text = SlayerKills.message("Sven Alpha", -10, 70, 25);
        assertEquals("x: -10, y: 70, z: 25 | Sven Alpha morto", text);
        Coords c = Coords.find("Party > Ana: " + text).getFirst();
        assertEquals("Sven Alpha morto", c.note("Party > Ana: " + text));
        assertTrue(SlayerKills.dead("Ana: Sven Alpha morto"));
        assertTrue(SlayerKills.dead("Ana: Sven Alpha dead"));
        assertFalse(SlayerKills.dead("Ana: Slayer boss"));
    }

    @Test void aDeathTakesThePlaceOfTheOldMarks() {
        assertTrue(SlayerKills.replaces("Ana: Sven Alpha morto", "Ana: Sven Alpha"));
        assertTrue(SlayerKills.replaces("Ana: Sven Alpha dead", "Ana: Pack Enforcer morto"));
        assertFalse(SlayerKills.replaces("Ana: Sven Alpha morto", "Ana: Pack Enforcer"), "este ainda está vivo");
        assertFalse(SlayerKills.replaces("Ana: Sven Alpha morto", "Ana: Slayer boss"), "o boss ainda está vivo");
        assertTrue(SlayerKills.replaces("Ana: Sven Packmaster IV morto", "Ana: Slayer boss"));
        assertFalse(SlayerKills.replaces("Ana: Sven Packmaster IV morto", "Bia: Slayer boss"), "de outra pessoa");
        assertFalse(SlayerKills.replaces("Ana: Sven Alpha", "Ana: Slayer boss"), "nasceu, não morreu");
    }

    @Test void nothingIsSentWhenItIsKnownThatThereIsNoParty() {
        PartyCommands p = new PartyCommands();
        assertFalse(p.outside(), "ainda não se sabe");
        p.message("You are not in a party right now.");
        assertTrue(p.outside());
        p.message("[VIP] Ana joined the party.");
        assertFalse(p.outside());
        p.message("You left the party.");
        assertTrue(p.outside());
    }
}
