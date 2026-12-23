package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.CombatText.Health;
import com.exemplo.paivapack.core.CombatText.Kuudra;
import java.util.List;
import org.junit.jupiter.api.Test;

class CombatTextTest {
    @Test void signs() {
        assertEquals(4, CombatText.pillar("4s 8 hits"));
        assertEquals(-1, CombatText.pillar("Blaze"));
        assertEquals("AURIC", CombatText.attunement("AURIC ♨5 01:20"));
        assertNull(CombatText.attunement("Inferno Demonlord"));
        assertEquals("Voidcrazed Maniac", CombatText.miniboss("[Lv300] Voidcrazed Maniac 12M❤"));
        assertEquals("Minos Inquisitor", CombatText.rareCreature("[Lv750] Minos Inquisitor 40M/40M❤"));
    }

    @Test void health() {
        assertEquals(new Health("Arachne", 12_500_000, 20_000_000), CombatText.health("[Lv300] ✣ Arachne 12.5M/20M❤"));
        assertEquals(new Health("Voidgloom Seraph", 210_000_000, 0), CombatText.health("☠ Voidgloom Seraph IV 210M❤"));
        assertNull(CombatText.health("[Lv30] Arachne Keeper 3,000/3,000❤"));
        assertNull(CombatText.health("[Lv10] Ashfang Follower 1M/2M❤"));
        assertNull(CombatText.health("Voidgloom Seraph IV 45 Hits"));
        assertNull(CombatText.health("Zealot 13,000/13,000❤"));
    }

    @Test void quest() {
        List<String> board = List.of("Slayer Quest", "Voidgloom Seraph IV⚽", " (900/1,000) Combat XP⚽");
        assertEquals("Voidgloom Seraph IV", CombatText.quest(board));
        assertEquals(0.9, CombatText.progress(board), 1e-9);
        assertEquals(0.5, CombatText.progress(List.of("(1.2k/2.4k) Combat XP")), 1e-9);
        assertEquals(-1, CombatText.progress(List.of("Slay the boss!")));
        assertNull(CombatText.quest(List.of("Purse: 10")));
    }

    @Test void chat() {
        assertEquals("Bladesoul", CombatText.rising("BEWARE - Bladesoul Is Spawning."));
        assertEquals("Barbarian Duke X", CombatText.down("                BARBARIAN DUKE X DOWN!"));
        assertNull(CombatText.down("DRAGON DOWN!"));
        assertEquals(3, CombatText.arachne("☄ [MVP+] Ana placed an Arachne's Calling! Something is awakening! (3/4)"));
        assertEquals(4, CombatText.arachne("☄ Ana placed an Arachne Crystal! Something is awakening!".replace("Arachne ", "Arachne's ")));
        assertEquals(0, CombatText.arachne("Ana: oi"));
        assertEquals("Mastery", CombatText.dojo("     Test of Mastery OBJECTIVES"));
        assertTrue(CombatText.dojoOver("     CHALLENGE FAILED"));
        assertEquals(Kuudra.FIGHT, CombatText.kuudra("[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!"));
        assertNull(CombatText.kuudra("[NPC] Elle: Oi"));
        assertArrayEquals(new int[] {4, 8}, CombatText.burrow("You dug out a Griffin Burrow! (4/8)"));
        assertEquals("Gaia Construct", CombatText.creature("Uh oh! You dug out a Gaia Construct!"));
        assertNull(CombatText.creature("RARE DROP! You dug out a Griffin Feather!"));
    }
}
