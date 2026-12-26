package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.HollowsFinds.Crystal;
import com.exemplo.paivapack.core.HollowsFinds.Sure;
import java.util.List;
import org.junit.jupiter.api.Test;

class HollowsTest {
    private final HollowsFinds finds = new HollowsFinds();

    @Test
    void namesAndVoicesTellThePlace() {
        assertEquals(HollowsPlace.DIVAN, HollowsPlace.named("Keeper of Gold"));
        assertEquals(HollowsPlace.TEMPLE, HollowsPlace.named("[NPC] Kalhuiki Door Guardian"));
        assertEquals(HollowsPlace.GUARDIAN, HollowsPlace.named("[Lv100] Key Guardian 1M/1M❤"));
        assertEquals(HollowsPlace.CORLEONE, HollowsPlace.named("[Lv200] Boss Corleone 1M❤"));
        assertEquals(HollowsPlace.DRAGON, HollowsPlace.named("Golden Dragon"));
        assertNull(HollowsPlace.named("[Lvl 200] Golden Dragon"), "é um pet");
        assertNull(HollowsPlace.named("Ana's Golden Dragon"));
        assertEquals(HollowsPlace.DIVAN, HollowsPlace.heard("[NPC] Keeper of Gold: bring me a Jade Crystal"));
        assertEquals(HollowsPlace.CITY, HollowsPlace.heard("  ✦ You found a Sapphire Crystal!"));
        assertNull(HollowsPlace.heard("Party > Ana: I got the Jade Crystal"));
        assertNull(HollowsPlace.heard("[NPC] sem dois pontos"));
        assertEquals(HollowsPlace.QUEEN, HollowsPlace.here(List.of("Purse: 5", " ⏣ Goblin Queen's Den")));
        assertNull(HollowsPlace.here(List.of(" ⏣ Crystal Hollows")));
    }

    @Test
    void whatSomeoneSaysInChat() {
        assertEquals(List.of(HollowsPlace.DIVAN), finds.read("Party > Ana: divan 610 90 300"));
        assertEquals(List.of(), finds.read("Party > Ana: divan 610 90 300"), "já sabia");
        assertEquals(List.of(HollowsPlace.TEMPLE, HollowsPlace.CITY),
                finds.read("Co-op > Beto: Jungle Temple x: 300, y: 80, z: 310 | Lost Precursor City x: 700, y: 90, z: 720"));
        assertEquals(List.of(HollowsPlace.QUEEN), finds.read("Ana: x: 300, y: 90, z: 700 goblin queen"), "o nome depois");
        assertEquals(List.of(), finds.read("Ana: temple 9000 80 310"), "fora do mapa");
        assertEquals(List.of(), finds.read("Ana: xalx 700 90 300"), "do outro lado do mapa");
        assertEquals(List.of(), finds.read("Ana: balance 400 40 400"));
        assertEquals(List.of(), finds.read("Kingston: 300 90 700"), "o nome do jogador não é um lugar");
        assertEquals(List.of(), finds.read("King: 300 90 700"), "nem quando é igual");
        assertEquals(List.of(HollowsPlace.KING), finds.read("Kingston: king 300 90 700"));
        assertEquals(List.of(HollowsPlace.KHAZAD, HollowsPlace.ODAWA), finds.read("Ana: bal 700 50 700 odawa 400 90 400"), "sem nada entre um e outro");
        assertEquals("Mines of Divan x: 610, y: 90, z: 300 | Jungle Temple x: 300, y: 80, z: 310", HollowsFinds.say(finds.all().subList(0, 2)));
        assertEquals(List.of(HollowsPlace.DIVAN, HollowsPlace.TEMPLE), new HollowsFinds().read("Party > Eu: " + HollowsFinds.say(finds.all().subList(0, 2))), "o que o mod manda, o mod entende");
    }

    @Test
    void aBetterPointCorrectsTheOldOne() {
        assertTrue(finds.add(HollowsPlace.CITY, 700, 90, 700, Sure.TOLD));
        assertFalse(finds.add(HollowsPlace.CITY, 720, 90, 720, Sure.EXACT));
        assertEquals(720, finds.all().getFirst().x());
        assertFalse(finds.add(HollowsPlace.CITY, 600, 90, 600, Sure.SEEN));
        assertEquals(720, finds.all().getFirst().x());
        assertTrue(finds.exact(HollowsPlace.CITY));
        assertFalse(finds.exact(HollowsPlace.DIVAN));
        assertTrue(finds.add(HollowsPlace.GROTTO, 300, 100, 300, Sure.EXACT));
        assertFalse(finds.add(HollowsPlace.GROTTO, 310, 105, 300, Sure.EXACT), "a mesma");
        assertTrue(finds.add(HollowsPlace.GROTTO, 700, 100, 300, Sure.EXACT), "outra");
        assertEquals(700, finds.of(HollowsPlace.GROTTO, 690, 100, 300).x());
        assertFalse(finds.add(HollowsPlace.GROTTO, 512, 100, 512, Sure.EXACT), "o centro");
        assertNull(finds.of(HollowsPlace.PETE, 0, 0, 0));
    }

    @Test
    void theCompassDependsOnWhereItIsUsed() {
        assertEquals(HollowsPlace.ODAWA, HollowsPlace.compass(300, 100, 300, false, true));
        assertEquals(HollowsPlace.TEMPLE, HollowsPlace.compass(300, 100, 300, true, false));
        assertEquals(HollowsPlace.KING, HollowsPlace.compass(300, 100, 700, true, false));
        assertEquals(HollowsPlace.QUEEN, HollowsPlace.compass(300, 100, 700, false, true));
        assertEquals(HollowsPlace.DIVAN, HollowsPlace.compass(700, 100, 300, false, false));
        assertEquals(HollowsPlace.CITY, HollowsPlace.compass(700, 100, 700, false, false));
        assertEquals(HollowsPlace.KHAZAD, HollowsPlace.compass(700, 50, 700, false, false));
    }

    @Test
    void crystalsAndLobby() {
        List<String> tab = List.of("Crystals:", " Jade: ✖ Not Found", " Amber: ✖ Not Placed", " Topaz: ✔ Placed");
        assertEquals(Crystal.MISSING, HollowsFinds.crystal(tab, "Jade"));
        assertEquals(Crystal.HELD, HollowsFinds.crystal(tab, "Amber"));
        assertEquals(Crystal.PLACED, HollowsFinds.crystal(tab, "Topaz"));
        assertNull(HollowsFinds.crystal(tab, "Sapphire"));
        assertEquals("m77CK", HollowsFinds.lobby(List.of("SKYBLOCK", "12/26/26 m77CK")));
        assertEquals("", HollowsFinds.lobby(List.of("Purse: 5")));
    }
}
