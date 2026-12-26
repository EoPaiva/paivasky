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
        Set<String> options = Arrays.stream(Config.class.getFields()).filter(f -> f.getType() == boolean.class)
                .map(java.lang.reflect.Field::getName).collect(Collectors.toSet());
        // A edição do Modrinth não tem o que mostra algo através dos blocos
        Set<String> through = Set.of("mobsThroughWalls", "batsThroughWalls", "matesThroughWalls", "dungeonAhead", "doorsAhead", "freeCamera", "cameraLook",
                "hiddenMobs", "doorRooms", "glassDoors", "glassPillars", "shaftEsp", "hollowsScan");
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
}
