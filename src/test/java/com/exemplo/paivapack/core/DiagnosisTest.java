package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DiagnosisTest {
    @Test
    void saysWhatChangedAndNothingPersonal() {
        Config c = new Config();
        c.assistant = true;
        c.updateNotice = false;
        c.ai.address = "https://meu-servidor.exemplo/v1";
        c.signHistory.add("segredo da conversa");
        c.recentPlayers.add("AmigoDaPessoa");
        Map<String, String> facts = new LinkedHashMap<>();
        facts.put("Minecraft", "26.2");
        facts.put("Erro", "C:\\Users\\fulano\\jogo\nfalhou em /home/fulano/x");
        String text = Diagnosis.text(facts, c, Map.of("sodium", "0.9.4", "lithium", "0.25"));
        assertTrue(text.contains("Ligadas por você: assistant\n") && text.contains("Desligadas por você: updateNotice\n"), text);
        assertTrue(text.contains("Mods (2): lithium 0.25, sodium 0.9.4"), text);
        for (String no : new String[] {"fulano", "meu-servidor", "segredo", "AmigoDaPessoa"}) assertFalse(text.contains(no), text);
        assertTrue(text.contains("Erro: (pasta)"), text);
    }
}
