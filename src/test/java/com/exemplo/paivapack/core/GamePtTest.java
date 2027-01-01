package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GamePtTest {
    private static String file;
    private static GamePt pt;

    @BeforeAll
    static void read() throws IOException {
        try (var in = GamePtTest.class.getResourceAsStream("/assets/paivapack/dados/jogo-pt.txt")) {
            file = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        pt = GamePt.read(file);
    }

    private static void says(String expected, String text) { assertEquals(expected, pt.plain(text), text); }

    /** As linhas como ficam na tela, uma por bloco. */
    private static List<String> shown(String... lines) {
        List<String> given = List.of(lines);
        return pt.parts(given).stream().map(p -> {
            String all = String.join("\n", given.subList(p.first(), p.last() + 1));
            return p.made() == null ? all : text(p.made());
        }).toList();
    }

    private static String text(List<GamePt.Piece> made) { return String.join("", made.stream().map(GamePt.Piece::text).toList()); }

    @Test
    void theQuestGuideIsInPortuguese() {
        says("Melhore seu Dolphin Pet para INCOMUM", "Upgrade your Dolphin Pet to UNCOMMON");
        says("Fishing Outpost ➜ Capítulo III", "Fishing Outpost ➜ Chapter III");
        assertEquals(List.of("Kat, lá no Hub, melhora seu Dolphin Pet para INCOMUM se você der a ela um Small Dolphin Charm. Consiga um pescando um Sea Archer no Hub Fishing Challenge!", "",
                "Digite /hub para voltar mais rápido para o Hub!", "", "Recompensa:", "+500 Coins"),
                shown("Kat back in The Hub can upgrade", "your Dolphin Pet to UNCOMMON if", "you give her a Small Dolphin Charm.", "Get one by catching a Sea Archer as", "part of the Hub Fishing Challenge!", "",
                        "Type /hub to travel back to The Hub", "faster!", "", "Reward:", "+500 Coins"));
    }

    @Test
    void numbersAndStatsGoToTheRightPlace() {
        says("Força: +30 (+5)", "Strength: +30 (+5)");
        says("❁ Força: +1,250", "❁ Strength: +1,250");
        says("Espera: 1.5s", "Cooldown: 1.5s");
        says("Dá +5 Força e +10% Dano Crítico.", "Grants +5 Strength and +10% Crit Damage.");
        says("Dá +5❁ Força.", "Grants +5❁ Strength.");
        says("❣ Requer Combate nível 22.", "❣ Requires Combat Skill 22.");
        says("Próxima melhoria: +5 (1/10)", "Next Upgrade: +5 (1/10)");
    }

    @Test
    void namesStayAndKnownWordsChange() {
        says("Dá +25 Velocidade em: Mining Islands.", "Grants +25 Speed while on Mining Islands.");
        says("Dá +30 Velocidade de Mineração e +5 Fortuna de Mineração em: Crimson Isle.", "Grants +30 Mining Speed and +5 Mining Fortune while in the Crimson Isle.");
        says("Tipos de mob: Subterrâneo, Com escudo, Esquivo", "Mob Types: Subterranean, Shielded, Elusive");
        says("Causa +50% de dano em: mobs do tipo wither.", "Deal +50% damage to Wither mobs.");
        says("Esta skin serve em: Reaper Mask e Bonzo's Mask.", "This skin can be applied to Reaper Mask and Bonzo's Mask.");
    }

    @Test
    void rarityAgreesWithTheItem() {
        says("ESPADA LENDÁRIA", "LEGENDARY SWORD");
        says("BOTAS ÉPICAS", "EPIC BOOTS");
        says("a CAPACETE DE DUNGEON MÍTICO a", "a MYTHIC DUNGEON HELMET a");
        says("RARO", "RARE");
        assertNull(pt.plain("RARE THING NOBODY KNOWS"));
    }

    @Test
    void neverHalfASentence() {
        assertNull(pt.plain("Grants +5 Strength whenever the moon is purple."));
        says("Dá +5 Força. The moon is purple tonight.", "Grants +5 Strength. The moon is purple tonight.");
        assertNull(pt.translate("Grants +5 Strength. The moon is purple tonight.", false));
        assertNull(pt.plain(""));
        assertNull(pt.plain("Aspect of the Dragons"));
    }

    @Test
    void sentencesBrokenInLines() {
        assertEquals(List.of("Dá +30 Velocidade de Mineração e +5 Fortuna de Mineração em: Crimson Isle.", "", "ESPADA RARA"),
                shown("Grants +30 Mining Speed and +5 Mining", "Fortune while in the Crimson", "Isle.", "", "RARE SWORD"));
        // O nome da habilidade não engole a linha de baixo
        assertEquals(List.of("Habilidade: Instant Transmission BOTÃO DIREITO", "Teleporta 8 blocos para a frente."),
                shown("Ability: Instant Transmission RIGHT CLICK", "Teleport 8 blocks ahead of you.").stream().flatMap(s -> s.lines()).toList().size() == 2
                        ? shown("Ability: Instant Transmission RIGHT CLICK", "Teleport 8 blocks ahead of you.") : List.of("juntou"));
        assertEquals(List.of("Magnetic", "Dá +5 Força."), shown("Magnetic", "Grants +5 Strength."));
        // O pedaço que sobra de uma frase desconhecida também fica como está
        assertEquals(List.of("The moon is purple\nand consumed on use"), shown("The moon is purple", "and consumed on use"));
        assertEquals(List.of("Dano: +100", "Força: +5"), shown("Damage: +100", "Strength: +5"));
    }

    @Test
    void colorsComeFromTheSamePlace() {
        String text = "Grants +5 Strength and +10 Defense.";
        for (GamePt.Piece p : pt.translate(text)) {
            if (p.raw()) assertEquals(p.text(), text.substring(p.from(), p.from() + p.text().length()));
            if (p.text().equals("Força")) assertEquals(text.indexOf("Strength"), p.from());
            if (p.text().equals("Defesa")) assertEquals(text.indexOf("Defense"), p.from());
            if (p.text().startsWith(" e")) assertEquals(text.indexOf("and"), p.from());
        }
    }

    /** Toda frase do dicionário funciona com um exemplo de si mesma, e não deixa marca à mostra. */
    @Test
    void everyPhraseWorks() {
        assertTrue(pt.size() > 600, "frases: " + pt.size());
        List<String> wrong = new java.util.ArrayList<>();
        file.lines().filter(l -> !l.isBlank() && !l.startsWith("// ")).map(l -> l.split("\\|")).filter(p -> p.length == 2).forEach(p -> {
            String text = p[0].replaceAll("(?<=[\\p{L}\\d])\\$", "❁ Strength").replace("#$", "7 Strength").replace("#", "7").replace("$", "Strength").replace("*", "Aspect of Something").replace("@", "[MVP+] Ana_1");
            String made = pt.plain(text);
            if (made == null || made.contains("{") || made.contains("$") || p[0].endsWith(".") != p[1].endsWith(".")) wrong.add(p[0] + " -> " + made);
        });
        assertEquals("", String.join("\n", wrong));
    }

    @Test
    void articlesAgreeWithTheStat() {
        GamePt d = GamePt.read("s|Strength|Força\ns|Damage|Dano\nHeals # of your $.|Cura # do seu $.\nImmune to $.|Imunidade a $.\nThe $ grows.|O $ cresce.");
        assertEquals("Cura 5 da sua Força.", d.plain("Heals 5 of your Strength."));
        assertEquals("Cura 5 do seu Dano.", d.plain("Heals 5 of your Damage."));
        assertEquals("Imunidade a Dano.", d.plain("Immune to Damage."));
        assertEquals("A Força cresce.", d.plain("The Strength grows."));
    }

    /** Um trecho desconhecido no lugar de um nome deixaria a frase metade em inglês. */
    @Test
    void halfASentenceIsNeverShown() {
        GamePt d = GamePt.read("n|wolves|lobos\nTake less damage from *.|Recebe menos dano de *.\n@ left the party.|@ saiu da party.");
        assertEquals("Recebe menos dano de lobos.", d.plain("Take less damage from wolves."));
        assertEquals("Recebe menos dano de Puck of the End.", d.plain("Take less damage from the Puck of the End."));
        assertNull(d.plain("Take less damage from mobs when mining."));
        assertEquals("[MVP+] ana_1 saiu da party.", d.plain("[MVP+] ana_1 left the party."));
        assertNull(d.plain("she never left the party."));
    }

    @Test
    void theOwnMarkInTheTextIsNotANumber() {
        GamePt d = GamePt.read("Edition: #|Edição: #");
        assertEquals("Edição: #466", d.plain("Edition: #466"));
        assertNull(d.plain("Edition: #"));
        assertEquals("Edição: 1,500", d.plain("Edition: 1,500"));
    }

    @Test
    void boardMenusAndChat() {
        assertEquals("Bolsa: 1,234,567 (+5)", pt.plain("Purse: 1,234,567 (+5)"));
        assertEquals("Dia 11, fim do verão", pt.plain("Late Summer 11th"));
        assertEquals("Tempo: 05m 12s", pt.plain("Time Elapsed: 05m 12s"));
        assertEquals("Limpo: 50% (150)", pt.plain("Cleared: 50% (150)"));
        assertEquals("Casa de leilões", pt.plain("Auction House"));
        assertEquals("Acaba em: 5 horas", pt.plain("Ends in: 5 hours"));
        assertEquals("Esta habilidade recarrega em 42s.", pt.plain("This ability is on cooldown for 42s."));
        assertEquals("DROP RARO! Judgement Core", pt.plain("RARE DROP! Judgement Core"));
    }

    @Test
    void wrongLinesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> GamePt.read("s|Strength|Força\nGrants 5 Strength.|Dá 5 Força."));
        assertThrows(IllegalArgumentException.class, () -> GamePt.read("Close|Fechar\nClose|Sair"));
        assertThrows(IllegalArgumentException.class, () -> GamePt.read("sem tradução"));
    }

    /** O nome do servidor vem em minúsculas; um pedaço de frase em minúsculas continua não sendo nome. */
    @Test void linesOfTheTab() {
        for (String server : new String[] {"mini12", "mini12A", "mega7B", "m45C"}) says("Servidor: " + server, "Server: " + server);
        says("Espera: PRONTO", "Cooldown: READY");
        says("Espera: PRONTO", "Cooldown: AVAILABLE");
        assertEquals(null, pt.translate("Server: minimum", false));
        assertEquals(null, pt.translate("Server: closing soon", false));
    }
}
