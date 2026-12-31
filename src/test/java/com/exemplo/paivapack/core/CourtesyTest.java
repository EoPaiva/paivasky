package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CourtesyTest {
    @Test void cheersOnlyWhenSomethingEnds() {
        Courtesy c = new Courtesy();
        assertNull(c.cheer("[MVP+] Bob: gg", true, 0));
        assertNull(c.cheer("Bob: Winner - me", true, 0));
        assertNull(c.cheer("> EXTRA STATS <", false, 0), "sozinho não há para quem falar");
        assertEquals("pc [PaivaSky] gg", c.cheer("                             > EXTRA STATS <", true, 0));
        assertNull(c.cheer("KUUDRA DOWN!", true, 1000), "um gg por fim de jogo");
        assertEquals("pc [PaivaSky] gg", c.cheer("KUUDRA DOWN!", true, 60_000));
        assertEquals("ac gg", c.cheer("                    1st Killer - [VIP] Ana - 12", false, 120_000));
    }

    @Test void tipsNowAndThen() {
        Courtesy c = new Courtesy();
        assertFalse(c.tip(false, 0));
        assertFalse(c.tip(false, 119_000));
        assertFalse(c.tip(true, 121_000), "na dungeon não");
        assertFalse(c.answer("You tipped 5 players in 12 different games!", 121_500), "essa foi o jogador que pediu");
        assertTrue(c.tip(false, 130_000));
        assertTrue(c.answer("You tipped 5 players in 12 different games!", 131_000));
        assertTrue(c.answer("No one has a network booster active right now! Try again later.", 131_000));
        assertFalse(c.answer("[MVP+] Bob: You tipped 5 players!", 131_000));
        assertFalse(c.tip(false, 131_000));
        assertTrue(c.tip(false, 130_000 + 15 * 60_000));
    }

    @Test void onlyTheOfficialRewardLink() {
        assertEquals("https://rewards.hypixel.net/claim-reward/1a2b3c4d", Courtesy.reward("Click the link to visit our website and claim your reward: https://rewards.hypixel.net/claim-reward/1a2b3c4d"));
        assertNull(Courtesy.reward("[VIP] Bob: https://rewards.hypixel.net/claim-reward/1a2b3c4d"));
        assertNull(Courtesy.reward("Click the link: https://rewards.hypixel.net.evil.com/claim-reward/1a2b3c4d"));
    }

    @Test void remembersTheLobby() {
        assertEquals("m23CD", LobbyMemory.id(List.of("12/25/26 m23CD", "Purse: 1")));
        assertEquals("mini12A", LobbyMemory.id(List.of("12/25/26 mini12A 81234")));
        assertNull(LobbyMemory.id(List.of("Purse: 1")));
        LobbyMemory l = new LobbyMemory();
        assertEquals(-1, l.arrive("m1A", 0));
        assertEquals(-1, l.arrive("m1A", 5000));
        assertEquals(-1, l.arrive("m2B", 6000));
        assertEquals(-1, l.arrive("m1A", 20_000), "ida e volta");
        l.arrive("m2B", 21_000);
        assertEquals(600_000, l.arrive("m1A", 620_000));
    }

    @Test void findsAnNpc() {
        assertTrue(Places.npcs().size() > 500);
        assertEquals("Kat", Places.npc("kat", "Hub", 0, 70, 0).name());
        assertEquals("The Rift", Places.npc("kat", "The Rift", 0, 70, 0).area());
        assertNull(Places.npc("zzzz", "Hub", 0, 70, 0));
        assertNull(Places.npc(" ", "Hub", 0, 70, 0));
        assertEquals(28, Places.relics().size());
        assertEquals(52, Places.enigmas().size());
    }

    @Test void theOptionCodeGoesAndComesBack() {
        Config mine = new Config();
        mine.menuDark = 0.5;
        mine.sizes.put(Size.ALERTS, 1.4);
        mine.recentPlayers.add("Segredo");
        String code = OptionCode.write(mine, Map.of("zoom", true, "pets", false), Map.of("grupo", java.util.Set.of("Total")));
        assertTrue(code.startsWith("PAIVASKY1:"));
        OptionCode.Read read = OptionCode.read(" " + code + "\n");
        assertEquals(Map.of("zoom", true, "pets", false), read.on());
        assertFalse(read.look().toString().contains("Segredo"));
        Config other = new Config();
        other.recentPlayers.add("Ana");
        read.dress(other);
        assertEquals(0.5, other.menuDark);
        assertEquals(1.4, other.size(Size.ALERTS));
        assertEquals(List.of("Ana"), other.recentPlayers);
    }

    @Test void aBrokenCodeChangesNothing() {
        for (String bad : new String[] {null, "", "oi", "PAIVASKY1:", "PAIVASKY1:@@@", "PAIVASKY1:AAAA"}) assertNull(OptionCode.read(bad), bad);
        OptionCode.Read odd = new OptionCode.Read(Map.of(), com.google.gson.JsonParser.parseString("{\"sizes\":\"x\",\"menuDark\":0.4,\"turnedOff\":[\"a\"]}").getAsJsonObject());
        Config c = new Config();
        odd.dress(c);
        assertEquals(0.4, c.menuDark);
        assertTrue(c.sizes.isEmpty());
        assertTrue(c.turnedOff.isEmpty());
    }

    @Test void knowsWhatTheSignIsFor() {
        assertEquals(SignKind.SEARCH, SignKind.of("Enter query", ""));
        assertEquals(SignKind.AMOUNT, SignKind.of("Enter amount", "to order"));
        assertEquals(SignKind.AUCTION, SignKind.of("Your auction", "starting bid"));
        assertEquals(SignKind.OTHER, SignKind.of("Enter your", "auction bid"));
        assertArrayEquals(new String[] {"Hyperion", ""}, SignKind.split("Hyperion"));
        assertArrayEquals(new String[] {"Aspect of the", "Dragons"}, SignKind.split("Aspect of the Dragons"));
        for (String part : SignKind.split("Enchanted Lava Bucket Of The Very Long Name")) assertTrue(part.length() <= 15, part);
    }
}
