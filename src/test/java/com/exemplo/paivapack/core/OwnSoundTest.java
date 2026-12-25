package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OwnSoundTest {
    @Test
    void knowsTheEtherwarpAmongTheDragonSounds() {
        assertTrue(OwnSound.ETHERWARP.hears("entity.ender_dragon.hurt", 0.53968257F));
        assertFalse(OwnSound.ETHERWARP.hears("entity.ender_dragon.hurt", 1));
        assertFalse(OwnSound.ETHERWARP.hears("entity.enderman.teleport", 0.53968257F));
        assertTrue(OwnSound.ARROW.hears("entity.arrow.hit_player", 1.2F));
        assertFalse(OwnSound.SECRET.hears("entity.experience_orb.pickup", 1));
    }

    @Test
    void aBrokenChoiceGoesBackToNormal() {
        OwnSound.Pick p = new OwnSound.Pick();
        p.sound = "Não é um som!";
        p.volume = 9;
        p.pitch = Double.NaN;
        p.fix(OwnSound.ARROW);
        assertEquals(OwnSound.ARROW.normal, p.sound);
        assertEquals(2, p.volume);
        assertEquals(1, p.pitch);
    }

    @Test
    void onlyRealChangesOfVolumeAreKept() {
        Map<String, Double> volumes = new HashMap<>(Map.of("a", 1.0, "b", 0.0, "c", 7.0, "d", Double.NaN));
        OwnSound.fixVolumes(volumes);
        assertEquals(Map.of("b", 0.0, "c", 2.0), volumes);
        OwnSound.volume(volumes, "b", 1);
        OwnSound.volume(volumes, "e", 0.5);
        assertEquals(Map.of("c", 2.0, "e", 0.5), volumes);
    }

    @Test
    void aSoundWithoutSubtitleStillReadsWell() {
        assertEquals("Entity: enderman stare", OwnSound.name("minecraft:entity.enderman.stare"));
        assertEquals("Meow", OwnSound.name("skyblock:meow"));
    }

    @Test
    void theLastHeardComeFirstWithoutRepeats() {
        OwnSound.Heard heard = new OwnSound.Heard(3);
        for (String s : new String[] {"a", "b", "a", "c", "d"}) heard.add(s);
        assertEquals(List.of("d", "c", "a"), heard.list());
    }
}
