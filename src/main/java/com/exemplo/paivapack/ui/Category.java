package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.Figures;
import com.exemplo.paivapack.core.Words;

/** As páginas do menu, cada uma com a sua figura de partículas. */
enum Category {
    KEYS("Atalhos", "Shortcuts", Figures.Kind.KEY), COMMANDS("Comandos", "Commands", Figures.Kind.PROMPT), CHAT("Chat", "Chat", Figures.Kind.BUBBLE),
    INVENTORY("Inventário", "Inventory", Figures.Kind.CHEST), DUNGEON("Dungeon", "Dungeon", Figures.Kind.PORTAL),
    COMBAT("Combate", "Combat", Figures.Kind.SWORD), MINING("Mineração", "Mining", Figures.Kind.GEM),
    FISHING("Pesca", "Fishing", Figures.Kind.FISH), FARMING("Fazenda", "Farming", Figures.Kind.WHEAT),
    FORAGING("Floresta e caça", "Foraging", Figures.Kind.TREE), RIFT("Rift", "Rift", Figures.Kind.HOURGLASS),
    EVENTS("Eventos", "Events", Figures.Kind.STAR),
    PETS("Pets", "Pets", Figures.Kind.PAW), SCREEN("Tela", "Screen", Figures.Kind.FRAMES),
    PERFORMANCE("Desempenho", "Performance", Figures.Kind.BOLT);

    private final String portuguese;
    private final String english;
    final Figures.Kind figure;

    Category(String portuguese, String english, Figures.Kind figure) {
        this.portuguese = portuguese;
        this.english = english;
        this.figure = figure;
    }

    String label() { return Words.t(portuguese, english); }
}
