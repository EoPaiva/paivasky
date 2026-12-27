package com.exemplo.paivapack.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class FeatureTest {
    /** Toda opção de ligar e desligar tem uma linha no menu, e toda linha tem uma opção de verdade. */
    @Test void everySwitchOfTheConfigIsInTheMenuOnce() {
        Set<String> options = Arrays.stream(Config.class.getFields()).filter(f -> f.getType() == boolean.class && !f.getName().equals("rngAsked")) // uma resposta, não uma opção
                .map(java.lang.reflect.Field::getName).collect(Collectors.toSet());
        // A edição do Modrinth não tem o que mostra algo através dos blocos
        Set<String> through = Set.of("mobsThroughWalls", "batsThroughWalls", "matesThroughWalls", "dungeonAhead", "doorsAhead", "freeCamera", "cameraLook",
                "hiddenMobs", "doorRooms", "glassDoors", "glassPillars", "shaftEsp", "enderNodeEsp", "hollowsScan");
        if (!Edition.FULL) assertTrue(options.removeAll(through));
        List<String> shown = Feature.all().stream().map(Feature::option).filter(o -> !o.isEmpty()).toList();
        assertEquals(options, new HashSet<>(shown));
        assertEquals(options.size(), shown.size(), "nenhuma repetida");
    }

    @Test void bothLanguagesAreFilledAndFitOnTheLine() {
        for (Feature f : Feature.all()) {
            for (String s : List.of(f.portuguese(), f.english(), f.detailPt(), f.detailEn())) assertFalse(s.isBlank(), f.option());
            assertFalse(f.detailPt().length() > 64 || f.detailEn().length() > 64, f.option());
        }
    }

    /** O dianaWarp só escolhe para onde a tecla do jogador leva. O código de um amigo não pode fazer o mod agir ou falar por quem o cola. Um nome assim novo precisa ser decidido em OptionCopy. */
    @Test void aCodeNeverTurnsOnWhatActsForThePlayer() {
        Set<String> harmless = Set.of("dianaWarp");
        for (Feature f : Feature.all()) {
            boolean acts = f.option().matches("auto[A-Z].*|.*(Tell|Auto|Warp)|.*(Born|Kill)Share|shaftShare|shiftSweep");
            if (acts && !harmless.contains(f.option())) assertFalse(OptionCopy.shared(f), f.option());
        }
        assertTrue(Feature.all().stream().anyMatch(f -> f.option().equals("shiftSweep")));
        assertTrue(Feature.all().stream().filter(OptionCopy::shared).count() > 300, "o resto continua indo");
    }

    /** O que pode ferir as regras ou manda texto para um site nunca vem de fora sem o jogador pedir. */
    @Test
    void riskAndSitesNeverComeFromOthers() {
        int seen = 0;
        for (Feature f : Feature.all()) {
            if (!f.detailPt().matches("(?i).*(\\bregras?\\b|\\bban\\b|risco|para o site|vai para o site).*")) continue;
            seen++;
            assertFalse(OptionCopy.shared(f), f.option());
        }
        assertTrue(seen >= 8, "o teste não achou nenhuma: " + seen);
        for (String o : List.of("wrongPuzzle", "wrongTerminal", "wrongDevice", "translateNpc")) assertFalse(OptionCopy.shared(Feature.all().stream().filter(f -> f.option().equals(o)).findFirst().orElseThrow()), o);
    }

    @Test
    void umCodigoDeOutroNaoMexeNaPrivacidade() {
        for (String own : List.of("rngPost", "clipVideo", "clipClean", "luckLog", "momentLog", "shareNoNick", "shareNoMoney", "shareNoDate")) {
            assertFalse(OptionCopy.shared(Feature.all().stream().filter(f -> f.option().equals(own)).findFirst().orElseThrow()), own);
        }
    }
}
