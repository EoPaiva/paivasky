package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.ChatRules.Topic.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ChatRulesTest {
    @Test void combat() {
        assertTrue(ChatRules.about(COMBAT, "Your Implosion hit 3 enemies for 1,234,567.8 damage."));
        assertFalse(ChatRules.about(COMBAT, "Autopet equipped your [Lvl 100] Tiger! VIEW RULE"), "tem a opção dele");
        assertFalse(ChatRules.about(COMBAT, "[MVP+] Ana: There are blocks in the way!"));
    }

    @Test void autopet() {
        assertTrue(ChatRules.about(AUTOPET, "Autopet equipped your [Lvl 100] Tiger! VIEW RULE"));
        assertTrue(ChatRules.about(AUTOPET, "Autopet equipped your [Lvl 200] Golden Dragon ✦! VIEW RULE"));
        assertFalse(ChatRules.about(AUTOPET, "You summoned your Tiger!"), "quem trocou foi o jogador");
        assertFalse(ChatRules.about(AUTOPET, "[12] Ana: Autopet equipped your [Lvl 1] Bee! VIEW RULE"));
    }

    @Test void ads() {
        assertTrue(ChatRules.about(ADS, "[312] ♲ [MVP+] Ana: selling hyperion cheap"));
        assertTrue(ChatRules.about(ADS, "[VIP] Beto: look on my ah"));
        assertTrue(ChatRules.about(ADS, "[45] [VIP] Beto is holding [Heroic Hyperion]"));
        assertFalse(ChatRules.about(ADS, "[312] [MVP+] Ana: hello everyone"));
        assertFalse(ChatRules.about(ADS, "Party > [MVP+] Ana: selling hyperion"), "o grupo nunca some");
        assertFalse(ChatRules.about(ADS, "From [MVP+] Ana: buying your sword"), "mensagem particular nunca some");
    }

    @Test void buffsAndCoop() {
        assertTrue(ChatRules.about(BUFFS, "New day! Your Sky Mall buff changed!"));
        assertTrue(ChatRules.about(COOP, "Co-op > [MVP+] Ana: oi"));
        assertFalse(ChatRules.about(COOP, "Guild > [MVP+] Ana: oi"));
    }

    @Test void scams() {
        assertTrue(ChatRules.scam("From [MVP+] Ana: join discord.gg/abc", "Mat"));
        assertTrue(ChatRules.scam("[10] Beto: im quitting, visit me for free stuff", "Mat"));
        assertFalse(ChatRules.scam("[10] Mat: join discord.gg/abc", "Mat"));
        assertFalse(ChatRules.scam("[10] Beto: nice drop", "Mat"));
        assertFalse(ChatRules.scam("Visit discord.gg/hypixel for news", "Mat"), "aviso do servidor");
    }

    @Test void listsAndWords() {
        List<Alias> list = List.of(new Alias("", "x"), new Alias("dark auction", "Leilão!"));
        assertEquals("Leilão!", ChatRules.find(list, "The Dark Auction starts now").command);
        assertNull(ChatRules.find(list, "nada"));
        assertEquals("Oi Bia", ChatRules.swap(List.of(new Alias("Ana", "Bia")), "Oi Ana"));
    }

    @Test void spook() {
        assertEquals("21", ChatRules.math("QUICK MATHS! Solve: (3+4)x3"));
        assertEquals("-2", ChatRules.math("QUICK MATHS! Solve: 4 - 12 / 2"));
        assertNull(ChatRules.math("QUICK MATHS! Solve: o que é isso"));
        assertNull(ChatRules.math("QUICK MATHS! Solve: 1/0"));
        assertTrue(ChatRules.speak("[FEAR] Public Speaking Demon: Speak Ana!"));
    }
}
