package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GameTalkTest {
    private static void english(String said, String clear) { assertEquals(clear, GameTalk.clear(said, true)); }

    private static void portuguese(String said, String clear) { assertEquals(clear, GameTalk.clear(said, false)); }

    @Test void opensUpEnglishSlang() {
        english("lf healer m7 pb 5:30", "We need a healer for m7, personal best 5:30");
        english("kick the archer he is dead weight", "Remove the archer from the party he is dead weight");
        english("kick him from the party", "Remove him from the party");
        english("did you get the handle?", "Did you get the Necron's Handle?");
        english("can you do weirdos, i got blaze", "Can you do Three Weirdos, I will do the blaze puzzle");
        english("i got the key", "I got the key");
        english("r u ready", "Are you ready");
        english("everyone r?", "Everyone ready?");
        english("my inv is full rn", "My inventory is full right now");
        english("bers c45 inv", "I am Berserk, Catacombs level 45, invite me to the party");
        english("inv me pls", "Invite me to the party please");
        english("cata 45 mage", "Catacombs level 45 mage");
        english("whats ur nw", "What's your net worth");
        english("wts hyperion w/ 5 stars", "I am selling hyperion with 5 stars");
    }

    @Test void leavesWhatOnlyLooksLikeSlang() {
        english("can you handle the boss", "Can you handle the boss");
        english("can you heal me", "Can you heal me");
        english("ah ok", "Ah ok");
        english("x: 10 y: 70 z: -3", "X: 10 y: 70 z: -3");
        english("in terms of damage", "In terms of damage");
        english("Necron's Handle dropped", "Necron's Handle dropped");
        english("i will kick your ass", "I will kick your ass");
        english("kick off the raid", "Kick off the raid");
        english("im ill today", "I'm ill today");
        english("ill pay 10m", "I'll pay 10m");
        english("he will r-click it", "He will r-click it");
        english("its a hype train", "Its a hype train");
        english("i got water bottle", "I got water bottle");
        english("i got ice fill, you do quiz", "I will do the ice fill puzzle, you do quiz");
        english("p me when ur ready", "Invite me to the party when you're ready");
        english("he is def scamming", "He is definitely scamming");
        english("we need def", "We need defense");
        english("at pt 2", "At pt 2");
        portuguese("nao pera", "Não, espere um pouco");
        portuguese("ele e pro player", "Ele e pro player");
        portuguese("ele falou que vem", "Ele falou que vem");
        portuguese("valeu a pena", "Valeu a pena");
        portuguese("ele é pro", "Ele é pro");
    }

    @Test void opensUpPortugueseSlang() {
        portuguese("vc pode fazer o puzzle de agua?", "Você pode fazer o puzzle de água?");
        portuguese("to sem mana, espera ai", "Estou sem mana, espere um pouco");
        portuguese("mt obrigado mano, foi mal a demora", "Muito obrigado cara, desculpe a demora");
        portuguese("n sei oq fazer", "Não sei o que fazer");
        portuguese("me chama pra pt", "Me convide para a party");
        portuguese("expulsa o archer", "Remova o archer da party");
        portuguese("vou pro boss", "Vou para o boss");
    }

    @Test void knowsWholePhrases() {
        assertEquals("valeu", GameTalk.phrase("ty", false));
        assertEquals("valeu", GameTalk.phrase("TYYYY!", false));
        assertEquals("pronto?", GameTalk.phrase("r?", false));
        assertEquals("my bad", GameTalk.phrase("foi mal", true));
        assertEquals("why?", GameTalk.phrase("por quê??", true));
        assertEquals("thanks", GameTalk.phrase("valeuuu", true));
        assertEquals("muito obrigado, mano", GameTalk.phrase("tysm bro", false));
        assertEquals("pronto?", GameTalk.phrase("ready guys?", false));
        assertEquals("good night, guys", GameTalk.phrase("boa noite galera", true));
        assertNull(GameTalk.phrase("kick this man", false));
        assertNull(GameTalk.phrase("ty for the carry", false));
        assertNull(GameTalk.phrase("", false));
    }

    @Test void bringsBackTheNamesOfTheGame() {
        assertEquals("Você pegou o Necron's Handle?", GameTalk.names("Did you get the Necron's Handle?", "Você pegou o Cabo do Necron?", false));
        assertEquals("Preciso da Wither Key", GameTalk.names("I need the wither key", "Preciso da Chave do Wither", false));
        assertEquals("I'm out of mana", GameTalk.names("Estou sem mana", "I'm out of energy", true));
        assertEquals("Preciso de energia", GameTalk.names("I need energy", "Preciso de energia", false));
    }

    @Test void pointsAtWhatGotLost() {
        assertTrue(GameTalk.doubt("I don't have it", "Eu tenho", false));
        assertTrue(GameTalk.doubt("Não entra agora", "Come in now", true));
        assertTrue(GameTalk.doubt("I can pay 850m", "Posso pagar 80 milhões", false));
        assertTrue(GameTalk.doubt("Selling Hyperion", "Vendendo", false));
        assertTrue(GameTalk.doubt("Dropou alguma coisa?", "Something dropped", true));
        assertFalse(GameTalk.doubt("I don't have it", "Não tenho", false));
        assertFalse(GameTalk.doubt("Estou sem mana, não consigo", "I'm out of mana, I can't", true));
        assertFalse(GameTalk.doubt("Personal best 5:30, 1.2b", "Recorde de 5:30, 1,2 bi", false));
        assertFalse(GameTalk.doubt("Don't worry", "Fique tranquilo", false));
    }

    /** Frases comuns que as gírias já estragaram um dia. */
    @Test void ordinarySentencesStayTheSame() {
        for (String same : new String[] {"Isso é tão bom", "Por que tão caro?", "É da liderança", "Olha no Party Finder"}) portuguese(same, same);
        for (String same : new String[] {"Y'all ready?", "What y level for jasper", "Healer c40 needed", "Tank c50+ only", "Mage c45 wanted", "Accept the party invite"}) {
            assertEquals(same, GameTalk.clear(same, true).replace("Catacombs level ", "c"), same);
        }
        portuguese("isso e tao bom", "Isso e tão bom");
        portuguese("olha no pf", "Olha no Party Finder");
        portuguese("pq vc saiu?", "Por que você saiu?");
        portuguese("sai pq caiu a net", "Sai porque caiu a net");
        english("he got perm banned", "He got permanent banned");
        english("i dont have perms", "I don't have permissions");
        english("lf perm healer", "Looking for permanent party member healer");
        english("join my dc", "Join my Discord");
        english("i dced", "I disconnected");
        english("send ss", "Send ss");
        english("do ss", "Do Simon Says");
        english("how much def u have", "How much defense you have");
        english("how much nw do u have", "How much net worth do you have");
        english("his nw is 20b", "His net worth is 20b");
    }

    @Test void whoIsAskedForStaysTheSame() {
        portuguese("n me kicka pfv", "Não me remova da party por favor");
        portuguese("me kicka da pt", "Me remova da party");
        portuguese("kicka o archer", "Remova o archer da party");
        portuguese("manda inv pro meu amigo", "Manda convite para o meu amigo");
        portuguese("manda inv", "Me convide para a party");
        portuguese("passa lider pra ele", "Passa a liderança da party para ele");
        portuguese("me passa o lider", "Me passe a liderança da party");
        english("give lead to him", "Give party leader to him");
        english("dont give lead", "Don't give party leader");
        english("give me lead", "Make me the party leader");
        english("accept my inv", "Accept my party invite");
        english("my inv expired", "My party invite expired");
        english("i sent u an inv", "I sent you a party invite");
        english("cant inv", "Can't invite");
    }

    @Test void readyPhrasesKeepNumbersAndMeaning() {
        assertNull(GameTalk.phrase("11 min", false));
        assertNull(GameTalk.phrase("11 sec", false));
        assertEquals("um minuto", GameTalk.phrase("1 min", false));
        assertEquals("pronto", GameTalk.phrase("r", false));
        assertEquals("pronto?", GameTalk.phrase("r?", false));
        assertNull(GameTalk.phrase("é aí", true));
        assertEquals("hey", GameTalk.phrase("e aí", true));
        assertNull(GameTalk.phrase("cai", true));
    }

    @Test void theSafetyNetHasNoHoles() {
        for (String[] bad : new String[][] {{"He hasnt paid", "Ele pagou"}, {"i havent paid you", "Eu te paguei"}, {"I have 5 keys", "Tenho 6 chaves"}, {"Need 10", "Preciso de 100"}}) {
            assertTrue(GameTalk.doubt(GameTalk.clear(bad[0], true), bad[1], false), bad[0]);
        }
        assertFalse(GameTalk.doubt("Need 1 more, 40+", "Preciso de mais um, 40+", false));
        assertFalse(GameTalk.doubt("Faltam 2 secrets.", "Two secrets left.", true));
        assertFalse(GameTalk.doubt("Selling for 1,200,000.", "Vendo por 1.200.000", false));
    }
}
