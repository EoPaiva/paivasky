package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SlayerSigns.Attunement;
import com.exemplo.paivapack.core.SlayerSigns.Dagger;
import com.exemplo.paivapack.core.SlayerSigns.Kind;
import java.util.List;
import org.junit.jupiter.api.Test;

class SlayerSignsTest {
    @Test void bosses() {
        assertEquals(Kind.ENDERMAN, Kind.of("☠ Voidgloom Seraph IV 94 Hits"));
        assertEquals(Kind.SPIDER, Kind.of("☠ Conjoined Brood 20M❤"));
        assertEquals(Kind.WOLF, Kind.of("☠ Packmaster Soul"));
        assertEquals(Kind.VAMPIRE, Kind.of("Riftstalker Bloodfiend III"));
        assertNull(Kind.of("Zealot"));
        assertNull(Kind.of(null));
    }

    @Test void attunement() {
        assertEquals(new Attunement("AURIC", 5), SlayerSigns.attunement("AURIC ♨5 01:20"));
        assertTrue(SlayerSigns.attunement("IMMUNE 01:20").immune());
        assertNull(SlayerSigns.attunement("Inferno Demonlord"));
        assertEquals("SPIRIT", SlayerSigns.next("ASHEN"));
        assertEquals("ASHEN", SlayerSigns.next("CRYSTAL"));
        assertEquals("Quazii", SlayerSigns.demon("ⓆⓊⒶⓏⒾⒾ 10M❤"));
        assertEquals("Typhoeus", SlayerSigns.demon("ⓉⓎⓅⒽⓄⒺⓊⓈ 10M❤"));
        assertNull(SlayerSigns.demon("Kindleheart Demon"));
    }

    @Test void daggers() {
        assertEquals("ASHEN", SlayerSigns.dagger("FIREDUST_DAGGER", 0, List.of()));
        assertEquals("AURIC", SlayerSigns.dagger("STARRED_HEARTFIRE_DAGGER", 1, List.of()));
        assertEquals("SPIRIT", SlayerSigns.dagger("BURSTMAW_DAGGER", 2, List.of()));
        assertEquals("CRYSTAL", SlayerSigns.dagger("HEARTMAW_DAGGER", 3, List.of()));
        assertEquals("CRYSTAL", SlayerSigns.dagger("MAWDUST_DAGGER", -1, List.of("Damage: 50", "Attuned: Crystal")));
        assertEquals("ASHEN", SlayerSigns.dagger("BURSTFIRE_DAGGER", -1, List.of()));
        assertNull(SlayerSigns.dagger("HYPERION", 1, List.of()));
        assertEquals(Dagger.RIGHT, SlayerSigns.hint("AURIC", "AURIC"));
        assertEquals(Dagger.TURN, SlayerSigns.hint("ASHEN", "AURIC"));
        assertEquals(Dagger.SWAP, SlayerSigns.hint("ASHEN", "SPIRIT"));
        assertEquals(Dagger.SWAP, SlayerSigns.hint(null, "SPIRIT"));
        assertEquals("Twilight", SlayerSigns.family("CRYSTAL"));
        assertEquals("Firedust", SlayerSigns.family("AURIC"));
        for (String mode : List.of("ASHEN", "SPIRIT", "AURIC", "CRYSTAL")) {
            assertEquals(mode, SlayerSigns.other(SlayerSigns.other(mode)));
            assertEquals(Dagger.TURN, SlayerSigns.hint(SlayerSigns.other(mode), mode));
            assertEquals(Dagger.SWAP, SlayerSigns.hint(SlayerSigns.next(mode), mode), "o boss alterna de adaga a cada troca");
        }
        assertEquals("Pyrochaos", SlayerSigns.name("STARRED_HEARTFIRE_DAGGER"));
        assertEquals("Mawdredge", SlayerSigns.name("BURSTMAW_DAGGER"));
        assertEquals("Twilight", SlayerSigns.name("MAWDUST_DAGGER"));
    }

    @Test void counts() {
        assertEquals(94, SlayerSigns.hits("[Lv655] Voidgloom Seraph IV 94 Hits"));
        assertEquals(1, SlayerSigns.hits("☠ Voidgloom Seraph IV 1 Hit"));
        assertEquals(-1, SlayerSigns.hits("☠ Voidgloom Seraph IV 142M❤"));
        assertEquals(100, SlayerSigns.mostHits("Voidgloom Seraph IV"));
        assertEquals(60, SlayerSigns.mostHits("Voidgloom Seraph III"));
        assertEquals(30, SlayerSigns.mostHits("Voidgloom Seraph II"));
        assertEquals(15, SlayerSigns.mostHits("Voidgloom Seraph I"));
        assertArrayEquals(new int[] {4, 8}, SlayerSigns.pillar("4s 8 hits"));
        assertNull(SlayerSigns.pillar("4s 1/3"));
        assertEquals(1.2, SlayerSigns.claws("TWINCLAWS 1.2s"), 1e-9);
        assertEquals(0, SlayerSigns.claws("TWINCLAWS"), 1e-9);
        assertEquals(-1, SlayerSigns.claws("MANIA"), 1e-9);
        assertTrue(SlayerSigns.stake("Bloodfiend III 312/1,800❤ ҉"));
        assertFalse(SlayerSigns.stake("Bloodfiend III 912/1,800❤"));
        assertEquals(12, SlayerSigns.egg("12s 3/4"));
        assertEquals(-1, SlayerSigns.egg("4s 8 hits"));
    }

    @Test void wolves() {
        assertEquals("Howling", SlayerSigns.wolf("☠ Howling Wolf 1M❤"));
        assertNull(SlayerSigns.wolf("Pack Enforcer"));
        assertEquals(1, SlayerSigns.frenzy("Vulnerable (2s) 1 03:18"));
        assertEquals(0, SlayerSigns.frenzy("Vulnerable (5s) Protected (80%) 03:49"));
        assertEquals(0, SlayerSigns.frenzy("03:58"));
        assertEquals(12, SlayerSigns.frenzy("12 03:58"));
        assertEquals(-1, SlayerSigns.frenzy("☠ Packmaster Soul"));
        assertEquals(5, SlayerSigns.open("Vulnerable (5s) Protected (80%) 03:49"));
        assertEquals(-1, SlayerSigns.open("03:58"));
    }
}
