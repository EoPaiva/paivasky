package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.ChatLine.Channel;
import org.junit.jupiter.api.Test;

class ChatLineTest {
    private static ChatLine read(String text) { return ChatLine.read(text, "Vizinho"::equals); }

    private static void said(String text, Channel channel, String name, String body) {
        ChatLine line = read(text);
        assertEquals(channel, line.channel(), text);
        assertEquals(name, line.name(), text);
        assertEquals(name, text.substring(line.from(), line.to()), text);
        assertEquals(body, text.substring(line.body()), text);
    }

    @Test
    void whoSaidWhatAndWhere() {
        said("[235] ♲ [MVP+] Ana: bora f7?", Channel.PUBLIC, "Ana", "bora f7?");
        said("[12] Beto: oi: tudo bem", Channel.PUBLIC, "Beto", "oi: tudo bem");
        said("Party > [MVP++] Ana: r", Channel.PARTY, "Ana", "r");
        said("Party > Beto ♲: r", Channel.PARTY, "Beto", "r");
        said("Guild > [VIP] Caio [Oficial]: gg", Channel.GUILD, "Caio", "gg");
        said("Officer > Caio: gg", Channel.GUILD, "Caio", "gg");
        said("Co-op > [MVP+] Dani: vendi", Channel.COOP, "Dani", "vendi");
        said("From [MVP+] Ana: oi", Channel.PRIVATE, "Ana", "oi");
        said("To [MVP+] Ana: oi", Channel.PRIVATE, "Ana", "oi");
        said("Vizinho: oi", Channel.PUBLIC, "Vizinho", "oi");
        said("[NPC] Mort: Good luck.", Channel.NPC, "Mort", "Good luck.");
        said("[BOSS] The Watcher: You may pass.", Channel.NPC, "The Watcher", "You may pass.");
        assertTrue(read("To [MVP+] Ana: oi").mine());
        assertFalse(read("From [MVP+] Ana: oi").mine());
    }

    @Test
    void theGameIsNotAPerson() {
        for (String text : new String[] {"Purse: 1,200", "Your Damage: 100", "You are playing on profile: Apple", "Party Members (3)", "-----------"}) {
            assertEquals(Channel.SYSTEM, read(text).channel(), text);
            assertFalse(read(text).said(), text);
        }
        assertEquals(Channel.DROP, read("RARE DROP! Warden Heart (+54% Magic Find)").channel());
        assertEquals(4, read("    Slayer Quest Started!").body());
    }

    @Test
    void theSamePersonInARowIsOneGroup() {
        assertTrue(read("Party > Ana: 1").follows(read("Party > [VIP] Ana: 2")));
        assertFalse(read("Party > Ana: 1").follows(read("Guild > Ana: 2")));
        assertFalse(read("From Ana: 1").follows(read("To Ana: 2")));
        assertFalse(read("a").follows(read("b")));
    }

    @Test
    void rulesAndCenteredText() {
        assertTrue(ChatLine.rule("▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬"));
        assertTrue(ChatLine.rule("-----------------------------"));
        assertFalse(ChatLine.rule("---- oi ----"));
        assertFalse(ChatLine.rule(""));
        assertTrue(ChatLine.centered(100, 120, 320));
        assertFalse(ChatLine.centered(16, 120, 320));
        assertFalse(ChatLine.centered(0, 320, 320));
    }

    @Test
    void someoneCalledYou() {
        String text = "Party > Ana: paiva, vem";
        assertTrue(read(text).mentions(text, "Paiva"));
        assertFalse(read(text).mentions(text, "Paiv"));
        assertFalse(read("Party > Paiva: paiva").mentions("Party > Paiva: paiva", "Paiva"));
        assertFalse(read("paiva saiu").mentions("paiva saiu", "Paiva"));
    }

    @Test
    void whereItGoes() {
        assertEquals("pc ", ChatLine.command(Channel.PARTY, null));
        assertEquals("msg Ana ", ChatLine.command(Channel.PRIVATE, "Ana"));
        assertEquals("", ChatLine.command(Channel.PRIVATE, null));
        assertEquals("", ChatLine.command(Channel.PUBLIC, null));
    }
}
