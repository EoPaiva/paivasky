package com.exemplo.paivapack.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.exemplo.paivapack.core.Config;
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
